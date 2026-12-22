package com.bydmate.app.data.vehicle

import com.bydmate.app.data.nativestack.FidCatalog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RearSeatHeatChannelTest {
    private val writes = mutableListOf<Pair<String, Int>>()
    private var reads = 0
    private var outcome = WriteOutcome.REAL

    /** The state fid answers [before], then [after] in order; the last one repeats. */
    private fun channel(
        before: Int?, vararg after: Int?,
        catalog: FidCatalog? = RearSeatCatalogs.dl4, stateFid: Int = RearSeatCatalogs.STATE_LEFT,
    ): RearSeatHeatChannel {
        val answers = listOf(before) + after.toList()
        reads = 0
        return RearSeatHeatChannel(
            SeatWriter { name, value -> writes += name to value; outcome },
            RearSeatReader { fid ->
                assertEquals(stateFid, fid)
                answers[minOf(reads++, answers.size - 1)]
            },
            { catalog },
        )
    }

    private suspend fun RearSeatHeatChannel.left(level: Int) = actuate(RearSeat.LEFT, level).result

    @Test fun `every stage from every stage, as the car's cycle off - 2 - 1 - off`() = runTest {
        // Leopard 5 journals (2.0.3/2.0.4): presses after the first were refused by a fitted-flag gate.
        assertEquals(RearSeatHeatChannel.Result.OK, channel(1, 3).left(2))
        assertEquals(RearSeatHeatChannel.Result.OK, channel(3, 2).left(1))
        assertEquals(RearSeatHeatChannel.Result.OK, channel(2, 1).left(0))
        assertEquals(listOf(3, 2, 1).map { "rear_left_seat_heat" to it }, writes)
    }

    @Test fun `ventilation cycles the same way through its own fids`() = runTest {
        // Owner, 2026-12-22: the rear vent works like the heat — off, 2, 1, off.
        fun vent() = channel(1, 3, catalog = RearSeatCatalogs.leopard5, stateFid = RearSeatCatalogs.VENT_STATE_LEFT)
        assertEquals(RearSeatHeatChannel.Result.OK, vent().actuate(RearSeat.LEFT, 2, RearSeatFunction.VENT).result)
        assertEquals(listOf("rear_left_seat_vent" to 3), writes)
        assertTrue(vent().equipped(RearSeat.LEFT, RearSeatFunction.VENT))
        assertFalse(channel(1).equipped(RearSeat.LEFT, RearSeatFunction.VENT))
    }

    @Test fun `a late state is still OK`() = runTest {
        assertEquals(RearSeatHeatChannel.Result.OK, channel(1, 1, 2).left(1))
    }

    @Test fun `no catalog is unreachable, a catalog without the seat is not equipped, nothing written`() = runTest {
        assertEquals(RearSeatHeatChannel.Result.UNREACHABLE, channel(1, 2, catalog = null).left(1))
        assertEquals(RearSeatHeatChannel.Result.NOT_EQUIPPED, channel(1, 2, catalog = FidCatalog.EMPTY).left(1))
        assertTrue(writes.isEmpty())
        assertEquals(0, reads)
    }

    @Test fun `a write the daemon did not take is unreachable and not read back`() = runTest {
        outcome = WriteOutcome.TRANSIENT
        assertEquals(RearSeatHeatChannel.Result.UNREACHABLE, channel(1, 2).left(1))
        assertEquals(1, reads) // the before-read only
    }

    @Test fun `a state that stays put is no effect, an unreadable one unconfirmed`() = runTest {
        assertEquals(RearSeatHeatChannel.Result.NO_EFFECT, channel(1, 1, 1).left(2))
        assertEquals(RearSeatHeatChannel.Result.UNCONFIRMED, channel(1, null, 0).left(2))
        assertEquals(RearSeatHeatChannel.Result.UNCONFIRMED, channel(65535, 65535, 65535).left(1))
    }

    @Test fun `equipped when the catalog has the seat`() {
        assertTrue(channel(1).equipped(RearSeat.LEFT))
        assertFalse(channel(1, catalog = null).equipped(RearSeat.LEFT))
        assertFalse(channel(1, catalog = FidCatalog.EMPTY).equipped(RearSeat.LEFT))
    }
}
