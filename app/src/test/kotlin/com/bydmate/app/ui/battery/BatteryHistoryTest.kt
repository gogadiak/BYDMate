package com.bydmate.app.ui.battery

import com.bydmate.app.data.local.entity.BatterySnapshotEntity
import com.bydmate.app.data.local.entity.CellSnapshotEntity
import com.bydmate.app.domain.battery.CellBlobCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the Settings «Батарея» section reads from the stored rows. */
class BatteryHistoryTest {

    private val day = 86_400_000L
    private val t0 = 1_800_000_000_000L

    private fun snapshot(at: Long, cells: IntArray) = CellSnapshotEntity(
        timestamp = at, dayKey = "", slot = "REST", cellCount = cells.size,
        cellsMvBlob = CellBlobCodec.encodeCellsMv(cells), tempsCBlob = ByteArray(0),
        minMv = cells.min(), maxMv = cells.max(), medianMv = 0, deltaMv = cells.max() - cells.min(),
        minCellIdx = cells.indexOf(cells.min()) + 1, maxCellIdx = cells.indexOf(cells.max()) + 1, honest = true,
    )

    private fun daily(at: Long, v12: Double?, soh: Double? = null) =
        BatterySnapshotEntity(timestamp = at, socStart = 50, socEnd = 50, kwhCharged = 0.0, voltage12v = v12, sohPercent = soh)

    @Test
    fun `the dynamics run oldest first, one bar per honest snapshot, with the newest as the summary`() {
        val newestFirst = listOf(
            snapshot(t0 + 2 * day, intArrayOf(3300, 3310, 3305)),
            snapshot(t0 + day, intArrayOf(3300, 3320, 3305)),
            snapshot(t0, intArrayOf(3300, 3330, 3305)),
        )

        val h = cellHistory(newestFirst)

        assertEquals(listOf(30, 20, 10), h.days.map { it.deltaMv })
        assertEquals(t0 + 2 * day, h.latest?.timestamp)
        assertNull(h.laggard)
    }

    @Test
    fun `a cell that trails the median in three snapshots is named`() {
        val lagging = intArrayOf(3300, 3300, 3270, 3300)
        val h = cellHistory(List(3) { snapshot(t0 - it * day, lagging) })

        assertEquals(3, h.laggard?.cellIndex1Based)
        assertEquals(3, h.laggard?.timesLow)
    }

    @Test
    fun `the 12 V trend reads only the daily rows, oldest first, and warns at 3 low days of the last 5`() {
        val charge = BatterySnapshotEntity(timestamp = t0, socStart = 20, socEnd = 80, kwhCharged = 20.0, chargeId = 7, voltage12v = 11.0)
        val rows = listOf(
            charge,
            daily(t0 + 4 * day, 12.3, soh = 97.0),
            daily(t0 + 3 * day, 12.4),
            daily(t0 + 2 * day, 12.6),
            daily(t0 + day, 12.2, soh = 98.0),
            daily(t0, 12.7),
        )

        val h = v12History(rows)

        assertEquals(listOf(12.7, 12.2, 12.6, 12.4, 12.3), h.days.map { it.minV })
        assertEquals(3, h.alert?.lowDays)
        assertEquals(97.0, h.soh ?: Double.NaN, 1e-9)
    }

    @Test
    fun `two low days are no warning, and no rows give an empty trend`() {
        val rows = listOf(daily(t0 + 2 * day, 12.3), daily(t0 + day, 12.8), daily(t0, 12.2))

        assertNull(v12History(rows).alert)
        assertEquals(emptyList<Any>(), v12History(emptyList()).days)
    }
}
