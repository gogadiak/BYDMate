package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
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
 * The car from above over the mountains: temperatures, seats and heaters stand where they are in the car, tyres by their
 * wheels, what the drive does at the sides. While the engine runs its cylinders fire under the bonnet and fuel dots run from the tank.
 */
@Composable
internal fun CarScene(s: GraphiteCardsState, modifier: Modifier) {
    val base = LocalGr.current
    Box(modifier.grCard(base, photo = true)) {
        Image(painterResource(R.drawable.gr_car_mountains), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Canvas(Modifier.fillMaxSize()) {
            fun shade(a: Float) = base.bg.copy(alpha = a)
            drawRect(Brush.horizontalGradient(0f to shade(0.72f), 0.3f to shade(0.34f), 0.7f to shade(0.34f), 1f to shade(0.72f)))
            drawRect(Brush.verticalGradient(0f to shade(0.45f), 0.25f to shade(0.1f), 0.65f to shade(0.1f), 1f to shade(0.6f)))
        }
        CompositionLocalProvider(LocalGr provides rememberPhotoPalette()) {
            FitScene(SCENE_W, SCENE_H, Modifier.fillMaxSize()) { Scene(s) }
        }
    }
}

@Composable
private fun Scene(s: GraphiteCardsState) {
    val d = s.data
    val (climate, act) = rememberClimate()
    val rpm = rememberQuantizedRpm(d.engineRpm?.let { abs(it) }) ?: 0
    val power = powerNow(d)
    val low = lowTyres(d.tyreKpa)

    CarFromAbove(low, heat = climate.rearGlass == true, Modifier.at(322, 40, CAR_PHOTO_W, CAR_PHOTO_H))
    Motion(rpm > 0, d.powerFlow(power.kw), power.color)
    if (s.carName.isNotBlank()) CardHeader(R.drawable.gr_ic_car, s.carName.trim(), Modifier.at(34, 30, 1232), iconTint = GrTint.CABIN)

    val t = s.power.temps
    val motor = stringResource(R.string.home_gr_motor)
    val inverter = stringResource(R.string.home_gr_inverter)
    Part(motor, ThermoScale.MOTOR, t?.motorFront, Modifier.at(414, 204, 168, 192))
    Part(inverter, ThermoScale.INVERTER, t?.inverterFront, Modifier.at(718, 204, 168, 192))
    Part(motor, ThermoScale.MOTOR, t?.motorRear, Modifier.at(414, 779, 232, 124))
    Part(inverter, ThermoScale.INVERTER, t?.inverterRear, Modifier.at(654, 779, 232, 124))
    Part(stringResource(R.string.home_gr_battery), ThermoScale.BATTERY, d.batteryTemp, Modifier.at(560, 533, 176, 238), cells = true)

    HeatKey(climate.wheel, act::toggleWheel, ClimateIcons.WHEEL, R.string.home_gr_cl_wheel, Modifier.at(414, 416, 140, 106))
    HeatKey(climate.wiperService, act::toggleWiper, ClimateIcons.WIPER, R.string.home_gr_cl_wipers, Modifier.at(746, 416, 140, 106))
    HeatKey(climate.rearGlass, act::toggleRearGlass, ClimateIcons.REAR, R.string.home_gr_cl_glass, Modifier.at(575, 914, 150, 106))
    val seats = GraphiteLookState.seats
    for (i in 0..3) {
        Box(Modifier.at(if (i % 2 == 0) 414 else 746, if (i < 2) 534 else 658, 140, 112)) {
            SeatButton(climate.seats.of(seats, i), i, seats, Modifier.fillMaxSize().solid()) { act.cycleSeat(i) }
        }
    }
    for (i in 0..3) Tyre(d, i, low[i])
    Sides(s, power, rpm)
    Fan(climate, act, Modifier.at(1004, 890, 262))
}

/** A part of the car: its name over its temperature ([size] high), lit past the comfortable band; the battery with its [cells] between them. */
@Composable
internal fun Part(name: String, scale: ThermoScale, t: Int?, modifier: Modifier, cells: Boolean = false, size: Float = GrType.ACCENT) {
    val p = LocalGr.current
    val warn = p.warnColor(scale, t)
    Column(modifier.solid().grTile(warn ?: p.textSecondary, grey = warn == null), Arrangement.spacedBy(px(6), Alignment.CenterVertically), Alignment.CenterHorizontally) {
        FitText(name, grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.CAPTION, 18f, Modifier.padding(horizontal = px(8)))
        if (cells) Pack(((arcFraction(scale, t) ?: 0f) * PACK_CELLS).roundToInt(), warn ?: p.textTertiary)
        FitText(
            grDeg(t, LocalGrLang.current), grStyle(size, GrType.W_ACCENT, -1f, warn ?: p.textPrimary), size, size * 0.7f,
            Modifier.padding(horizontal = px(8)).cssLine(size),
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

/** A tile of dark glass: it hides the picture under it, the readings painted there included; [alpha] lets the picture through. */
@Composable
internal fun Modifier.solid(alpha: Float = 1f): Modifier = LocalGr.current.let { p ->
    background(Brush.verticalGradient(listOf(0.18f, 0.08f).map { lerp(p.cardBottom, p.textPrimary, it).copy(alpha = alpha) }), RoundedCornerShape(px(GR_TILE_R)))
}

@Composable
private fun HeatKey(on: Boolean?, onClick: () -> Unit, icon: ClimateIcons, name: Int, modifier: Modifier) =
    GrTile(on == true, onClick, modifier.solid(), accent = LocalGr.current.fuel) { ink ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ClimateIcon(icon, ink, size = 48f)
            FitText(stringResource(name), grStyle(GrType.CAPTION, GrType.W_CAPTION, color = ink, tnum = false), GrType.CAPTION, 18f, Modifier.padding(horizontal = px(10)))
        }
    }
