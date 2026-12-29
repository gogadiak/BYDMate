package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import kotlin.math.abs

/* ---------------------------------------------------------------- the LEO dashboard (owner's pictures, 2026-12-29) */

private const val GAP = 20f

/** The car's card, mockup px; the cards' row takes the rest. */
private const val LEO_W = 2496f
private const val LEO_H = 716f
private const val CARDS_H = 340f
private const val TRIP_W = 480f
private const val TACHO_W = 560f

/** The LEO layout: the car with a plate to each of its parts, then Trip, the tachometer with the power, Climate and Media. */
@Composable
internal fun LeoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        val p = LocalGr.current
        Box(Modifier.fillMaxWidth().weight(1f).grCard(p, photo = true).background(p.bg)) {
            FitScene(LEO_W, LEO_H, Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalGr provides rememberPhotoPalette()) {
                    CarWithPlates(s)
                    CarFigures(s)
                }
                RangeAndGear(s.data)
            }
        }
        Row(Modifier.fillMaxWidth().height(px(CARDS_H)), Arrangement.spacedBy(px(GAP))) {
            // A running route takes the trip's and the tachometer's place.
            if (s.guidance.active && GraphiteLookState.galleryMap) {
                NavCard(s.guidance, Modifier.width(px(TRIP_W + GAP + TACHO_W)).fillMaxHeight(), title = false)
            } else {
                TripShortCard(s, Modifier.width(px(TRIP_W)).fillMaxHeight())
                TachometerCard(s, Modifier.width(px(TACHO_W)).fillMaxHeight())
            }
            ClimateRows(Modifier.weight(1f).fillMaxHeight())
            MediaShortCard(music, controls, Modifier.width(px(440)).fillMaxHeight())
        }
    }

@Composable
private fun RangeAndGear(d: HomeData) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title), Modifier.at(44, 30, 480))
    Column(Modifier.at(40, 82, 500)) {
        OneLine(d.totalRangeKm?.takeIf { it > 0 }?.let { grInt(it, lang) } ?: "—", heroStyle(186f, -7f, p.textSecondary), Modifier.cssLine(170f))
        OneLine(lang.words.km, grStyle(GrType.HERO_UNIT, GrType.W_CAPTION, color = p.textSecondary, tnum = false), Modifier.padding(start = px(6), top = px(4)))
    }
    GearBadge(d.gear, 104, Modifier.offset(px(44), px(478)))
    d.driveMode?.let {
        val color = p.modeColor(it)
        OneLine(it, grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, color, tnum = false).lit(color), Modifier.offset(px(44), px(600)))
    }
}

/** The car's figures one under another at the right edge. */
@Composable
private fun CarFigures(s: GraphiteCardsState) {
    val p = LocalGr.current
    val km = LocalGrLang.current.words.km
    val rows = buildList {
        add(Fact(R.drawable.gr_ic_bolt, p.electric, stringResource(R.string.home_gr_range_ev), s.battery().km ?: "—"))
        s.tank()?.let { add(Fact(it.icon, it.color, stringResource(R.string.home_gr_range_fuel), it.km ?: "—")) }
        healthCells(s.data, s.soh, s.v12Low).forEach { (name, value, color) -> add(Fact(factIcon(name), p.textSecondary, name, value, color)) }
        odometers(s.data).firstOrNull()?.let { (name, value) -> add(Fact(factIcon(name), p.textSecondary, name, "$value $km")) }
    }
    Column(Modifier.at(2186, 24, 286, 668).glass(radius = 28f).padding(horizontal = px(24), vertical = px(4))) {
        rows.forEachIndexed { i, r ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(px(1)).background(p.divider))
            Column(Modifier.fillMaxWidth().weight(1f), Arrangement.Center, Alignment.End) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    GrIcon(r.icon, 30f, r.tint)
                    Caption(r.name, color = p.textSecondary)
                }
                FitText(r.value, grStyle(40f, GrType.W_VALUE, color = r.color ?: p.textPrimary), 40f, 26f, Modifier)
            }
        }
    }
}

private class Fact(val icon: Int, val tint: Color, val name: String, val value: String, val color: Color? = null)

/** The dial with its needle, beside it the rpm in large figures over the battery's power on a scale with its zero marked. */
@Composable
private fun TachometerCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier, bottom = 14) {
    val p = LocalGr.current
    val rpm = rememberQuantizedRpm(s.data.engineRpm?.let { abs(it) }) ?: 0
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_tachometer), iconTint = p.fuel)
    Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(4)), Arrangement.SpaceBetween) {
        Tachometer(rpm)
        Column(Modifier.width(px(218)).offset(y = px(-4)), Arrangement.spacedBy(px(12))) {
            // Beside the running engine's rpm its unit; else what the figure is: «Off» of the engine, «8 min» to a full battery.
            val engine = engineNow(s, rpm)
            Column {
                val figure = if (rpm > 0) engine.text else "${engine.text} ${engine.unit}".trim()
                FitText(figure, grStyle(86f, GrType.W_ACCENT, -3f, engine.color).lit(engine.color), 86f, 40f, Modifier.cssLine(92f))
                OneLine(if (rpm > 0) engine.unit else engine.title, grStyle(GrType.TILE, GrType.W_LABEL, color = p.textSecondary, tnum = false))
            }
            Box(Modifier.fillMaxWidth().height(px(1)).background(p.divider))
            PowerLine(powerNow(s.data))
        }
    }
}

