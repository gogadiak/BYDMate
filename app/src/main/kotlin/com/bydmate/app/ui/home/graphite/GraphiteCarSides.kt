package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bydmate.app.R
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.litInk
import com.bydmate.app.ui.design.px

/** The readings' width beside the car, mockup px. */
internal const val SIDE_ROOM = 228

/**
 * Along each flank a scale between the wheels (owner, 2026-12-29), with no figures on it: the battery's
 * power on the left, up from its white zero what it gives, down what it gets back; the rpm on the right. Beside them the
 * readings (on the charger the time to full in the engine's place), the coolant and the drive mode.
 */
@Composable
internal fun Sides(s: GraphiteCardsState, rpm: Int) {
    val p = LocalGr.current
    val d = s.data
    val power = powerNow(d)
    val zero = power.zero
    val kw by animatedValue(power.at, "powerScale")
    val revs by animatedValue(rpmScaleFraction(rpm), "rpmScale")
    Ladder(listOf(Zone(minOf(zero, kw), maxOf(zero, kw), power.shown.color)), Modifier.at(306, 398, 24, 278), vertical = true, mark = zero.takeIf { it > 0f })
    val red = rpmScaleFraction(RED_RPM)
    Ladder(listOf(Zone(0f, minOf(revs, red), p.fuel), Zone(red, maxOf(revs, red), p.heat)), Modifier.at(970, 398, 24, 278), vertical = true)

    Reading(power.shown, Modifier.at(58, 474, SIDE_ROOM), Alignment.End)
    Reading(engineNow(s, rpm), Modifier.at(1014, 410, SIDE_ROOM))
    Reading(coolantNow(s), Modifier.at(1014, 554, SIDE_ROOM))
    val mode = d.driveMode ?: return
    Reading(Shown(stringResource(R.string.home_gr_drive), mode, "", p.modeColor(mode)), Modifier.at(34, 904, SIDE_ROOM))
}

/** A lit figure under its name. */
@Composable
private fun Reading(r: Shown, modifier: Modifier, align: Alignment.Horizontal = Alignment.Start) = Column(modifier, horizontalAlignment = align) {
    Label(r.title)
    Measure(r.text, r.unit, r.color, Modifier.padding(top = px(6)))
}

@Composable
internal fun Fan(climate: ClimateState, act: ClimateActions, modifier: Modifier) = Column(modifier) {
    Label(stringResource(R.string.home_gr_cl_fan))
    Row(Modifier.fillMaxWidth().padding(top = px(8)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        val figure = grStyle(GrType.VALUE, GrType.W_VALUE, color = LocalGr.current.textPrimary)
        GrTile(false, { act.fan(false) }, Modifier.size(px(96))) { Text("−", style = figure) }
        Text(climate.fan?.takeIf { climate.climateOn != false }?.toString() ?: "—", style = figure)
        GrTile(false, { act.fan(true) }, Modifier.size(px(96))) { Text("+", style = figure) }
    }
}

/** A key with no tile of its own, straight on the car. */
@Composable
internal fun BareKey(onClick: () -> Unit, modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.grPress(onClick = onClick), Arrangement.Center, Alignment.CenterVertically, content)

/** The ink of a [BareKey]: [accent] while [on]. */
@Composable
internal fun keyInk(on: Boolean, accent: Color): Color = if (on) litInk(accent) else LocalGr.current.textPrimary

/** A heater or the wipers' service: its pictogram over its name. */
@Composable
internal fun HeatKey(on: Boolean?, onClick: () -> Unit, icon: ClimateIcons, name: Int, modifier: Modifier) = BareKey(onClick, modifier) {
    val ink = keyInk(on == true, LocalGr.current.fuel)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ClimateIcon(icon, ink, size = 57f)
        FitText(stringResource(name), grStyle(26f, GrType.W_CHIP, color = ink, tnum = false), 26f, 20f, Modifier)
    }
}

/** The rear glass and the mirrors: the car's own sign as wide as the glass is high, no name (owner's drawing, 2026-12-29). */
@Composable
internal fun RearGlassKey(on: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val ink = keyInk(on, LocalGr.current.fuel)
    val name = stringResource(R.string.home_gr_cl_glass)
    Canvas(modifier.semantics { contentDescription = name }.grPress(onClick = onClick)) {
        val u = size.height / 100
        translate(size.width / 2, 13 * u) {
            scale(u, u, Offset.Zero) {
                val pane = { w: Float, a: Float -> drawPath(GLASS_PANE, ink.copy(alpha = a), style = Stroke(w, join = StrokeJoin.Round)) }
                if (on) halo(PANE_LINE, draw = pane) else pane(PANE_LINE, 1f)
                drawPath(GLASS_WAVES, ink, style = Stroke(4.6f))
                drawPath(GLASS_ARROWS, ink)
            }
        }
    }
}

private const val PANE_LINE = 5.3f
private val GLASS_PANE = svgPath("M-55 2.7H55Q66 2.7 62 13L49 48Q45.5 56.4 37 56.4H-37Q-45.5 56.4 -49 48L-62 13Q-66 2.7 -55 2.7Z")
private val GLASS_WAVES = listOf(-17, 0, 17).joinToString("") { "M${it - 1.5} 28C${it - 2.5} 42 ${it + 4.5} 46 ${it + 4} 57C${it + 3.6} 63 ${it + 2} 67 ${it + 0.5} 71" }.let(::svgPath)
private val GLASS_ARROWS = listOf(-17, 0, 17).joinToString("") { "M$it 19L${it + 6.3} 30H${it - 6.3}Z" }.let(::svgPath)
