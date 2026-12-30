package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.bydmate.app.R
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.drawNativeRoundRect
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.light
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import kotlin.math.min
import kotlin.math.roundToInt

/** Number of cells drawn in the battery. */
private const val CELLS = 5

/** How full cell [i], from the bottom, is at [percent] of charge, 0..1. */
internal fun cellFill(percent: Int?, i: Int): Float = ((percent ?: 0) * CELLS / 100f - i).coerceIn(0f, 1f)

/** The battery's five cells in [box], [gap] between them, filled from the bottom as far as it is charged ([percent]); [lit] their colour. */
internal fun DrawScope.chargeCells(percent: Int?, box: Rect, gap: Float, lit: Brush, off: Color) {
    val h = (box.height - (CELLS - 1) * gap) / CELLS
    val r = CornerRadius(h * 0.3f)
    for (i in 0 until CELLS) {
        val at = Offset(box.left, box.bottom - (i + 1) * h - i * gap)
        drawRoundRect(off, at, Size(box.width, h), r)
        val part = cellFill(percent, i)
        if (part > 0f) drawRoundRect(lit, at, Size(box.width * part, h), r)
    }
}

/** The cells' light: from the colour of the battery's temperature to green, to orange when it is hot. */
internal fun GrPalette.packColors(t: Int?): List<Color> {
    val warn = warnColor(ThermoScale.BATTERY, t)
    return listOf(warn ?: electric, if (warn != null && (t ?: 0) > 0) fuel else electric)
}

/**
 * The battery drawn as a pack of glass (owner's picture, 2026-12-30): its cells are the charge, its light and the figure on
 * them the temperature; under it the coldest … hottest cell and the place on the thermometer. The pack grows with the card.
 */
@Composable
internal fun BatteryColumn(data: HomeData, inner: Float, cols: TempsColumns, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = data.batteryTemp
    val colors = p.packColors(t)
    // Under the pack 38 px of the cells' span, 14 of the scale and 26 of its name.
    val bh = (inner - TEMPS_TITLE_ROW - 5 - 38 - 14 - 26).coerceIn(130f, 240f)
    val bw = (bh * 0.62f).roundToInt().toFloat()
    val cap = (bh * 0.075f).roundToInt().toFloat()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.height(px(TEMPS_TITLE_ROW)), Arrangement.spacedBy(px(8)), Alignment.CenterVertically) {
            if (cols == TempsColumns.WIDE) GrIcon(R.drawable.gr_ic_battery, 28f, p.textSecondary)
            FitText(stringResource(R.string.home_gr_battery), grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
        }
        Box(Modifier.padding(top = px(5)).size(px(bw), px(bh)).pack(p, colors, data.socPercent, bw, cap), contentAlignment = Alignment.Center) {
            val fsz = min(72f, bw * 0.55f).roundToInt().toFloat()
            Box(Modifier.fillMaxWidth().padding(start = px(8), top = px(cap), end = px(8)), contentAlignment = Alignment.Center) {
                FitText(
                    degreeText(t, lang, p.textPrimary, p.textPrimary, 0.5f),
                    grStyle(fsz, GrType.W_ACCENT, -1f, p.textPrimary).copy(
                        lineHeight = fs(fsz + 4), shadow = Shadow(p.cardBottom, Offset.Zero, with(LocalDensity.current) { px(14).toPx() }),
                    ),
                    fsz, 20f, Modifier.cssLine(fsz + 4),
                    lineBox = true,
                )
            }
        }
        val min = data.batteryTempMin
        val max = data.batteryTempMax
        FitText(
            if (min != null && max != null) "${grInt(min, lang)}…${grInt(max, lang)}${cols.unit}" else "—",
            grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 20f, Modifier.cssLine(38f), lineBox = true,
        )
        val scale = remember(p) { ThermoScale.BATTERY.run { (coldEnd..hotEnd step 5).map { p.thermoColor(this, it) } } }
        LevelBar(arcFraction(ThermoScale.BATTERY, t), scale, p.thermoColor(ThermoScale.BATTERY, t), Modifier.padding(horizontal = px(5), vertical = px(3)).fillMaxWidth(), mark = true)
        FitText(stringResource(R.string.home_gr_bat_minmax_cap), grStyle(22f, GrType.W_CAPTION, color = p.caption, tnum = false), 22f, 18f, Modifier.cssLine(26f))
    }
}

/** The pack: the pole, [cap] px high, the pane and its light in the first of [colors], the cells in both. */
@Composable
private fun Modifier.pack(p: GrPalette, colors: List<Color>, percent: Int?, w: Float, cap: Float): Modifier = this then remember(p, colors, percent, w, cap) {
    Modifier.drawWithCache {
        val u = px(1).toPx()
        val tint = colors.first()
        val r = CornerRadius(w * 0.17f * u)
        val body = Rect(2 * u, cap * u, size.width - 2 * u, size.height - 2 * u)
        val glow = blurPaint(tint.copy(alpha = 0.45f), 20 * u, stroke = 5 * u)
        val shine = size.light(0f to 0.2f, 0.5f to 0.04f, 1f to 0f)
        val cells = Rect(body.left + 9 * u, body.top + 10 * u, body.right - 9 * u, body.bottom - 9 * u)
        val lit = Brush.horizontalGradient(colors, cells.left, cells.right)
        // No pill under the figure (owner, 2.0.1): a soft shade keeps it off the cells.
        val shade = blurPaint(Color.Black.copy(alpha = 0.7f), 18 * u)
        val middle = Rect(cells.left + 4 * u, body.center.y - 24 * u, cells.right - 4 * u, body.center.y + 24 * u)
        onDrawBehind {
            drawRoundRect(tint.copy(alpha = 0.45f), Offset(w * 0.34f * u, 0f), Size(w * 0.32f * u, (cap + 3) * u), CornerRadius(5 * u))
            drawNativeRoundRect(body, r.x, glow)
            drawRoundRect(tint.copy(alpha = 0.12f), body.topLeft, body.size, r)
            drawRoundRect(shine, body.topLeft, body.size, r)
            chargeCells(percent, cells, 7 * u, lit, p.track)
            drawNativeRoundRect(middle, 24 * u, shade)
            drawRoundRect(lerp(tint, Color.White, 0.25f).copy(alpha = 0.8f), body.topLeft, body.size, r, style = Stroke(2.2f * u))
        }
    }
}

/** "42°" with the degree sign [unitEm] of the figure, raised to its top and grey, or a dash. */
private fun degreeText(t: Int?, lang: GrLang, color: Color, unit: Color, unitEm: Float): AnnotatedString = buildAnnotatedString {
    if (t == null) {
        append("—")
        return@buildAnnotatedString
    }
    withStyle(SpanStyle(color = color)) { append(grInt(t, lang)) }
    withStyle(SpanStyle(color = unit, fontSize = unitEm.em, fontWeight = FontWeight(400), baselineShift = BaselineShift(0.38f))) { append("°") }
}
