package com.bydmate.app.data.vehicle

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Front wiper service position: raise (1) and park (2) on the state fid's answer, no other gate. */
class WiperServiceChannelTest {
    private val writes = mutableListOf<Pair<String, Int>>()
    private var writeOutcome = WriteOutcome.REAL
    /** Service state reads in order (1 = service, 2 = parked); empty = the read fails. */
    private val states = ArrayDeque<Int?>()

    private fun channel(vararg state: Int?): WiperServiceChannel {
        states.clear()
        states.addAll(state.toList())
        return WiperServiceChannel(
            GuardedWriter { name, value, beforeSend ->
                assertTrue(beforeSend(NoLockedReads))
                writes += name to value
                writeOutcome
            },
            WiperReader { dev, fid ->
                assertEquals(WriteAllowlist.WIPER_DEV, dev)
                assertEquals(WriteAllowlist.WIPER_SERVICE_STATE_FID, fid)
                states.removeFirstOrNull()
            },
        )
    }

    private object NoLockedReads : LockedReader {
        override suspend fun readFloat(dev: Int, fid: Int): Float? = error("no locked read")
        override suspend fun readInt(dev: Int, fid: Int): Int? = error("no locked read")
    }

    @Test fun `raise then park, as the car's menu switch`() = runTest {
        // Leopard 5, 2.0.4 journal: raise 2 -> [2,2,1], park 1 -> [2].
        assertEquals(WiperServiceChannel.Result.OK, channel(2, 2, 2, 1).raise().result)
        assertEquals(WiperServiceChannel.Result.OK, channel(1, 2).park().result)
        assertEquals(listOf("wiper_service_up" to 1, "wiper_service_park" to 2), writes)
    }

    @Test fun `a wiper already where it should be is OK without a write`() = runTest {
        assertEquals(WiperServiceChannel.Result.OK, channel(2).park().result)
        assertEquals(WiperServiceChannel.Result.OK, channel(1).raise().result)
        assertTrue(writes.isEmpty())
    }

    @Test fun `a lost answer is read back - the wipers that moved are OK, still ones unreachable`() = runTest {
        writeOutcome = WriteOutcome.TRANSIENT
        assertEquals(WiperServiceChannel.Result.OK, channel(1, 1, 2).park().result)
        assertEquals(WiperServiceChannel.Result.UNREACHABLE, channel(2).raise().result)
    }

    @Test fun `a state that stays put is no effect, an unreadable one unconfirmed`() = runTest {
        assertEquals(WiperServiceChannel.Result.NO_EFFECT, channel(2, 2, 2, 2, 2, 2, 2).raise().result)
        assertEquals(WiperServiceChannel.Result.UNCONFIRMED, channel(2).raise().result)
    }

    /** The service-state reads in order, and the auto-wiper switch as the car reports it (null = read failed). */
    private fun channelWithAutoWipers(autoWipers: Int?, vararg state: Int?): WiperServiceChannel {
        states.clear()
        states.addAll(state.toList())
        val auto = com.bydmate.app.data.nativestack.FidAddresses.of("autoWipers")
        return WiperServiceChannel(
            GuardedWriter { name, value, _ -> writes += name to value; writeOutcome },
            WiperReader { dev, fid -> if (dev == auto.device && fid == auto.fid) autoWipers else states.removeFirstOrNull() },
        )
    }

    // Yuan Plus 26.06 (AndyShaman 5.1.1, #397): with auto wipers on the firmware holds the service position.
    @Test fun `a raise the auto wipers hold back says so`() = runTest {
        val outcome = channelWithAutoWipers(1, 2, 2, 2, 2, 2, 2, 2).raise()

        assertEquals(WiperServiceChannel.Result.BLOCKED, outcome.result)
        assertEquals(WiperServiceChannel.AUTO_WIPERS, outcome.verdict)
    }

    @Test fun `with auto wipers off, unread, or on a park, a no-effect stays a no-effect`() = runTest {
        assertEquals(WiperServiceChannel.Result.NO_EFFECT, channelWithAutoWipers(0, 2, 2, 2, 2, 2, 2, 2).raise().result)
        assertEquals(WiperServiceChannel.Result.NO_EFFECT, channelWithAutoWipers(null, 2, 2, 2, 2, 2, 2, 2).raise().result)
        assertEquals(WiperServiceChannel.Result.NO_EFFECT, channelWithAutoWipers(1, 1, 1, 1, 1, 1, 1, 1).park().result)
    }
}
