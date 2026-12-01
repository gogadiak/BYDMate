package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color

/* ---------------------------------------------------------------- the gear letter (owner, 2026-12-01) */

/** P red, R orange, N blue, D green: the dashboard's own colours. */
internal fun GrPalette.gearColor(gear: Int?): Color = when (gear) {
    1 -> heat
    2 -> fuel
    3 -> cold
    4 -> electric
    else -> textTertiary
}

/** The gear letter of [gear] (1=P, 2=R, 3=N, 4=D); null when unknown. */
internal fun gearLetter(gear: Int?): String? = when (gear) {
    1 -> "P"
    2 -> "R"
    3 -> "N"
    4 -> "D"
    else -> null
}
