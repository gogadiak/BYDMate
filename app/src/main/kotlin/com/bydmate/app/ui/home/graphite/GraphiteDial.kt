package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import kotlin.math.abs
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- the instrument of the Arc dashboard (owner's picture, 2026-12-29) */

/** The instrument's box and its centre, mockup px. */
private const val DIAL_W = 1120f
private const val DIAL_H = 800f
private const val CX = 560f
private const val CY = 471f

/** Each half rises from the bottom, the left one drawn, the right one its mirror: how far round the scale goes and how far the source's dots. */
private const val SCALE = 79f
private const val SOURCE = 115f
private const val SOURCE_DOTS = 60

/** The dots' two rows; the band of the scale and the bright line at its inner edge; the line of the zones inside it, which closes over the top. */
private const val DOTS_R = 422f
private const val BAND_R = 368f
private const val BAND_W = 68f
private const val EDGE_R = 334f
private const val ZONE_R = 317f

/** Battery and fuel as rows of dots, the power and the engine's rpm inside them, round the range; the car on its wire ground under them. */
@Composable
internal fun Dial(s: GraphiteCardsState, modifier: Modifier) = FitScene(DIAL_W, DIAL_H, modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val rpm = rememberQuantizedRpm(s.data.engineRpm?.let { abs(it) }) ?: 0
    val power = powerNow(s.data)
    Image(painterResource(R.drawable.gr_arc), null, Modifier.at(0, 450, 1120, 370))
    val kw = GaugeScale(power.span, if (power.span == CHARGE_KW) 25 else 50, 0, p.cold, p.electric) { grInt(it, lang) }
    val revs = GaugeScale(0..ENGINE_SCALE_RPM, 1_000, RED_RPM, p.fuel, p.heat) { "${it / 1_000}" }
    Half(kw, power.kw, s.battery(), left = true)
    Half(revs, rpm.takeIf { it > 0 }, s.tank(), left = false)
    Cylinders(rpm > 0, Modifier.at(451, 176, 218, 50))
    val engine = engineNow(s, rpm)
    Names(power.shown, engine)
    Readings(s, power.shown, engine)
    Source(s.battery(), left = true)
    s.tank()?.let { Source(it, left = false) }
}

/** The engine's four, each a circle that lights as it fires; a layer of their own, as they move all the time. */
@Composable
private fun Cylinders(running: Boolean, modifier: Modifier) {
    val p = LocalGr.current
    val step = rememberSteps(running)
    Canvas(modifier.graphicsLayer()) {
        val u = size.height / 50
        for (i in 0..3) cylinder(p, i, step.intValue.takeIf { running }, Offset((25 + i * 56) * u, 25 * u), 20 * u)
    }
}

/** One half: how full its [source] is on the outside, [value] on [dial] inside with its needle, null = at rest. */
@Composable
private fun Half(dial: GaugeScale, value: Int?, source: Store?, left: Boolean) {
    val p = LocalGr.current
    fun DrawScope.half(draw: DrawScope.() -> Unit) {
        val u = size.width / CX
        translate(if (left) size.width else 0f, CY * u) { scale(if (left) u else -u, u, Offset.Zero) { draw() } }
    }
    val box = Modifier.at(if (left) 0 else 560, 0, 560, 800)
    Canvas(box) {
        half {
            arc(ZONE_R, FROM + SCALE, 270f - FROM - SCALE, SolidColor(p.textPrimary.copy(alpha = 0.2f)), Stroke(5f))
            face(dial, value != null, source?.color ?: dial.low)
        }
    }
    val zero = dial.place(0)
    val at by animatedValue(dial.place(value ?: 0), "arc")
    val full by animatedValue(source?.share, "arcSource")
    Canvas(box.graphicsLayer()) {
        half {
            if (source != null) stock(full, source.color, p)
            if (value == null) return@half
            for (z in dial.parts(zero, at)) {
                along(z, BAND_R, SolidColor(z.color.copy(alpha = 0.26f)), BAND_W, SCALE)
                halo(6f) { w, a -> along(z, EDGE_R, SolidColor(lerp(z.color, Color.White, 0.2f).copy(alpha = a)), w, SCALE) }
            }
            val c = dial.color(value)
            val angle = FROM + SCALE * at
            halo(6f) { w, a -> drawLine(if (a < 1f) c.copy(alpha = a) else lerp(c, Color.White, 0.75f), polar(405f, angle), polar(307f, angle), w, StrokeCap.Round) }
        }
    }
    val figures = grStyle(GrType.CAPTION, GrType.W_VALUE, color = if (value != null) p.textPrimary else p.textSecondary)
    dial.Labels(Offset(CX, CY), 364f, figures, SCALE, mirrored = !left)
}

/** What stands still: the light of the zones, the marks, and outside them a thin line of the source's [outer] colour with a notch in its middle. */
private fun DrawScope.face(dial: GaugeScale, on: Boolean, outer: Color) {
    val dim = if (on) 1f else 0.3f
    for (z in dial.parts(0f, 1f)) {
        fun shade(a: Float) = z.color.copy(alpha = a * dim)
        along(z, BAND_R, Brush.radialGradient(0.83f to shade(0.34f), 0.93f to shade(0.1f), 1f to shade(0.3f), center = Offset.Zero, radius = BAND_R + BAND_W / 2), BAND_W, SCALE)
        along(z, EDGE_R, SolidColor(shade(0.45f)), 3f, SCALE)
        along(z, ZONE_R, SolidColor(z.color.copy(alpha = maxOf(dim, 0.5f) * if (z.to - z.from < 0.5f) 0.9f else 0.3f)), 5f, SCALE)
    }
    dial.marks { at, main, c ->
        val a = FROM + SCALE * at
        drawLine(c.copy(alpha = maxOf(dim, 0.45f) * if (main) 1f else 0.6f), polar(401f, a), polar(if (main) 391f else 395f, a), if (main) 4f else 2f)
    }
    val line = Brush.verticalGradient(0f to outer.copy(alpha = 0f), 0.5f to outer.copy(alpha = 0.8f), 1f to outer.copy(alpha = 0f), startY = -241f, endY = 169f)
    arc(457f, 158f, 52f, line, Stroke(4f))
    drawPath(NOTCH, outer.copy(alpha = 0.8f))
}

private val NOTCH = svgPath("M-457 -46L-444 -38L-457 -30Z")

/** How [full] the source is: two rows of dots, or a solid band with bar scales. */
private fun DrawScope.stock(full: Float, color: Color, p: GrPalette) {
    val track = p.textPrimary.copy(alpha = 0.13f)
    // The dots themselves are drawn below: their light only.
    if (full > 0f) halo(24f) { w, a -> if (a < 1f || !p.dotMeters) arc(DOTS_R, FROM, SOURCE * full, SolidColor(color.copy(alpha = if (a < 1f) a * 0.6f else 1f)), Stroke(w)) }
    if (!p.dotMeters) {
        arc(DOTS_R, FROM + SOURCE * full, SOURCE * (1f - full), SolidColor(track), Stroke(24f))
        return
    }
    val on = (full * SOURCE_DOTS).roundToInt()
    for (i in 0 until SOURCE_DOTS) rotate(FROM + SOURCE * i / (SOURCE_DOTS - 1), Offset.Zero) {
        for (r in listOf(412f, 433f)) drawRoundRect(if (i < on) color else track, Offset(r - 4.5f, -4.5f), Size(9f, 9f), CornerRadius(2.5f))
    }
}

/** What the halves show, beside them, and in what units. */
@Composable
private fun Names(power: Shown, engine: Shown) {
    val p = LocalGr.current
    val style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.electric, tnum = false)
    Box(Modifier.at(0, 136, 222), Alignment.TopEnd) { OneLine(power.title, style.lit(p.electric)) }
    OneLine(engine.title, style.copy(color = engine.color).lit(engine.color), Modifier.at(898, 136, 220))
    Box(Modifier.at(0, 416, 88), Alignment.TopEnd) { Caption(power.unit, color = p.textSecondary) }
    Caption("×1000", Modifier.at(1032, 416, 90), p.textSecondary)
}

