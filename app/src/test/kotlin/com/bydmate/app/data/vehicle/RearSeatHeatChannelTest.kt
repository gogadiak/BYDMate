package com.bydmate.app.data.vehicle

import com.bydmate.app.data.nativestack.FidCatalog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RearSeatHeatChannelTest {
    private val stateFid = RearSeatCatalogs.STATE_LEFT
    private val hasFid = RearSeatCatalogs.HAS_LEFT

    private val writes = mutableListOf<Pair<String, Int>>()
    private val reads = mutableListOf<Int>()
    private var outcome = WriteOutcome.REAL

    /** Per fid, the answers in order; the last one repeats. */
    private fun channel(
        queues: Map<Int, List<Int?>>,
        catalog: FidCatalog? = RearSeatCatalogs.dl4,
    ): RearSeatHeatChannel {
        val pos = mutableMapOf<Int, Int>()
        return RearSeatHeatChannel(
            SeatWriter { name, value -> writes += name to value; outcome },
            RearSeatReader { fid ->
                reads += fid
                val q = queues[fid] ?: return@RearSeatReader null
                val i = pos.getOrDefault(fid, 0)
                pos[fid] = i + 1
                q[minOf(i, q.size - 1)]
            },
            { catalog },
        )
    }

    private fun states(has: Int?, before: Int?, vararg after: Int?) =
        mapOf(hasFid to listOf(has), stateFid to listOf(before) + after.toList())

    @Test fun `a state that follows is OK and writes level plus one`() = runTest {
        val out = channel(states(1, 1, 2)).actuate(RearSeat.LEFT, 1)
        assertEquals(RearSeatHeatChannel.Result.OK, out.result)
        assertEquals(listOf("rear_left_seat_heat" to 2), writes)
    }

    @Test fun `off writes 1`() = runTest {
        val out = channel(states(1, 3, 1)).actuate(RearSeat.LEFT, 0)
        assertEquals(RearSeatHeatChannel.Result.OK, out.result)
        assertEquals(listOf("rear_left_seat_heat" to 1), writes)
    }

    @Test fun `has not 1 is NotEquipped and writes nothing`() = runTest {
        for (has in listOf(0, 2, 65535)) {
            val out = channel(states(has, 1, 2)).actuate(RearSeat.LEFT, 1)
            assertEquals("has=$has", RearSeatHeatChannel.Result.NOT_EQUIPPED, out.result)
        }
        assertTrue(writes.isEmpty())
    }

    @Test fun `an unreadable has is unreachable and writes nothing`() = runTest {
        for (has in listOf(null, -10011)) {
            val out = channel(states(has, 1, 2)).actuate(RearSeat.LEFT, 1)
            assertEquals("has=$has", RearSeatHeatChannel.Result.UNREACHABLE, out.result)
        }
        assertTrue(writes.isEmpty())
    }

    @Test fun `no catalog is unreachable, a catalog without the symbols is NotEquipped`() = runTest {
        val q = states(1, 1, 2)
        assertEquals(RearSeatHeatChannel.Result.UNREACHABLE, channel(q, catalog = null).actuate(RearSeat.LEFT, 1).result)
        assertEquals(RearSeatHeatChannel.Result.NOT_EQUIPPED, channel(q, catalog = FidCatalog.EMPTY).actuate(RearSeat.LEFT, 1).result)
        assertTrue(writes.isEmpty())
        assertFalse(stateFid in reads)
    }

    @Test fun `a write the daemon did not take is unreachable and not read back`() = runTest {
        outcome = WriteOutcome.TRANSIENT
        val out = channel(states(1, 1, 2)).actuate(RearSeat.LEFT, 1)
        assertEquals(RearSeatHeatChannel.Result.UNREACHABLE, out.result)
        assertEquals(1, reads.count { it == stateFid }) // the before-read only
    }

    @Test fun `a state that stays where it was is no effect`() = runTest {
        val out = channel(states(1, 1, 1, 1)).actuate(RearSeat.LEFT, 2)
        assertEquals(RearSeatHeatChannel.Result.NO_EFFECT, out.result)
    }

    @Test fun `an unreadable or foreign state is unconfirmed`() = runTest {
        val out = channel(states(1, 1, null, 0)).actuate(RearSeat.LEFT, 2)
        assertEquals(RearSeatHeatChannel.Result.UNCONFIRMED, out.result)
    }

    @Test fun `unreadable states before and after are unconfirmed, not no effect`() = runTest {
        assertEquals(RearSeatHeatChannel.Result.UNCONFIRMED, channel(states(1, null, null, null)).actuate(RearSeat.LEFT, 1).result)
        assertEquals(RearSeatHeatChannel.Result.UNCONFIRMED, channel(states(1, 65535, 65535, 65535)).actuate(RearSeat.LEFT, 1).result)
    }

    @Test fun `a late state is still OK`() = runTest {
        val out = channel(states(1, 1, 1, 2)).actuate(RearSeat.LEFT, 1)
        assertEquals(RearSeatHeatChannel.Result.OK, out.result)
    }

    @Test fun `equipped only when the full catalog and has 1`() = runTest {
        assertTrue(channel(states(1, 1)).equipped(RearSeat.LEFT))
        assertFalse(channel(states(0, 1)).equipped(RearSeat.LEFT))
        assertFalse(channel(states(null, 1)).equipped(RearSeat.LEFT))
        assertFalse(channel(states(1, 1), catalog = null).equipped(RearSeat.LEFT))
        assertFalse(channel(states(1, 1), catalog = FidCatalog.EMPTY).equipped(RearSeat.LEFT))
    }

    /** The channel with the AC attempt; [ac] answers per dev=1000 fid, the last answer repeats. */
    private fun acChannel(queues: Map<Int, List<Int?>>, ac: Map<Int, List<Int?>>): RearSeatHeatChannel {
        val pos = mutableMapOf<Int, Int>()
        fun answer(m: Map<Int, List<Int?>>, key: String, fid: Int): Int? {
            val q = m[fid] ?: return null
            val i = pos.getOrDefault(key.hashCode() * 31 + fid, 0)
            pos[key.hashCode() * 31 + fid] = i + 1
            return q[minOf(i, q.size - 1)]
        }
        return RearSeatHeatChannel(
            SeatWriter { name, value -> writes += name to value; outcome },
            RearSeatReader { fid -> reads += fid; answer(queues, "s", fid) },
            { RearSeatCatalogs.dl4 },
            acReader = RearSeatReader { fid -> answer(ac, "a", fid) },
        )
    }

    @Test fun `stage 2 through the AC device when its fids confirm it`() = runTest {
        val ac = mapOf(RearSeatAc.statusFid(RearSeat.LEFT) to listOf(1), RearSeatAc.levelFid(RearSeat.LEFT) to listOf(2))
        val out = acChannel(states(1, 2), ac).actuate(RearSeat.LEFT, 2)
        assertEquals(RearSeatHeatChannel.Result.OK, out.result)
        assertEquals(listOf("rear_left_seat_heat_switch" to 1, "rear_left_seat_heat_level" to 2), writes)
    }

    @Test fun `off through the AC device writes the switch only`() = runTest {
        val ac = mapOf(RearSeatAc.statusFid(RearSeat.LEFT) to listOf(2))
        val out = acChannel(states(1, 3), ac).actuate(RearSeat.LEFT, 0)
        assertEquals(RearSeatHeatChannel.Result.OK, out.result)
        assertEquals(listOf("rear_left_seat_heat_switch" to 2), writes)
    }

    @Test fun `an AC device that does not confirm leaves it to the Setting set`() = runTest {
        val ac = mapOf(RearSeatAc.statusFid(RearSeat.LEFT) to listOf(0))
        val out = acChannel(states(1, 1, 2), ac).actuate(RearSeat.LEFT, 1)
        assertEquals(RearSeatHeatChannel.Result.OK, out.result)
        assertEquals(
            listOf("rear_left_seat_heat_switch" to 1, "rear_left_seat_heat_level" to 1, "rear_left_seat_heat" to 2),
            writes,
        )
    }

    @Test fun `the AC level reads 0 off, 1-2 on, anything else nothing`() {
        assertEquals(0, RearSeatAc.level(2, null))
        assertEquals(2, RearSeatAc.level(1, 2))
        assertEquals(null, RearSeatAc.level(1, 0))
        assertEquals(null, RearSeatAc.level(0, 2))
        assertEquals(null, RearSeatAc.level(null, null))
    }
}
