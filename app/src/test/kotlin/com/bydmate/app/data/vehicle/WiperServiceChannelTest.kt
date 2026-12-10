package com.bydmate.app.data.vehicle

import com.bydmate.app.data.nativestack.FidAddresses
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Front wiper service position (chat case 266, Seagull catalog): raise (1) only on P at 0 km/h,
 * checked again right before the send; park (2) at any time. The support flag must read 2.
 */
class WiperServiceChannelTest {
    private val writes = mutableListOf<Pair<String, Int>>()
    private var writeOutcome = WriteOutcome.REAL
    private var has: Int? = 2
    private var throwOnHas = false
    /** Service state reads in order (1 = service, 2 = parked); empty = the read fails. */
    private val states = ArrayDeque<Int?>()
    private var gearNow: Int? = PARK
    private var speedNow: Int? = 0
    /** What the transport's own reader sees right before the send; by default the same car. */
    private var lockedGear: () -> Int? = { gearNow }
    private var lockedSpeed: () -> Float? = { speedNow?.toFloat() }
    private val gear = FidAddresses.of("gear")

    private val locked = object : LockedReader {
        override suspend fun readFloat(dev: Int, fid: Int): Float? = lockedSpeed()
        override suspend fun readInt(dev: Int, fid: Int): Int? =
            if (dev == gear.device && fid == gear.fid) lockedGear() else error("unexpected locked read $dev/$fid")
    }

    private val writer = GuardedWriter { name, value, beforeSend ->
        if (beforeSend(locked)) { writes += name to value; writeOutcome } else WriteOutcome.TRANSIENT
    }

    private fun channel(vararg state: Int?): WiperServiceChannel {
        states.clear()
        states.addAll(state.toList())
        return WiperServiceChannel(
            writer,
            WiperReader { dev, fid ->
                assertEquals(WriteAllowlist.WIPER_DEV, dev)
                when (fid) {
                    WriteAllowlist.WIPER_SERVICE_HAS_FID -> if (throwOnHas) error("boom") else has
                    WriteAllowlist.WIPER_SERVICE_STATE_FID -> states.removeFirstOrNull()
                    else -> error("unexpected fid $fid")
                }
            },
            speed = { speedNow },
            gear = { gearNow },
        )
    }

    @Test fun `in service the flag reads 1 and the park goes through`() = runTest {
        has = 1 // Leopard 5, 2.0.3 journal: 1 while the wipers stand up
        val out = channel(1, 2).park()
        assertEquals(WiperServiceChannel.Result.OK, out.result)
        assertEquals(listOf("wiper_service_park" to 2), writes)
    }

    @Test fun `a support flag other than 1 or 2 is not equipped and writes nothing`() = runTest {
        for (value in listOf(0, 3, 65535)) {
            has = value
            assertEquals("has=$value", WiperServiceChannel.Result.NOT_EQUIPPED, channel(2).raise().result)
            assertEquals("has=$value", WiperServiceChannel.Result.NOT_EQUIPPED, channel(1).park().result)
        }
        assertTrue(writes.isEmpty())
    }

    @Test fun `an unreadable support flag is unreachable and writes nothing`() = runTest {
        for (value in listOf(null, -10011)) {
            has = value
            assertEquals("has=$value", WiperServiceChannel.Result.UNREACHABLE, channel(2).raise().result)
        }
        has = 2
        throwOnHas = true
        assertEquals(WiperServiceChannel.Result.UNREACHABLE, channel(2).raise().result)
        assertTrue(writes.isEmpty())
    }

    @Test fun `raise on P at standstill writes 1 once and the service state confirms it`() = runTest {
        val out = channel(2, 2, 1).raise()
        assertEquals(listOf("wiper_service_up" to 1), writes)
        assertEquals(WiperServiceChannel.Result.OK, out.result)
        assertTrue(out.written)
        assertEquals(1, out.state)
    }

    @Test fun `raise works in any gear and at any speed`() = runTest {
        // Owner, 2.0.1: no P / standstill gate; the gear and speed are not read at all.
        gearNow = 4
        speedNow = 60
        lockedGear = { error("raise must not read the gear at the send") }
        lockedSpeed = { error("raise must not read the speed at the send") }
        val out = channel(2, 2, 1).raise()
        assertEquals(listOf("wiper_service_up" to 1), writes)
        assertEquals(WiperServiceChannel.Result.OK, out.result)
        assertEquals(1, out.state)
    }

    @Test fun `park works in any gear and at any speed`() = runTest {
        gearNow = 4
        speedNow = 60
        lockedGear = { error("park must not read the gear at the send") }
        val out = channel(1, 2).park()
        assertEquals(listOf("wiper_service_park" to 2), writes)
        assertEquals(WiperServiceChannel.Result.OK, out.result)
        assertEquals(2, out.state)
    }

    @Test fun `a wiper already where it should be is OK without a write`() = runTest {
        assertEquals(WiperServiceChannel.Result.OK, channel(1).raise().result)
        assertEquals(WiperServiceChannel.Result.OK, channel(2).park().result)
        assertTrue(writes.isEmpty())
    }

    @Test fun `an unreadable state before does not stop a raise on P`() = runTest {
        val out = channel(null, 1).raise()
        assertEquals(listOf("wiper_service_up" to 1), writes)
        assertEquals(WiperServiceChannel.Result.OK, out.result)
    }

    @Test fun `a write the transport could not send is unreachable`() = runTest {
        writeOutcome = WriteOutcome.TRANSIENT
        val out = channel(2).raise()
        assertEquals(WiperServiceChannel.Result.UNREACHABLE, out.result)
        assertFalse(out.written)
    }

    @Test fun `a lost answer is read back - the wipers that moved are OK`() = runTest {
        writeOutcome = WriteOutcome.TRANSIENT
        val out = channel(1, 1, 2).park()
        assertEquals(WiperServiceChannel.Result.OK, out.result)
    }

    @Test fun `a state that stays parked after the write is no effect`() = runTest {
        val out = channel(2, 2, 2, 2, 2, 2, 2).raise()
        assertEquals(WiperServiceChannel.Result.NO_EFFECT, out.result)
        assertTrue(out.written)
    }

    @Test fun `a state that does not read after the write is unconfirmed`() = runTest {
        val out = channel(2).raise()
        assertEquals(WiperServiceChannel.Result.UNCONFIRMED, out.result)
        assertTrue(out.written)
    }

    private companion object {
        const val PARK = 1
    }
}
