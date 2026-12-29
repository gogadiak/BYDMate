package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import kotlin.math.abs
import kotlin.math.roundToInt

/** The scene's own box, mockup px; a lower card shows it smaller. */
internal const val SCENE_W = 1300f
private const val SCENE_H = 1076f

/** [content] laid out in a [w] × [h] box, shown smaller where the room is lower. */
@Composable
internal fun FitScene(w: Float, h: Float, modifier: Modifier, content: @Composable () -> Unit) = BoxWithConstraints(modifier, Alignment.Center) {
    Box(Modifier.requiredSize(px(w), px(h)).scale(minOf(1f, maxHeight / px(h)))) { content() }
}

/** Place and size in the scene, mockup px. */
internal fun Modifier.at(x: Int, y: Int, w: Int, h: Int) = offset(px(x), px(y)).size(px(w), px(h))
internal fun Modifier.at(x: Int, y: Int, w: Int) = offset(px(x), px(y)).width(px(w))

/** The scheme over a picture: its greys go one step up. */
@Composable
internal fun rememberPhotoPalette(): GrPalette = LocalGr.current.let { p ->
    remember(p) { p.copy(textSecondary = lerp(p.textSecondary, p.textPrimary, 0.55f), textTertiary = p.textSecondary, track = p.textPrimary.copy(alpha = 0.2f)) }
}

/**
 * The car from above on the card's own background: temperatures, seats and heaters stand where they are in the car, tyres
 * by their wheels, what the drive does at the sides. While the engine runs its cover is lit.
 */
@Composable
internal fun CarScene(s: GraphiteCardsState, modifier: Modifier) =
    FitScene(SCENE_W, SCENE_H, modifier.grCard(LocalGr.current)) { Scene(s) }

@Composable
private fun Scene(s: GraphiteCardsState) {
    val d = s.data
    val (climate, act) = rememberClimate()
    val rpm = rememberQuantizedRpm(d.engineRpm?.let { abs(it) }) ?: 0
    val low = lowTyres(d.tyreKpa)
    CarFromAbove(low, heat = climate.rearGlass == true, Modifier.at(322, 40, CAR_PHOTO_W, CAR_PHOTO_H))
    Engine(rpm > 0)
    if (s.carName.isNotBlank()) CardHeader(R.drawable.gr_ic_car, s.carName.trim(), Modifier.at(34, 30, 1232), iconTint = GrTint.CABIN)
    CompositionLocalProvider(LocalGr provides rememberPhotoPalette()) { OnTheCar(s, climate, act) }
    for (i in 0..3) Tyre(d, i, low[i])
    Sides(s, rpm)
    Fan(climate, act, Modifier.at(1038, 890, SIDE_ROOM))
}

/**
 * What stands on the body itself, straight on the picture and within its lines, where the owner put it (2026-12-29): the
 * front motor and inverter in the bonnet's rear corners, wheel and wipers in the windscreen, the battery in the hatch, the
 * seats beside it on the roof, the rear motor and inverter behind them, the rear glass at the tail.
 */
@Composable
private fun OnTheCar(s: GraphiteCardsState, climate: ClimateState, act: ClimateActions) {
    val t = s.power.temps
    val motor = stringResource(R.string.home_gr_motor)
    val inverter = stringResource(R.string.home_gr_inverter)
    Part(motor, ThermoScale.MOTOR, t?.motorFront, Modifier.at(400, 223, 154, 100))
    Part(inverter, ThermoScale.INVERTER, t?.inverterFront, Modifier.at(746, 223, 154, 100))
    Part(motor, ThermoScale.MOTOR, t?.motorRear, Modifier.at(486, 790, 136, 100))
    Part(inverter, ThermoScale.INVERTER, t?.inverterRear, Modifier.at(678, 790, 136, 100))
    Part(stringResource(R.string.home_gr_battery), ThermoScale.BATTERY, s.data.batteryTemp, Modifier.at(572, 528, 155, 228), cells = true)
    HeatKey(climate.wheel, act::toggleWheel, ClimateIcons.WHEEL, R.string.home_gr_cl_wheel, Modifier.at(442, 336, 182, 136))
    HeatKey(climate.wiperService, act::toggleWiper, ClimateIcons.WIPER, R.string.home_gr_cl_wipers, Modifier.at(676, 336, 182, 136))
    RearGlassKey(climate.rearGlass == true, act::toggleRearGlass, Modifier.at(477, 916, 346, 100))
    val mode = GraphiteLookState.seats
    for (i in 0..3) {
        val level = climate.seats.of(mode, i)
        BareKey({ act.cycleSeat(i) }, Modifier.at(if (i % 2 == 0) 476 else 724, if (i < 2) 534 else 654, 100, 106)) {
            SeatFace(level, i, mode, keyInk((level ?: 0) > 0, mode.accent(LocalGr.current)), size = 55f, gap = 7f, dot = 10f)
        }
    }
}

/** The temperatures on the body, mockup px: a step under the readings beside it. */
private const val ON_CAR = 54f

/** A part of the car: its name over its temperature, lit past the comfortable band; the battery with its [cells] between them. */
@Composable
private fun Part(name: String, scale: ThermoScale, t: Int?, modifier: Modifier, cells: Boolean = false) {
    val p = LocalGr.current
    val warn = p.warnColor(scale, t)
    Column(modifier, Arrangement.spacedBy(px(6), Alignment.CenterVertically), Alignment.CenterHorizontally) {
        FitText(name, grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.CAPTION, 18f, Modifier.padding(horizontal = px(8)))
        if (cells) Pack(((arcFraction(scale, t) ?: 0f) * PACK_CELLS).roundToInt(), warn ?: p.textTertiary)
        FitText(
            grDeg(t, LocalGrLang.current), grStyle(ON_CAR, GrType.W_ACCENT, -1f, warn ?: p.textPrimary).lit(warn ?: Color.Black), ON_CAR, 38f,
            Modifier.padding(horizontal = px(4)).cssLine(ON_CAR),
        )
    }
}

private const val PACK_CELLS = 5

/** The battery's cells, lit from the bottom as far as the temperature goes on its thermometer. */
@Composable
private fun Pack(lit: Int, color: Color) {
    val off = LocalGr.current.track
    Canvas(Modifier.size(px(84), px(88))) {
        val u = size.width / 84
        for (i in 0 until PACK_CELLS) drawRoundRect(if (i >= PACK_CELLS - lit) color else off, Offset(0f, i * 18 * u), Size(size.width, 14 * u), CornerRadius(4 * u))
    }
}

