package com.bydmate.app.ui.battery

import com.bydmate.app.data.local.entity.BatterySnapshotEntity
import com.bydmate.app.data.local.entity.CellSnapshotEntity
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.domain.battery.CellBlobCodec
import com.bydmate.app.domain.battery.DailyBatteryRules
import com.bydmate.app.domain.battery.DailyV12Point
import com.bydmate.app.domain.battery.PersistentLaggard
import com.bydmate.app.domain.battery.V12TrendAlert
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One bar of the daily dynamics: the cell spread of one honest snapshot. */
data class CellDay(val timestamp: Long, val deltaMv: Int)

/** The stored honest snapshots as the section shows them: [days] oldest first, [latest] the newest. */
data class CellHistory(
    val days: List<CellDay> = emptyList(),
    val latest: CellSnapshotEntity? = null,
    val laggard: PersistentLaggard? = null,
)

/** The daily 12 V minimum, oldest first, its early warning, and the newest BMS SoH. */
data class V12History(
    val days: List<DailyV12Point> = emptyList(),
    val alert: V12TrendAlert? = null,
    val soh: Double? = null,
)

/** [newestFirst] as the DAO returns it. */
internal fun cellHistory(newestFirst: List<CellSnapshotEntity>): CellHistory = CellHistory(
    days = newestFirst.reversed().map { CellDay(it.timestamp, it.deltaMv) },
    latest = newestFirst.firstOrNull(),
    laggard = CellAnalyzer.findPersistentLaggards(
        newestFirst.map { CellAnalyzer.HonestCellRecord(it.timestamp, CellBlobCodec.decodeCellsMv(it.cellsMvBlob), it.batTempMin) },
    ).firstOrNull(),
)

/** The daily rows of battery_snapshots (no charge behind them) out of [rows], any order. */
internal fun v12History(rows: List<BatterySnapshotEntity>, days: Int = TREND_DAYS): V12History {
    val byTime = rows.sortedBy { it.timestamp }
    val points = byTime
        .filter { it.chargeId == null && it.kwhCharged == 0.0 }
        .mapNotNull { row -> row.voltage12v?.let { DailyV12Point(dayKey(row.timestamp), it) } }
        .takeLast(days)
    return V12History(
        days = points,
        alert = DailyBatteryRules.detectV12LowTrend(points),
        soh = byTime.asReversed().firstNotNullOfOrNull { DailyBatteryRules.validBmsSoh(it.sohPercent) },
    )
}

private fun dayKey(ms: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))

/** A month of daily minimums on the chart. */
private const val TREND_DAYS = 30
