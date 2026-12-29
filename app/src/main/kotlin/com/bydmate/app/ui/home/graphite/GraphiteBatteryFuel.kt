package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- «Battery & Fuel» (owner, 2026-12-09) */

/** The dial's side bounds, mockup px: it grows with the card (the left column's stretching card). */
private const val DIAL_MIN = 120f
private const val DIAL_MAX = 260f

/**
 * What the card's height spends besides the dial: title row 39 + 8, km 8 + 48, the tile's padding 2 × 12,
 * the footer's tile 12 + 64, slack 2 (owner, 2026-12-10: the halves and the footer in tiles).
 */
private const val DIAL_ROOM = 205f

/** The dial's text is drawn at full size from this side up and shrinks with a smaller dial. */
private const val DIAL_FULL = 177f

/** The tiles' padding inside, mockup px. */
private const val TILE_PAD_V = 12f
private const val TILE_PAD_H = 16f

/** The «%» beside a percentage, as a share of the figure's size (36 at 96). */
private const val PERCENT_SIGN_EM = 0.375f

/** cos 45°: the ring's ends sit this far below its centre, as a share of the radius. */
private const val SQRT_HALF = 0.70710677f

/**
 * «Battery & Fuel», no title: two dials side by side — the battery (kWh left; charging is the Engine card's,
 * owner, 2026-12-26) and the tank (litres) — with the km each gives under it,
 * SOH · 12 V · insulation at the bottom. The dials grow with the card (the column's stretching one).
 */
@Composable
internal fun BatteryFuelCard(data: HomeData, sohPercent: Float?, tankL: Double?, capacityKwh: Double?, v12Low: Boolean, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val w = lang.words
    val soh = sohPercent?.toDouble()
    CardBody(modifier, bottom = 24) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val inner = maxHeight.value / px(1).value
            val dial = (inner - DIAL_ROOM).coerceIn(DIAL_MIN, DIAL_MAX)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(px(16))) {
                        EnergyHalf(
                            Modifier.weight(1f).fillMaxHeight(), p.electric, R.drawable.gr_ic_battery, R.drawable.gr_ic_bolt,
                            stringResource(R.string.home_gr_battery), data.socPercent, data.evRangeKm, dial,
                            mid = (kwhFromPercent(data.socPercent, capacityKwh, soh)?.let { grInt(it, lang) } ?: "—") to w.kwh,
                        )
                        EnergyHalf(
                            Modifier.weight(1f).fillMaxHeight(), p.fuel, R.drawable.gr_ic_fuel, R.drawable.gr_ic_fuel,
                            stringResource(R.string.home_gr_fuel), data.fuelPercent, data.fuelRangeKm, dial,
                            mid = (litresFromPercent(data.fuelPercent, tankL)?.let { grInt(it, lang) } ?: "—") to
                                stringResource(R.string.home_gr_litres_long),
                        )
                    }
                }
                HealthRow(data, sohPercent, v12Low, Modifier.padding(top = px(12)).fillMaxWidth().height(px(64)).grTile(p.textSecondary, grey = true))
            }
        }
    }
}

/**
 * One side in a tile of its colour (owner, 2026-12-10): its name, the dial with the percent and what is left,
 * the km under it. The dial's text shrinks with a dial under [DIAL_FULL]; what is left sits under the ring's ends.
 */
@Composable
private fun EnergyHalf(
    modifier: Modifier,
    color: Color,
    labelIcon: Int,
    centerIcon: Int,
    label: String,
    percent: Int?,
    km: Int?,
    dial: Float,
    mid: Pair<String, String>,
) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val q = min(1f, dial / DIAL_FULL)
    val sw = (dial * 0.07f).roundToInt()
    val midTop = (dial / 2 + (dial / 2 - sw / 2f - 2) * SQRT_HALF + sw / 2f - 4).roundToInt().toFloat()
    val midLine = (34f * q).roundToInt().toFloat()
    val below = max(0f, midTop + midLine - dial - 4)
    Column(
        modifier.grTile(color).padding(horizontal = px(TILE_PAD_H), vertical = px(TILE_PAD_V)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.height(px(39)), verticalAlignment = Alignment.CenterVertically) {
            GrIcon(labelIcon, 28f, color)
            Spacer(Modifier.width(px(12)))
            FitText(label, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 24f, Modifier, lineBox = true)
        }
        Box(Modifier.padding(top = px(8), bottom = px(below)).size(px(dial))) {
            EnergyDial(percent, color, dial)
            Column(
                Modifier.fillMaxSize().padding(horizontal = px(dial * 0.16f)),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                GrIcon(centerIcon, 26f * q, color)
                FitText(
                    percentText(percent, p),
                    grStyle(GrType.HERO * q, GrType.W_HERO, -3f, p.textPrimary).copy(lineHeight = fs(90f * q)), GrType.HERO * q, 48f * q,
                    Modifier.cssLine(90f * q),
                )
            }
            FitText(
                buildAnnotatedString {
                    append(mid.first + " ")
                    withStyle(SpanStyle(color = p.caption, fontSize = fs(GrType.CAPTION * q), fontWeight = FontWeight(GrType.W_CAPTION))) {
                        append(mid.second)
                    }
                },
                grStyle(GrType.SMALL * q, GrType.W_SMALL, color = p.textPrimary).copy(lineHeight = fs(midLine)), GrType.SMALL * q, 20f * q,
                Modifier.align(Alignment.TopCenter).offset(y = px(midTop)).cssLine(midLine),
            )
        }
        FitText(
            km?.let { "${grInt(it, lang)} ${lang.words.km}" } ?: "—",
            grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary).copy(lineHeight = fs(48f)), GrType.VALUE, 30f,
            Modifier.padding(top = px(8)).cssLine(48f),
        )
    }
}

