package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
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
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGlow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Number of cells drawn in the battery. */
private const val BATTERY_CELLS = 5

/**
 * The battery drawn as a pack: a cap, a rounded body and five cells lit from the bottom as far as
 * the temperature goes on its thermometer, the value on a dark pill in the middle; the coldest …
 * hottest cell under it. The pack grows with the card.
 */
@Composable
internal fun BatteryColumn(data: HomeData, inner: Float, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = data.batteryTemp
    val warn = p.warnColor(ThermoScale.BATTERY, t)
    val color = warn ?: p.textSecondary
    val frac = arcFraction(ThermoScale.BATTERY, t)
    val bright = LocalGlow.current != null && warn != null
    val lit = frac?.let { (it * BATTERY_CELLS).roundToInt().coerceIn(1, BATTERY_CELLS) } ?: 0
    val bh = (inner - TEMPS_TITLE_ROW - 10 - 39 - 29 - 10).coerceIn(130f, 240f)
    val bw = (bh * 0.62f).roundToInt().toFloat()
    val cap = (bh * 0.075f).roundToInt().toFloat()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(px(TEMPS_TITLE_ROW)), contentAlignment = Alignment.Center) {
            FitText(stringResource(R.string.home_gr_battery), grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
        }
        Box(
            Modifier.padding(top = px(10)).size(px(bw), px(bh)).drawWithCache {
                val u = px(1).toPx()
                val glow = blurPaint(color.copy(alpha = if (bright) 0.4f else 0.25f), 16f * u)
                // The body as the tiles: the reading's colour at 6 % with a 1.5 px rim at 30 % (owner, 2.0.1).
                val edge = color.copy(alpha = if (bright) 0.7f else 0.30f)
                val capFill = color.copy(alpha = 0.30f)
                val top = cap + 6
                val inH = bh - top - 14
                val g = 6f
                val ch = (inH - (BATTERY_CELLS - 1) * g) / BATTERY_CELLS
                val cellR = min(6f, ch / 3) * u
                onDrawBehind {
                    if (warn != null) drawIntoCanvas {
                        it.nativeCanvas.drawRoundRect(2 * u, cap * u, size.width - 2 * u, size.height - 2 * u, bw * 0.18f * u, bw * 0.18f * u, glow)
                    }
                    drawRoundRect(capFill, Offset(bw * 0.32f * u, u), Size(bw * 0.36f * u, (cap + 2) * u), CornerRadius(4 * u))
                    val body = Offset(2.75f * u, (cap + 0.75f) * u)
                    val bodySize = Size((bw - 5.5f) * u, (bh - cap - 3.5f) * u)
                    drawRoundRect(color.copy(alpha = 0.06f), body, bodySize, CornerRadius(bw * 0.18f * u))
                    drawRoundRect(edge, body, bodySize, CornerRadius(bw * 0.18f * u), style = Stroke(1.5f * u))
                    for (i in 0 until BATTERY_CELLS) {
                        val on = i >= BATTERY_CELLS - lit
                        val y = (top + 8 + i * (ch + g)) * u
                        val box = Size((bw - 24) * u, (ch - 2) * u)
                        val fill = if (!on) p.track else if (bright) color else color.copy(alpha = 0.22f + i * 0.12f)
                        drawRoundRect(fill, Offset(12 * u, y), box, CornerRadius(cellR))
                        drawRoundRect(
                            if (on) color.copy(alpha = 0.7f) else p.textSecondary.copy(alpha = 0.18f), Offset(12 * u, y), box,
                            CornerRadius(cellR), style = Stroke(1.2f * u),
                        )
                    }
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            val fsz = min(72f, bw * 0.55f).roundToInt().toFloat()
            Box(Modifier.fillMaxWidth().padding(start = px(8), top = px(cap), end = px(8)), contentAlignment = Alignment.Center) {
                FitText(
                    degreeText(t, lang, p.textPrimary, p.textSecondary, 0.5f),
                    // No pill under the figure (owner, 2.0.1): a soft shadow in the card's colour keeps it off the cells.
                    grStyle(fsz, GrType.W_ACCENT, -1f, p.textPrimary).copy(
                        lineHeight = fs(fsz + 4), shadow = Shadow(p.cardBottom, Offset.Zero, with(LocalDensity.current) { px(10).toPx() }),
                    ),
                    fsz, 20f, Modifier.cssLine(fsz + 4),
                    lineBox = true,
                )
            }
        }
        val min = data.batteryTempMin
        val max = data.batteryTempMax
        FitText(
            if (min != null && max != null) "${grInt(min, lang)}…${grDeg(max, lang)}" else "—",
            grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 20f, Modifier.padding(top = px(10)), lineBox = true,
        )
        FitText(stringResource(R.string.home_gr_bat_minmax_cap), grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.CAPTION, 18f, Modifier)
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
