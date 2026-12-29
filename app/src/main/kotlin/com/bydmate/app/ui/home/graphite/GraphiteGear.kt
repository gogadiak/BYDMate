package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.glowTile
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px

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

/** The gear in a lit tile, [side] mockup px. */
@Composable
internal fun GearBadge(gear: Int?, side: Int, modifier: Modifier = Modifier) {
    val color = LocalGr.current.gearColor(gear)
    Badge(gearLetter(gear) ?: return, color, side * 0.66f, modifier.size(px(side)).glowTile(color))
}

/** The drive mode in a lit tile beside the gear's. */
@Composable
internal fun ModeBadge(mode: String?, modifier: Modifier = Modifier) {
    val color = LocalGr.current.modeColor(mode ?: return)
    Badge(mode, color, 38f, modifier.size(px(122), px(64)).glowTile(color, 18f))
}

@Composable
private fun Badge(text: String, color: Color, size: Float, modifier: Modifier) =
    Box(modifier, Alignment.Center) { OneLine(text, grStyle(size, 700, color = color, tnum = false).lit(color)) }