/** The dial: a 270° track and its fill from the bottom left, a soft glow under the fill; stroke 7 % of the side. */
@Composable
private fun EnergyDial(percent: Int?, color: Color, side: Float) {
    val p = LocalGr.current
    val frac by animatedValue(percent?.let { (it / 100f).coerceIn(0f, 1f) }, "energyDial")
    Box(
        Modifier.size(px(side)).drawWithCache {
            val sw = (side * 0.07f).roundToInt() * px(1).toPx()
            val r = size.width / 2 - sw / 2 - 2 * px(1).toPx()
            val c = Offset(size.width / 2, size.height / 2)
            val tl = Offset(c.x - r, c.y - r)
            val arc = Size(2 * r, 2 * r)
            val stroke = Stroke(sw, cap = StrokeCap.Round)
            val glow = blurPaint(color.copy(alpha = 0.33f), 8f * px(1).toPx()).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = sw
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            val oval = android.graphics.RectF(tl.x, tl.y, tl.x + 2 * r, tl.y + 2 * r)
            onDrawBehind {
                drawArc(p.track, 135f, 270f, false, tl, arc, style = stroke)
                val f = frac
                if (f > 0f) {
                    drawIntoCanvas { it.nativeCanvas.drawArc(oval, 135f, 270f * f, false, glow) }
                    drawArc(color, 135f, 270f * f, false, tl, arc, style = stroke)
                }
            }
        },
    )
}

/** «57%» with the sign smaller and grey, or a dash. */
internal fun percentText(percent: Int?, p: GrPalette): AnnotatedString = buildAnnotatedString {
    append(percent?.toString() ?: "—")
    if (percent != null) {
        withStyle(SpanStyle(fontSize = PERCENT_SIGN_EM.em, color = p.textSecondary, fontWeight = FontWeight(300), letterSpacing = 0.em)) {
            append("%")
        }
    }
}

/** SOH, 12 V and insulation as name, value and colour; what the car does not report is left out. The 12 V turns red while [v12Low]. */
@Composable
internal fun healthCells(data: HomeData, sohPercent: Float?, v12Low: Boolean): List<Triple<String, String, Color>> {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    return buildList {
        sohPercent?.takeIf { it.isFinite() }?.let { add(Triple("SOH", sohText(it), p.textPrimary)) }
        data.voltage12v?.takeIf { it.isFinite() }?.let {
            add(Triple(stringResource(R.string.home_gr_footer_12v), voltageText(it, lang), if (v12Low) p.heat else p.textPrimary))
        }
        data.insulationKohm?.let { add(Triple(stringResource(R.string.home_gr_footer_insulation), insulationText(it, lang), p.textPrimary)) }
    }
}

/** The icon of a figure of [healthCells] or [odometers], by its name. */
@Composable
internal fun factIcon(name: String): Int = when (name) {
    "SOH" -> R.drawable.gr_ic_heart
    stringResource(R.string.home_gr_footer_12v) -> R.drawable.gr_ic_battery
    stringResource(R.string.home_gr_odo_label) -> R.drawable.gr_ic_road
    stringResource(R.string.home_gr_ev_label) -> R.drawable.gr_ic_bolt
    stringResource(R.string.home_gr_hev_label) -> R.drawable.gr_ic_engine
    else -> R.drawable.gr_ic_shield
}

/**
 * SOH · 12 V · insulation in the grey tile (owner, 2026-12-10): names grey, values white, centred 40 apart.
 */
@Composable
private fun HealthRow(data: HomeData, sohPercent: Float?, v12Low: Boolean, modifier: Modifier) {
    val p = LocalGr.current
    val cells = healthCells(data, sohPercent, v12Low)
    if (cells.isEmpty()) return
    val text = buildAnnotatedString {
        cells.forEachIndexed { i, (name, value, color) ->
            if (i > 0) withStyle(SpanStyle(letterSpacing = fs(HEALTH_GAP - SPACE_W))) { append(" ") }
            append("$name ")
            withStyle(SpanStyle(color = color, fontWeight = FontWeight(GrType.W_SMALL))) { append(value) }
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        FitText(text, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 24f, Modifier, lineBox = true)
    }
}

/** Between two health cells, mockup px; a space at 32 px is about [SPACE_W] wide, its tracking makes up the rest. */
private const val HEALTH_GAP = 40f
private const val SPACE_W = 14f // measured on the CI screenshots against the mockup (2.0.0): gap 46 px as there
