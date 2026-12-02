package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The dashboard's type scale (owner, 2026-12-02: «как в брендбуке» — every text is one of these).
 * Sizes are mockup px.
 *
 * | category   | size | weight | colour                 | for                                             |
 * |------------|------|--------|------------------------|-------------------------------------------------|
 * | HERO_XL    | 148  | 250    | textPrimary            | the total range only                             |
 * | HERO       |  96  | 250    | textPrimary            | a card's main figure                             |
 * | ACCENT     |  64  | 650    | its meaning colour     | operating values: temperatures, coolant, RPM     |
 * | VALUE      |  44  | 650    | textPrimary / meaning  | secondary figures: trip totals, km, tyres        |
 * | SMALL      |  32  | 560    | textPrimary            | forecast slots, dial centres, track, coordinates |
 * | LABEL      |  24  | 450    | textSecondary          | card and column titles, row names, words         |
 * | CAPTION    |  20  | 400    | [GrPalette.caption]    | units under values, scales, times, notes         |
 *
 * A unit beside a figure is grey: [HERO_UNIT] beside a hero, half the figure beside the others.
 */
internal object GrType {
    const val HERO_XL = 148f
    const val HERO = 96f
    const val ACCENT = 64f
    const val VALUE = 44f
    const val SMALL = 32f
    const val LABEL = 24f
    const val CAPTION = 20f

    const val HERO_UNIT = 40f

    const val W_HERO = 250
    const val W_ACCENT = 650
    const val W_VALUE = 650
    const val W_SMALL = 560
    const val W_LABEL = 450
    const val W_CAPTION = 400
}

/** The one grey of every caption: a step brighter than textTertiary, so small text never gets lost. */
internal val GrPalette.caption: Color get() = lerp(textTertiary, textSecondary, 0.45f)
