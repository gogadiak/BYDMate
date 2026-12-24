package com.bydmate.app.ui.battery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.bydmate.app.R
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import java.util.Locale

/** The batteries' days on the Settings board, and the live cells window its «Ячейки» button opens. */
@Composable
internal fun BatteriesCard(modifier: Modifier, vm: BatteryViewModel = hiltViewModel()) {
    val ui = vm.ui()
    // The BMS stream must not outlive the screen: a driver who leaves the app forgets the window.
    LifecycleStartEffect(vm) { onStopOrDispose { vm.closeWindow() } }
    BatteryTrends(ui.cells, ui.v12, modifier)
    ui.live?.let { BatteryCellsWindow(it, vm::closeWindow) }
}

/** The pack's spread over the 12 V minimum, one above the other: each its last figure and verdict, then its days. */
@Composable
internal fun BatteryTrends(cells: CellHistory, v12: V12History, modifier: Modifier) =
    BoardCard(R.drawable.gr_ic_battery, stringResource(R.string.settings_section_batteries), modifier) {
        val p = LocalGr.current
        val spread = cells.latest?.deltaMv
        val spreadInk = p.spreadColor(spread ?: 0)
        Trend(
            stringResource(R.string.battery_cells_spread), spread?.toString(), stringResource(R.string.battery_unit_mv),
            spreadVerdict(spread ?: 0, cells.laggard?.cellIndex1Based), spreadInk, stringResource(R.string.battery_cells_none_desc),
        ) { SpreadChart(cells.days, Modifier.fillMaxSize()) }
        val weak = v12.alert != null
        Trend(
            stringResource(R.string.battery_v12_title), v12.days.lastOrNull()?.let { volts(it.minV) }, stringResource(R.string.battery_unit_v),
            stringResource(if (weak) R.string.battery_v12_weak else R.string.battery_verdict_ok), if (weak) p.heat else p.electric,
            stringResource(R.string.battery_v12_none),
        ) { V12Chart(v12.days, Modifier.fillMaxSize()) }
    }

/** [value] null: no reading yet, [none] says when the first one comes. */
@Composable
private fun ColumnScope.Trend(
    title: String, value: String?, unit: String, verdict: String, ink: Color, none: String, chart: @Composable () -> Unit,
) = Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(16))) {
    val p = LocalGr.current
    Column(Modifier.width(px(190)), Arrangement.spacedBy(px(8))) {
        FitText(title, grStyle(GrType.TILE, GrType.W_LABEL, color = p.textSecondary, tnum = false), 26f, 20f, Modifier.fillMaxWidth(), lineBox = true)
        if (value == null) return@Column
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, maxLines = 1, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = ink))
            GrNote(unit, Modifier.padding(start = px(8), bottom = px(6)))
        }
        GrNote(verdict, color = ink, maxLines = 2)
    }
    Box(Modifier.weight(1f).fillMaxHeight()) { if (value == null) GrNote(none) else chart() }
}

@Composable
private fun spreadVerdict(deltaMv: Int, laggard: Int?): String = when {
    deltaMv >= CellAnalyzer.SPREAD_CRIT_MV -> stringResource(R.string.battery_verdict_crit)
    laggard != null -> stringResource(R.string.battery_verdict_laggard, laggard)
    deltaMv >= CellAnalyzer.SPREAD_WARN_MV -> stringResource(R.string.battery_verdict_warn)
    else -> stringResource(R.string.battery_verdict_ok)
}

/** The pack spread bands of [CellAnalyzer], as colours. */
internal fun GrPalette.spreadColor(deltaMv: Int): Color = when {
    deltaMv >= CellAnalyzer.SPREAD_CRIT_MV -> heat
    deltaMv >= CellAnalyzer.SPREAD_WARN_MV -> fuel
    else -> electric
}

internal fun volts(v: Double): String = String.format(Locale.getDefault(), "%.1f", v)
