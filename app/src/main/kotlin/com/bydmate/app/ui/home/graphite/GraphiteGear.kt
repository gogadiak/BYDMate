package com.bydmate.app.ui.home.graphite

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grStyle

/* ---------------------------------------------------------------- the gear letter (owner, 2026-12-01) */

/** P red, R orange, N blue, D green: the dashboard's own colours. */
internal fun GrPalette.gearColor(gear: Int?): Color = when (gear) {
    1 -> heat
    2 -> fuel
    3 -> cold
    4 -> electric
    else -> textTertiary
}

/** The drive mode's colour: electricity's for EV, else the fuel's. */
internal fun GrPalette.modeColor(mode: String): Color = if (mode == "EV") electric else fuel

/** The gear letter of [gear] (1=P, 2=R, 3=N, 4=D); null when unknown. */
internal fun gearLetter(gear: Int?): String? = when (gear) {
    1 -> "P"
    2 -> "R"
    3 -> "N"
    4 -> "D"
    else -> null
}

/** The gear letter, larger, half-way between the HEV line and the bar (owner, 2026-12-02). */
@Composable
internal fun RangeGear(gear: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val letter = gearLetter(gear) ?: return
    Text(
        letter, maxLines = 1, softWrap = false,
        style = grStyle(GrType.ACCENT, 700, color = p.gearColor(gear), tnum = false),
        modifier = modifier,
    )
}
