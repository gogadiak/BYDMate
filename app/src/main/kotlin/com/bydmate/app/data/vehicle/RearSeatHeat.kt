package com.bydmate.app.data.vehicle

import android.util.Log
import com.bydmate.app.data.nativestack.FidCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class RearSeat { LEFT, RIGHT }

/** [level]: 0 = off, 1..2 = heat stage. */
data class RearSeatCommand(val seat: RearSeat, val level: Int)

/** One rear seat's fids on this firmware: the state (dev=1023) and the set (dev=1001). */
data class RearSeatAddresses(val stateFid: Int, val setFid: Int)

/**
 * Rear seat heating, the same Setting write as the front seats' channel on this car: the car takes
 * level + 1 (1 = off, 2 = stage 1, 3 = stage 2) on the dev=1001 set fid and reports the same value
 * on the dev=1023 state fid. The fids come from the car's catalog; the set fid must match the
 * allowlist. No separate «fitted» gate (owner, BYD Friend 2.0.5: on the Leopard 5 that flag
 * mirrors the state, and the gate refused every press but the first).
 */
object RearSeatHeat {
    const val READ_DEV = 1023
    const val SET_FID_LEFT = 1125122091
    const val SET_FID_RIGHT = 1125122099
    const val MAX_LEVEL = 2

    fun actionName(seat: RearSeat): String = when (seat) {
        RearSeat.LEFT -> "rear_left_seat_heat"
        RearSeat.RIGHT -> "rear_right_seat_heat"
    }

    val ACTIONS: Set<String> = RearSeat.entries.map { actionName(it) }.toSet()

    private fun stateSymbol(seat: RearSeat) = "Setting.SET_REAR_${seat.name}_SEAT_HEATING_STATE"
    private fun setSymbol(seat: RearSeat) = "Setting.SET_REAR_${seat.name}_SEAT_HEATING_STATE_SET"

    val SYMBOLS: List<String> = RearSeat.entries.flatMap { listOf(stateSymbol(it), setSymbol(it)) }

    fun writeValue(level: Int): Int = level + 1

    fun setFid(seat: RearSeat): Int = if (seat == RearSeat.LEFT) SET_FID_LEFT else SET_FID_RIGHT

    /** Null when there is no catalog, a symbol is missing, or the car's set fid is not ours. */
    fun addresses(catalog: FidCatalog?, seat: RearSeat): RearSeatAddresses? {
        catalog ?: return null
        val state = catalog.fidOf(stateSymbol(seat)) ?: return null
        val set = catalog.fidOf(setSymbol(seat)) ?: return null
        return if (set == setFid(seat)) RearSeatAddresses(state, set) else null
    }
}

/** Raw value of a dev=1023 rear seat fid, sentinels kept. Null means the read did not complete. */
fun interface RearSeatReader {
    suspend fun read(fid: Int): Int?
}

/**
 * Sets a rear seat's stage and reads it back, one command at a time under [mutex]:
 *  - no catalog → UNREACHABLE; the seat not in the catalog → NOT_EQUIPPED; nothing written
 *  - a write the daemon did not take as REAL → UNREACHABLE, not read back
 *  - state == level + 1 within two reads → OK; still the stage before → NO_EFFECT; else UNCONFIRMED
 */
class RearSeatHeatChannel(
    private val writer: SeatWriter,
    private val reader: RearSeatReader,
    private val catalog: () -> FidCatalog?,
) {
    enum class Result { OK, NOT_EQUIPPED, NO_EFFECT, UNREACHABLE, UNCONFIRMED }

    /**
     * [verdict] ends the channel's log line; [written] says whether the set write reached the
     * car; [state] is the last state read (null when the read failed or never happened).
     */
    data class Outcome(val result: Result, val verdict: String, val written: Boolean, val state: Int?)

    private val mutex = Mutex()

    suspend fun actuate(seat: RearSeat, level: Int): Outcome = mutex.withLock { run(seat, level) }

    /** The car's catalog has [seat]'s heat. */
    fun equipped(seat: RearSeat): Boolean = RearSeatHeat.addresses(catalog(), seat) != null

    private suspend fun run(seat: RearSeat, level: Int): Outcome {
        val want = RearSeatHeat.writeValue(level)
        val head = "RearSeatHeat: seat=$seat lvl=$level want=$want"
        val cat = catalog()
        val addr = RearSeatHeat.addresses(cat, seat)
        if (addr == null) {
            val outcome = if (cat == null) Outcome(Result.UNREACHABLE, "no catalog", false, null)
                else Outcome(Result.NOT_EQUIPPED, "not in catalog", false, null)
            note("$head -> ${outcome.verdict}, nothing written")
            return outcome
        }
        val before = read(addr.stateFid)
        val status = writer.write(RearSeatHeat.actionName(seat), want)
        val after = mutableListOf<Int?>()
        fun log(verdict: String) = note(
            "$head before=${render(before)} write=$status after=[${after.joinToString(",") { render(it) }}] -> $verdict",
        )
        if (status != WriteOutcome.REAL) {
            val verdict = "write $status"
            log(verdict)
            return Outcome(Result.UNREACHABLE, verdict, status != WriteOutcome.TRANSIENT, before)
        }
        repeat(READBACK_ATTEMPTS) {
            delay(READBACK_DELAY_MS)
            val value = read(addr.stateFid)
            after += value
            if (value == want) {
                log("OK")
                return Outcome(Result.OK, "OK", true, value)
            }
        }
        val state = after.last()
        // Only a real stage that stayed put is "no effect"; failed or sentinel reads prove nothing.
        val outcome = if (state == before && before in 1..RearSeatHeat.MAX_LEVEL + 1 && before != want) {
            Outcome(Result.NO_EFFECT, "no effect", true, state)
        } else {
            Outcome(Result.UNCONFIRMED, "unconfirmed read=${render(state)}", true, state)
        }
        log(outcome.verdict)
        return outcome
    }

    /** A throwing read is a failed read, not a verdict. */
    private suspend fun read(fid: Int): Int? =
        readGuarded({ Log.w(TAG, "RearSeatHeat: read fid=$fid failed: ${it.message}") }) { reader.read(fid) }

    /** The log line, also kept for the temporary «Журнал» (2.0.2). */
    private fun note(msg: String) {
        Log.i(TAG, msg)
        ChannelTrace.add(msg)
    }

    private companion object {
        const val TAG = "RearSeatHeatChannel"
        const val READBACK_ATTEMPTS = 2
        /** The author's Han confirms in 0.33-0.5 s; same budget as the HUD and steering heat channels. */
        const val READBACK_DELAY_MS = 400L
    }
}
