package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import kotlin.math.abs

/* ---------------------------------------------------------------- the engine on a half dial (owner's picture, 2026-12-30) */

/** The dial's middle in the card, mockup px; its rim, the edge of the hollow inside it, how far it stands below its middle. */
private val DIAL = Offset(240f, 262f)
private const val RIM = 186f
private const val HOLLOW = 131f
private const val FOOT = 16f

/** The scale runs from nine o'clock over the top to three. */
private const val LEFT = 180f
private const val HALF = 180f

/** The engine: its rpm on the dial and in figures, on the charger the time to full; under a line the coolant. The card is 480 × 376 mockup px. */
@Composable
internal fun EngineCard(s: GraphiteCardsState, modifier: Modifier) = Box(modifier.grCard(LocalGr.current)) {
    val p = LocalGr.current
    val rpm = rememberQuantizedRpm(s.data.engineRpm?.let { abs(it) }) ?: 0
    val engine = engineNow(s, rpm)
    val charging = s.data.chargingStatus == 2
    HalfDial(rpm, engine.color)
    CardHeader(R.drawable.gr_ic_engine, stringResource(R.string.home_gr_engine_title), Modifier.at(34, 30, 412), iconTint = p.fuel) {
        val state = if (charging) R.string.home_gr_charging_title else if (rpm > 0) R.string.home_gr_engine_running else R.string.home_gr_engine_off
        StateChip(stringResource(state), engine.color)
    }
    Box(Modifier.at(120, 164, 240, 70), Alignment.Center) {
        val figure = if (charging) "${engine.text} ${engine.unit}" else grInt(rpm, LocalGrLang.current)
        OneLine(figure, heroStyle(70f, -2f, if (rpm > 0 || charging) engine.color else Color.Transparent).copy(color = engine.color), Modifier.cssLine(70f))
    }
    Box(Modifier.at(120, 236, 240, 30), Alignment.Center) { Caption(if (charging) engine.title else "RPM", color = p.textSecondary) }
    Box(Modifier.at(34, 278, 412, 1).background(p.divider))
    Coolant(s.power.coolantC)
}

@Composable
private fun Coolant(t: Int?) {
    val p = LocalGr.current
    val warn = p.warnColor(ThermoScale.COOLANT, t)
    Row(Modifier.at(34, 290, 230, 56), Arrangement.spacedBy(px(10)), Alignment.CenterVertically) {
        GrIcon(R.drawable.gr_ic_droplet, 28f, p.electric)
        Label(stringResource(R.string.home_gr_coolant))
    }
    Row(Modifier.at(246, 285, 200, 52), Arrangement.End) {
        val figure = grStyle(48f, GrType.W_ACCENT, -1f, warn ?: p.textPrimary)
        OneLine(t?.let { grInt(it, LocalGrLang.current) } ?: "—", if (warn != null) figure.lit(warn) else figure, Modifier.cssLine(52f).alignByBaseline())
        if (t != null) Caption("°C", Modifier.padding(start = px(4)).alignByBaseline(), warn ?: p.textSecondary)
    }
    val color = warn ?: p.electric
    LevelBar(arcFraction(ThermoScale.COOLANT, t), listOf(color, color), color, Modifier.at(326, 342, 120))
}

/** The rpm on the half dial: a running engine lights the edge of its hollow and the needle in [light]. */
@Composable
private fun HalfDial(rpm: Int, light: Color) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val dial = GaugeScale(0..ENGINE_SCALE_RPM, 1_000, RED_RPM, p.fuel, p.heat) { grInt(it / 1_000, lang) }
    val at by animatedValue(dial.place(rpm), "engineDial")
    Canvas(Modifier.fillMaxSize()) { onDial { face(p, dial) } }
    if (rpm > 0) Canvas(Modifier.fillMaxSize().graphicsLayer()) {
        onDial {
            arc(HOLLOW + 12f, LEFT - 6f, HALF + 12f, Brush.radialGradient(HOLLOW / RIM to light.copy(alpha = 0.55f), 0.84f to Color.Transparent, center = Offset.Zero, radius = RIM), Stroke(24f))
            rotate(HALF * at, Offset.Zero) {
                halo(2f, 12f) { w, a -> drawPath(NEEDLE, light.copy(alpha = a), style = Stroke(w, join = StrokeJoin.Round)) }
                drawPath(NEEDLE, light)
            }
        }
    }
    dial.Labels(DIAL, 147f, grStyle(22f, GrType.W_LABEL, color = p.textSecondary), HALF, from = LEFT)
}

private val NEEDLE = svgPath("M-175 0L-129 5.5V-5.5Z")

/** [draw] round the dial's middle, a mockup px a unit. */
private fun DrawScope.onDial(draw: DrawScope.() -> Unit) = (size.width / 480f).let { u ->
    translate(DIAL.x * u, DIAL.y * u) { scale(u, u, Offset.Zero) { draw() } }
}

/** A half circle of [r] standing on its foot. */
private fun dome(r: Float) = svgPath("M-$r ${FOOT}V0A$r $r 0 0 1 $r 0V$FOOT")

private val RIM_DOME = dome(RIM)
private val HOLLOW_DOME = dome(HOLLOW)

/** What stands still: the band between the rim and the hollow, its marks, the red end. */
private fun DrawScope.face(p: GrPalette, dial: GaugeScale) {
    fun light(top: Float, foot: Float) = Brush.verticalGradient(listOf(Color.White.copy(alpha = top), Color.White.copy(alpha = foot)), -RIM, FOOT)
    drawPath(RIM_DOME, light(0.085f, 0.01f))
    drawPath(HOLLOW_DOME, p.metal(0.005f).copy(alpha = 0.45f))
    for (edge in listOf(RIM_DOME, HOLLOW_DOME)) drawPath(edge, light(0.42f, 0.05f), style = Stroke(2f))
    dial.marks(parts = 10) { at, main, c ->
        val a = LEFT + HALF * at
        val color = if (c == p.heat) c else if (main) p.textPrimary else p.textSecondary
        drawLine(color.copy(alpha = if (main) 1f else 0.55f), polar(176f, a), polar(if (main) 162f else 167f, a), if (main) 2.8f else 1.7f)
    }
    val red = dial.place(RED_RPM)
    halo(3.5f, 7f) { w, a -> arc(178f, LEFT + HALF * red, HALF * (1f - red), SolidColor(p.heat.copy(alpha = a)), Stroke(w)) }
}
