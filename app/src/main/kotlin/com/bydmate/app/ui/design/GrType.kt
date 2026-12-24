package com.bydmate.app.ui.design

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
 * | SMALL      |  32  | 560    | textPrimary            | dial centres, track, coordinates                 |
 * | LABEL      |  32  | 500    | textSecondary          | card titles, tabs, row and column names (2.0.0)  |
 * | TILE       |  28  | 500 / 450 | textPrimary       | the words on tiles, the running text of windows  |
 * | CHIP       |  24  | 450    | textSecondary          | top bar, period toggle, small words beside data  |
 * | CAPTION    |  24  | 400    | [GrPalette.caption]    | units under values, scales, times, notes         |
 * | NOTE       |  22  | 400    | [GrPalette.caption]    | the second line on a tile                        |
 *
 * BYD Friend 2.0.0 (owner, 2026-12-09): the names (Battery, Front, Motors, card titles) went up to the
 * size of the odometer digits, a little lighter; the grey captions to 24.
 *
 * A unit beside a figure is grey: [HERO_UNIT] beside a hero, half the figure beside the others.
 */
internal object GrType {
    const val HERO_XL = 148f
    const val HERO = 96f
    const val ACCENT = 64f
    const val VALUE = 44f
    const val SMALL = 32f
    const val LABEL = 32f
    const val TILE = 28f
    const val CHIP = 24f
    const val CAPTION = 24f
    const val NOTE = 22f

    const val HERO_UNIT = 40f

    const val W_HERO = 250
    const val W_ACCENT = 650
    const val W_VALUE = 650
    const val W_SMALL = 560
    const val W_LABEL = 500
    const val W_CHIP = 450
    const val W_CAPTION = 400
}

/** The one grey of every caption, axis and tab not chosen: 4.5:1 on the cards of every scheme (SchemeContrastTest), so it reads in the sun. */
internal val GrPalette.caption: Color get() = lerp(textTertiary, textSecondary, 0.7f)
