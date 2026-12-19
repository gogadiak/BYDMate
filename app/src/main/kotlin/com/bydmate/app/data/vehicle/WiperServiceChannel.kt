package com.bydmate.app.data.vehicle

import android.util.Log
import com.bydmate.app.data.autoservice.SentinelDecoder
import com.bydmate.app.data.nativestack.FidAddresses
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Raw value of a wiper service fid, sentinels kept. Null means the read did not complete. */
fun interface WiperReader {
    suspend fun read(dev: Int, fid: Int): Int?
}

/**
 * Front wiper service position: raise (1) into service and park (2) back, on the state fid's
 * answer, the way the car's own menu switch works:
 *  - state already the target → OK "already", nothing written
 *  - after the write (or a lost answer) the state is read up to 6 times, 500 ms apart: the target
 *    → OK; still the known state it had (1 or 2) → NO_EFFECT; otherwise UNCONFIRMED, or
 *    UNREACHABLE when the write had no answer
 *  - a raise with no effect while the auto wipers are on → BLOCKED [AUTO_WIPERS]: the firmware holds the
 *    service position then (Yuan Plus 26.06, AndyShaman 5.1.1, #397)
 * No support-flag gate and no gear or speed gate (owner, BYD Friend 2.0.5: on the Leopard 5 the
 * «fitted» flag mirrors the state, and the button works in any gear). One command at a time.
 */
class WiperServiceChannel(
    private val writer: GuardedWriter,
    private val reader: WiperReader,
) {
    enum class Result { OK, NO_EFFECT, BLOCKED, UNREACHABLE, UNCONFIRMED }

    /** [verdict] ends the log line; [written] whether the command was sent; [state] the last state read. */
    data class Outcome(val result: Result, val verdict: String, val written: Boolean, val state: Int?)

    private val mutex = Mutex()

    suspend fun raise(): Outcome = mutex.withLock { actuate("raise", "wiper_service_up", IN_SERVICE) }

    suspend fun park(): Outcome = mutex.withLock { actuate("park", "wiper_service_park", PARKED) }

    private suspend fun actuate(want: String, action: String, target: Int): Outcome {
        val before = read()
        val head = "Wiper: want=$want before=${render(before)}"
        if (before == target) {
            note("$head -> already, nothing written")
            return Outcome(Result.OK, "already", false, before)
        }
        val status = writer.write(action, target) { true }
        val after = mutableListOf<Int?>()
        val outcome = readBack(after, target) ?: when {
            status == WriteOutcome.TRANSIENT -> Outcome(Result.UNREACHABLE, "unreachable", false, null)
            after.last() == before && before in IN_SERVICE..PARKED ->
                if (target == IN_SERVICE && autoWipersOn()) Outcome(Result.BLOCKED, AUTO_WIPERS, true, before)
                else Outcome(Result.NO_EFFECT, "no effect", true, before)
            else -> Outcome(Result.UNCONFIRMED, "unconfirmed read=${render(after.last())}", true, after.last())
        }
        note("$head status=$status after=[${after.joinToString(",") { render(it) }}] -> ${outcome.verdict}")
        return outcome
    }

    /** Up to [READBACK_ATTEMPTS] reads into [after]; stops as soon as the state is [target]. */
    private suspend fun readBack(after: MutableList<Int?>, target: Int): Outcome? {
        repeat(READBACK_ATTEMPTS) {
            delay(READBACK_DELAY_MS)
            val value = read()
            after += value
            if (value == target) return Outcome(Result.OK, "OK", true, value)
        }
        return null
    }

    /** A throwing read is a failed read, not a verdict. */
    private suspend fun read(): Int? =
        readGuarded({ Log.w(TAG, "Wiper: read failed: ${it.message}") }) {
            reader.read(WriteAllowlist.WIPER_DEV, WriteAllowlist.WIPER_SERVICE_STATE_FID)
        }

    /** Asked only after a raise that did nothing; a failed or sentinel read is not "on". */
    private suspend fun autoWipersOn(): Boolean {
        val address = FidAddresses.of("autoWipers")
        val raw = readGuarded({ Log.w(TAG, "Wiper: auto-wiper read failed: ${it.message}") }) {
            reader.read(address.device, address.fid)
        }
        return raw?.let(SentinelDecoder::decodeInt) == AUTO_WIPERS_ON
    }

    /** The log line, also kept for the temporary «Журнал» (2.0.2). */
    private fun note(msg: String) {
        Log.i(TAG, msg)
        ChannelTrace.add(msg)
    }

    internal companion object {
        /** Verdict of a raise the auto wipers held back; the dispatcher turns it into its own hint. */
        const val AUTO_WIPERS = "auto_wipers"
        private const val TAG = "WiperServiceChannel"
        private const val IN_SERVICE = 1
        private const val PARKED = 2
        private const val AUTO_WIPERS_ON = 1
        private const val READBACK_ATTEMPTS = 6
        private const val READBACK_DELAY_MS = 500L
    }
}
