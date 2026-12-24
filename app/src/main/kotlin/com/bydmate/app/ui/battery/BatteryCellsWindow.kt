package com.bydmate.app.ui.battery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.domain.battery.CellTileLevel
import com.bydmate.app.domain.battery.PackEvaluation
import com.bydmate.app.domain.battery.PackVerdictKind
import com.bydmate.app.helper.cells.CellStreamProtocol
import com.bydmate.app.ui.design.Chip
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrFigure
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px

/** The live cells, while the stream runs (the window open): verdict, extremes, one tile per cell. */
@Composable
internal fun BatteryCellsWindow(live: LiveCells, onClose: () -> Unit) = GrWindow(
    R.drawable.gr_ic_battery, stringResource(R.string.battery_cells_title), onClose,
    aside = { live.evaluation?.let { Chip(verdictText(it), tint = LocalGr.current.verdictColor(it)) } },
) {
    when (live.phase) {
        CellsPhase.UNAVAILABLE -> Status(stringResource(R.string.battery_window_unavailable))
        CellsPhase.COLLECTING -> Status(stringResource(R.string.battery_window_collecting, live.cellsMv.count { it > 0 }))
        CellsPhase.LIVE -> {
            live.evaluation?.let { Figures(it, live.tempsC) }
            Tiles(live.cellsMv, live.evaluation?.tileLevels.orEmpty())
        }
    }
}

@Composable
private fun Status(text: String) = GrBody(text, Modifier.padding(vertical = px(48)), LocalGr.current.textSecondary)

@Composable
private fun Figures(e: PackEvaluation, sensors: List<Int>) = Row(
    Modifier.fillMaxWidth().padding(bottom = px(GR_GAP)).height(px(112)), horizontalArrangement = Arrangement.spacedBy(px(GR_GAP)),
) {
    val mv = stringResource(R.string.battery_unit_mv)
    val tile = Modifier.weight(1f)
    GrFigure(stringResource(R.string.battery_window_min), "${e.minMv}", "$mv · №${e.minCellIndex1Based}", tile)
    GrFigure(stringResource(R.string.battery_window_max), "${e.maxMv}", "$mv · №${e.maxCellIndex1Based}", tile)
    GrFigure(stringResource(R.string.battery_window_median), "${e.medianMv}", mv, tile)
    GrFigure(stringResource(R.string.battery_window_spread), "${e.deltaMv}", mv, tile, LocalGr.current.verdictColor(e))
    // A sensor no frame has reported is left out of the range.
    val temps = sensors.filter { it != CellStreamProtocol.TEMP_MISSING }
    if (temps.isNotEmpty()) GrFigure(stringResource(R.string.battery_window_temps), "${temps.min()}…${temps.max()}", "°C", tile)
}

/** [PER_ROW] tiles a row; a cell no frame reported yet (0 mV) shows a dash. */
@Composable
private fun Tiles(cellsMv: List<Int>, levels: List<CellTileLevel>) =
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(TILE_GAP))) {
        cellsMv.indices.chunked(PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(px(TILE_GAP))) {
                row.forEach { Tile(it + 1, cellsMv[it], levels.getOrNull(it), Modifier.weight(1f)) }
                repeat(PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

/** A calm cell is a plain tile; only watch and critical ones take a colour. */
@Composable
private fun Tile(number: Int, mv: Int, level: CellTileLevel?, modifier: Modifier) {
    val p = LocalGr.current
    val tint = when (level) {
        CellTileLevel.WARN -> p.fuel
        CellTileLevel.CRIT -> p.heat
        else -> null
    }
    Column(modifier.grTile(tint ?: p.textSecondary, grey = tint == null).padding(vertical = px(4)), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$number", style = grStyle(CELL_NUMBER, GrType.W_CAPTION, color = p.caption))
        Text(if (mv > 0) "$mv" else "—", style = grStyle(GrType.CHIP, GrType.W_LABEL, color = tint ?: p.textPrimary))
    }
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

private fun GrPalette.verdictColor(e: PackEvaluation): Color = when (e.verdict) {
    PackVerdictKind.OK -> electric
    PackVerdictKind.WARN_SPREAD, PackVerdictKind.PERSISTENT_LAGGARD -> fuel
    PackVerdictKind.CRIT_SPREAD -> heat
    else -> textSecondary
}

/** The Leopard 5's 184 cells stand in ten rows, all on one screen. */
private const val PER_ROW = 20
private const val TILE_GAP = 8
private const val CELL_NUMBER = 19f
