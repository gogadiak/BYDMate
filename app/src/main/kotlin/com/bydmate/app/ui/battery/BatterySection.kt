package com.bydmate.app.ui.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.bydmate.app.R
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.ui.settings.SettingActionRow
import com.bydmate.app.ui.settings.SettingCard
import com.bydmate.app.ui.skin.RoundedCornerShape
import com.bydmate.app.ui.skin.Text
import com.bydmate.app.ui.theme.ConsumptionBad
import com.bydmate.app.ui.theme.ConsumptionGood
import com.bydmate.app.ui.theme.ConsumptionMid
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary
import java.util.Locale

/** The batteries on Settings › «Машина»: their trends, the live cells window and, in its card, [moreRows]. */
@Composable
internal fun BatterySection(vm: BatteryViewModel = hiltViewModel(), moreRows: @Composable () -> Unit) {
    val ui = vm.ui()
    // The BMS stream must not outlive the screen: a driver who leaves the app forgets the window.
    LifecycleStartEffect(vm) { onStopOrDispose { vm.closeWindow() } }
    BatterySectionContent(ui.cells, ui.v12, vm::openWindow, moreRows)
    ui.live?.let { BatteryCellsWindow(it, vm::closeWindow) }
}

@Composable
internal fun BatterySectionContent(cells: CellHistory, v12: V12History, onOpen: () -> Unit, moreRows: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CellsTrend(cells, Modifier.weight(1f))
        V12Trend(v12, Modifier.weight(1f))
    }
    SettingCard {
        SettingActionRow(
            title = stringResource(R.string.battery_cells_title),
            description = v12.soh?.let { stringResource(R.string.battery_soh, String.format(Locale.getDefault(), "%.0f", it)) }
                ?: stringResource(R.string.battery_cells_live_desc),
            buttonLabel = stringResource(R.string.settings_open),
            onClick = onOpen,
        )
        moreRows()
    }
}

/** The pack spread day by day, its last value and verdict in the title. */
@Composable
private fun CellsTrend(cells: CellHistory, modifier: Modifier) {
    val last = cells.latest
    if (last == null) {
        TrendCard(modifier, stringResource(R.string.battery_cells_title)) { NoReadings(stringResource(R.string.battery_cells_none_desc)) }
        return
    }
    TrendCard(
        modifier, stringResource(R.string.battery_cells_spread, last.deltaMv),
        verdict = { VerdictChip(spreadVerdict(last.deltaMv, cells.laggard?.cellIndex1Based), spreadColor(last.deltaMv)) },
    ) { SpreadChart(cells.days, Modifier.fillMaxWidth()) }
}

/** The 12 V minimum day by day, the last one in the title. */
@Composable
private fun V12Trend(v12: V12History, modifier: Modifier) {
    val last = v12.days.lastOrNull()
    if (last == null) {
        TrendCard(modifier, stringResource(R.string.battery_v12_title)) { NoReadings(stringResource(R.string.battery_v12_none)) }
        return
    }
    val weak = v12.alert != null
    TrendCard(
        modifier, stringResource(R.string.battery_v12_last, volts(last.minV)),
        verdict = {
            VerdictChip(
                stringResource(if (weak) R.string.battery_v12_weak else R.string.battery_verdict_ok),
                if (weak) ConsumptionBad else ConsumptionGood,
            )
        },
    ) { V12Chart(v12.days, Modifier.fillMaxWidth()) }
}

@Composable
private fun TrendCard(modifier: Modifier, title: String, verdict: @Composable () -> Unit = {}, chart: @Composable () -> Unit) {
    SettingCard(modifier) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            verdict()
        }
        chart()
    }
}

/** As tall as the chart it stands for: the two cards stay equal. */
@Composable
private fun NoReadings(text: String) = Text(text, color = TextSecondary, fontSize = 13.sp, modifier = Modifier.height(CHART_DP.dp))

@Composable
internal fun VerdictChip(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.background(color.copy(alpha = 0.14f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun spreadVerdict(deltaMv: Int, laggard: Int?): String = when {
    deltaMv >= CellAnalyzer.SPREAD_CRIT_MV -> stringResource(R.string.battery_verdict_crit)
    laggard != null -> stringResource(R.string.battery_verdict_laggard, laggard)
    deltaMv >= CellAnalyzer.SPREAD_WARN_MV -> stringResource(R.string.battery_verdict_warn)
    else -> stringResource(R.string.battery_verdict_ok)
}

/** The pack spread bands of [CellAnalyzer], as colours. */
internal fun spreadColor(deltaMv: Int): Color = when {
    deltaMv >= CellAnalyzer.SPREAD_CRIT_MV -> ConsumptionBad
    deltaMv >= CellAnalyzer.SPREAD_WARN_MV -> ConsumptionMid
    else -> ConsumptionGood
}

internal fun volts(v: Double): String = String.format(Locale.getDefault(), "%.1f", v)