@Composable
private fun PowerLine(power: PowerNow) = Column {
    val p = LocalGr.current
    val r = power.shown
    val at by animatedValue(power.at, "leoPower")
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        FitText(r.title, grStyle(GrType.TILE, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.TILE, 20f, Modifier.weight(1f, fill = false).alignByBaseline())
        Measure(r.text, r.unit, r.color, Modifier.padding(start = px(10)).alignByBaseline(), size = if (r.text.length < 4) 40f else 32f)
    }
    Canvas(Modifier.padding(top = px(8)).fillMaxWidth().height(px(16))) {
        val u = size.height / 16
        fun bar(from: Float, to: Float, color: Color, h: Float) =
            drawRoundRect(color, Offset(from * size.width, (16 - h) / 2 * u), Size((to - from) * size.width, h * u), CornerRadius(h / 2 * u))
        bar(0f, 1f, p.track, 10f)
        val from = minOf(power.zero, at)
        val to = maxOf(power.zero, at)
        if (from < to) halo(10f, 14f) { w, a -> bar(from, to, r.color.copy(alpha = a), w) }
        if (power.zero > 0f) drawRect(p.textPrimary.copy(alpha = 0.7f), Offset(power.zero * size.width - 1.5f * u, -2 * u), Size(3 * u, 20 * u))
        drawCircle(lerp(r.color, Color.White, 0.5f), 8 * u, Offset((at * size.width).coerceIn(8 * u, size.width - 8 * u), 8 * u))
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { for (v in listOf(power.span.first, power.span.last)) Caption(grInt(v, LocalGrLang.current)) }
}

/** The dial's side and its scale. */
private const val TACHO = 252f

@Composable
private fun Tachometer(rpm: Int) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val dial = GaugeScale(0..ENGINE_SCALE_RPM, 1_000, RED_RPM, p.fuel, p.heat) { grInt(it / 1_000, lang) }
    val at by animatedValue(dial.place(rpm), "tachometer")
    Box(Modifier.size(px(TACHO))) {
        Canvas(Modifier.fillMaxSize()) { centred(TACHO) { tachometer(p, dial, rpm > 0) } }
        if (rpm > 0) Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            centred(TACHO) {
                for (z in dial.parts(0f, at)) halo(6f, 14f) { w, a -> along(z, 118f, SolidColor(z.color.copy(alpha = a)), w) }
                val tip = polar(104f, FROM + SWEEP * at)
                val c = dial.color(rpm)
                halo(7f, 14f) { w, a -> drawLine(c.copy(alpha = a), tip * -0.23f, tip, w, StrokeCap.Round) }
                drawCircle(p.metal(0.05f), 9f, Offset.Zero)
                drawCircle(p.textPrimary, 9f, Offset.Zero, style = Stroke(3f))
            }
        }
        dial.Labels(Offset(TACHO / 2, TACHO / 2), 82f, grStyle(26f, GrType.W_LABEL, color = if (rpm > 0) p.textPrimary else p.textSecondary))
        Caption("×1000", Modifier.align(Alignment.BottomCenter).padding(bottom = px(46)), p.textSecondary)
    }
}

/** What stands still on the dial. */
private fun DrawScope.tachometer(p: GrPalette, dial: GaugeScale, on: Boolean) {
    val o = Offset.Zero
    drawCircle(Brush.radialGradient(listOf(p.metal(0.1f), p.metal(0.005f)), o, 121f), 121f, o)
    drawCircle(Brush.verticalGradient(listOf(p.metal(0.42f), p.metal(0.13f)), startY = -121f, endY = 121f), 121f, o, style = Stroke(6f))
    val dim = if (on) 1f else 0.5f
    along(dial.parts(0f, 1f).last(), 111f, SolidColor(p.heat.copy(alpha = dim)), 9f)
    dial.marks { at, main, c ->
        val a = FROM + SWEEP * at
        val color = if (c == p.heat) c else p.textPrimary
        drawLine(color.copy(alpha = dim * if (main) 1f else 0.5f), polar(115f, a), polar(if (main) 99f else 107f, a), if (main) 3.5f else 1.8f)
    }
    if (!on) drawCircle(p.textSecondary, 9f, o, style = Stroke(3f))
}
