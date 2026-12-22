package com.bydmate.app.ui.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.bydmate.app.R
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.ui.settings.SectionHeader
import com.bydmate.app.ui.settings.SettingActionRow
import com.bydmate.app.ui.settings.SettingDivider
import com.bydmate.app.ui.settings.SettingInfoRow
import com.bydmate.app.ui.settings.SettingSubhead
import com.bydmate.app.ui.skin.Card
import com.bydmate.app.ui.skin.RoundedCornerShape
import com.bydmate.app.ui.skin.Text
import com.bydmate.app.ui.theme.CardSurfaceElevated
import com.bydmate.app.ui.theme.ConsumptionBad
import com.bydmate.app.ui.theme.ConsumptionGood
import com.bydmate.app.ui.theme.ConsumptionMid
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Settings › «Батарея» (AndyShaman 5.1.0's cells and 12 V trend): the stored readings and the live cells window. */
@Composable
internal fun BatterySection(vm: BatteryViewModel = hiltViewModel()) {
    val ui = vm.ui()
    // The BMS stream must not outlive the screen: a driver who leaves the app forgets the window.
    LifecycleStartEffect(vm) { onStopOrDispose { vm.closeWindow() } }
    BatterySectionContent(ui.cells, ui.v12, vm::openWindow)
    ui.live?.let { BatteryCellsWindow(it, vm::closeWindow) }
}

@Composable
internal fun BatterySectionContent(cells: CellHistory, v12: V12History, onOpen: () -> Unit) {
    SectionHeader(stringResource(R.string.battery_cells_title))
    SectionCard {
        val last = cells.latest
        if (last == null) {
            SettingInfoRow(stringResource(R.string.battery_cells_none_title), stringResource(R.string.battery_cells_none_desc))
        } else {
            LastReading(cells)
        }
        SettingDivider()
        SettingActionRow(
            title = stringResource(R.string.battery_cells_live_title),
            description = stringResource(R.string.battery_cells_live_desc),
            buttonLabel = stringResource(R.string.battery_cells_open),
            onClick = onOpen,
        )
        if (cells.days.isNotEmpty()) {
            SettingDivider()
            SettingSubhead(stringResource(R.string.battery_dynamics_title))
            SpreadChart(cells.days, Modifier.fillMaxWidth().padding(vertical = 6.dp))
            cells.laggard?.let {
                Hint(stringResource(R.string.battery_dynamics_laggard, it.cellIndex1Based, it.timesLow, it.snapshots, it.avgDeviationMv))
            }
        }
    }
    SectionHeader(stringResource(R.string.battery_v12_title))
    SectionCard {
        SettingSubhead(stringResource(R.string.battery_v12_chart))
        if (v12.days.isEmpty()) {
            Hint(stringResource(R.string.battery_v12_none))
        } else {
            V12Chart(v12.days, Modifier.fillMaxWidth().padding(vertical = 6.dp))
            val alert = v12.alert
            if (alert != null) {
                Hint(stringResource(R.string.battery_v12_alert, alert.lowDays, alert.windowDays), ConsumptionBad)
            } else {
                Hint(stringResource(R.string.battery_v12_ok, volts(v12.days.last().minV)))
            }
        }
        v12.soh?.let {
            SettingDivider()
            Hint(stringResource(R.string.battery_soh, String.format(Locale.getDefault(), "%.0f", it)), TextPrimary)
        }
    }
}

@Composable
private fun LastReading(cells: CellHistory) {
    val last = cells.latest ?: return
    val level = spreadColor(last.deltaMv)
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(
                R.string.battery_cells_last,
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, LocalConfiguration.current.locales[0]).format(Date(last.timestamp)),
                last.soc?.let { "$it %" } ?: "—",
            ),
            color = TextSecondary, fontSize = 13.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.battery_cells_spread, last.deltaMv), color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            VerdictChip(spreadVerdict(last.deltaMv, cells.laggard?.cellIndex1Based), level)
        }
        Text(
            stringResource(R.string.battery_cells_extremes, last.minMv, last.minCellIdx, last.maxMv, last.maxCellIdx),
            color = TextSecondary, fontSize = 13.sp,
        )
    }
}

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

@Composable
private fun Hint(text: String, color: Color = TextSecondary) {
    Text(text, color = color, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { content() }
    }
}

internal fun volts(v: Double): String = String.format(Locale.getDefault(), "%.1f", v)
