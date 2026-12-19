package com.bydmate.app.ui.battery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bydmate.app.R
import com.bydmate.app.domain.battery.CellTileLevel
import com.bydmate.app.domain.battery.PackEvaluation
import com.bydmate.app.domain.battery.PackVerdictKind
import com.bydmate.app.helper.cells.CellStreamProtocol
import com.bydmate.app.ui.skin.Card
import com.bydmate.app.ui.skin.RoundedCornerShape
import com.bydmate.app.ui.skin.Text
import com.bydmate.app.ui.theme.CardBorder
import com.bydmate.app.ui.theme.CardSurface
import com.bydmate.app.ui.theme.CardSurfaceElevated
import com.bydmate.app.ui.theme.ConsumptionBad
import com.bydmate.app.ui.theme.ConsumptionGood
import com.bydmate.app.ui.theme.ConsumptionMid
import com.bydmate.app.ui.theme.ScaledDialogContent
import com.bydmate.app.ui.theme.TextMuted
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary

/** The live cells, while the stream runs (the window open): verdict, extremes, one tile per cell. */
@Composable
internal fun BatteryCellsWindow(live: LiveCells, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ScaledDialogContent { BatteryCellsPanel(live, onClose) }
    }
}

/** The window's card, apart from its dialog (the screenshot test draws it). */
@Composable
internal fun BatteryCellsPanel(live: LiveCells, onClose: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.systemBarsPadding().widthIn(max = WINDOW_MAX).fillMaxWidth().padding(24.dp),
    ) {
        Column(Modifier.padding(start = 22.dp, end = 12.dp, top = 8.dp, bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.battery_cells_title), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.padding(start = 14.dp))
                live.evaluation?.let { VerdictChip(verdictText(it), verdictColor(it)) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.battery_close), tint = TextSecondary)
                }
            }
            Box(Modifier.heightIn(max = BODY_MAX).padding(end = 10.dp)) { Body(live) }
        }
    }
}

@Composable
private fun Body(live: LiveCells) {
    when (live.phase) {
        CellsPhase.UNAVAILABLE -> Status(stringResource(R.string.battery_window_unavailable))
        CellsPhase.COLLECTING -> Status(stringResource(R.string.battery_window_collecting, live.cellsMv.count { it > 0 }))
        CellsPhase.LIVE -> Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            live.evaluation?.let { Stats(it) }
            Tiles(live.cellsMv, live.evaluation?.tileLevels.orEmpty())
            temps(live.tempsC)?.let { Text(it, color = TextSecondary, fontSize = 13.sp) }
        }
    }
}

@Composable
private fun Status(text: String) = Text(text, color = TextSecondary, fontSize = 15.sp, modifier = Modifier.padding(vertical = 24.dp))

@Composable
private fun Stats(e: PackEvaluation) {
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Stat(stringResource(R.string.battery_window_min), "${e.minMv} · №${e.minCellIndex1Based}")
        Stat(stringResource(R.string.battery_window_max), "${e.maxMv} · №${e.maxCellIndex1Based}")
        Stat(stringResource(R.string.battery_window_median), "${e.medianMv}")
        Stat(stringResource(R.string.battery_window_spread), stringResource(R.string.battery_mv, e.deltaMv))
    }
}

@Composable
private fun Stat(name: String, value: String) {
    Column {
        Text(name, color = TextMuted, fontSize = 12.sp)
        Text(value, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** [PER_ROW] tiles a row; a cell no frame reported yet (0 mV) shows a dash. */
@Composable
private fun Tiles(cellsMv: List<Int>, levels: List<CellTileLevel>) {
    Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
        cellsMv.chunked(PER_ROW).forEachIndexed { row, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                chunk.forEachIndexed { k, mv ->
                    val i = row * PER_ROW + k
                    Tile(i + 1, mv, tileColor(levels.getOrNull(i)), Modifier.weight(1f))
                }
                repeat(PER_ROW - chunk.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Tile(number: Int, mv: Int, color: Color?, modifier: Modifier) {
    Column(
        modifier.background(color?.copy(alpha = 0.16f) ?: CardSurfaceElevated, RoundedCornerShape(6.dp)).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$number", color = TextMuted, fontSize = 10.sp, textAlign = TextAlign.Center)
        Text(if (mv > 0) "$mv" else "—", color = color ?: TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** Calm cells keep the plain tile; only watch and critical ones take a colour. */
private fun tileColor(level: CellTileLevel?): Color? = when (level) {
    CellTileLevel.WARN -> ConsumptionMid
    CellTileLevel.CRIT -> ConsumptionBad
    else -> null
}

@Composable
private fun temps(tempsC: List<Int>): String? {
    val known = tempsC.filter { it != CellStreamProtocol.TEMP_MISSING }
    if (known.isEmpty()) return null
    return stringResource(R.string.battery_window_temps, known.min(), known.max())
}

@Composable
private fun verdictText(e: PackEvaluation): String = when (e.verdict) {
    PackVerdictKind.OK -> stringResource(R.string.battery_verdict_ok)
    PackVerdictKind.WARN_SPREAD -> stringResource(R.string.battery_verdict_warn)
    PackVerdictKind.CRIT_SPREAD -> stringResource(R.string.battery_verdict_crit)
    PackVerdictKind.PERSISTENT_LAGGARD -> stringResource(R.string.battery_verdict_laggard, e.topLaggard?.cellIndex1Based ?: 0)
    PackVerdictKind.CHARGING -> stringResource(R.string.battery_verdict_charging)
    PackVerdictKind.DRIVING -> stringResource(R.string.battery_verdict_driving)
    PackVerdictKind.HIGH_CURRENT -> stringResource(R.string.battery_verdict_current)
    PackVerdictKind.OUTSIDE_SOC_BAND -> stringResource(R.string.battery_verdict_soc)
}

private fun verdictColor(e: PackEvaluation): Color = when (e.verdict) {
    PackVerdictKind.OK -> ConsumptionGood
    PackVerdictKind.WARN_SPREAD, PackVerdictKind.PERSISTENT_LAGGARD -> ConsumptionMid
    PackVerdictKind.CRIT_SPREAD -> ConsumptionBad
    else -> TextSecondary
}

private val WINDOW_MAX = 1200.dp
/** The window fits the car's 604 dp screen with its frame. */
private val BODY_MAX = 440.dp
private val TILE_GAP = 4.dp
private const val PER_ROW = 16