/** Inside the halves: the range, under it the power, the gear and the engine. */
@Composable
private fun Readings(s: GraphiteCardsState, power: Shown, engine: Shown) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Column(Modifier.at(280, 232, 560), horizontalAlignment = Alignment.CenterHorizontally) {
        Label(stringResource(R.string.home_gr_range_title))
        val total = s.data.totalRangeKm?.takeIf { it > 0 }?.let { grInt(it, lang) } ?: "—"
        OneLine(total, heroStyle(206f, -7f, p.textSecondary).polished(p), Modifier.padding(top = px(8)).cssLine(186f))
        OneLine(lang.words.km, grStyle(GrType.HERO_UNIT, GrType.W_CAPTION, color = p.textSecondary, tnum = false), Modifier.cssLine(44f))
    }
    Box(Modifier.at(200, 527, 296, 72), Alignment.CenterEnd) { Measure(power.text, power.unit, power.color, size = 56f) }
    GearBadge(s.data.gear, 78, Modifier.offset(px(521), px(524)))
    Box(Modifier.at(624, 527, 296, 72), Alignment.CenterStart) { Measure(engine.text, engine.unit, engine.color, size = 56f) }
}

/** The battery at the left foot, the fuel at the right: the percent on the outer side, the km beside it, what is left under them. */
@Composable
private fun Source(source: Store, left: Boolean) = Column(Modifier.at(if (left) 20 else 640, 656, 460), horizontalAlignment = if (left) Alignment.Start else Alignment.End) {
    val p = LocalGr.current
    GrIcon(source.icon, 40f, source.color)
    Row(horizontalArrangement = Arrangement.spacedBy(px(14))) {
        val parts = listOf<@Composable (Modifier) -> Unit>(
            { Measure(source.text, "", source.color, it, size = 72f) },
            { m -> source.km?.let { OneLine(it, grStyle(34f, GrType.W_VALUE, color = p.textPrimary), m) } },
        )
        for (part in if (left) parts else parts.asReversed()) part(Modifier.alignByBaseline())
    }
    Caption(listOfNotNull(source.name, source.left).joinToString(" · "), Modifier.padding(top = px(6)), p.textSecondary)
}
