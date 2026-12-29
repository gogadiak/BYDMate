package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CAR_H
import com.bydmate.app.ui.design.CAR_W
import com.bydmate.app.ui.design.CarPlan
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
import com.bydmate.app.ui.design.drawCarPlan
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The scene's own box, mockup px; a lower card shows it smaller. */
private const val SCENE_W = 1300f
private const val SCENE_H = 1076f

/** The car's drawing in the scene. */
private const val CAR_X = 316f
private const val CAR_Y = 22f
private const val CAR_K = 2.06f

/** Place and size in the scene, mockup px. */
private fun Modifier.at(x: Int, y: Int, w: Int, h: Int) = offset(px(x), px(y)).size(px(w), px(h))
private fun Modifier.at(x: Int, y: Int, w: Int) = offset(px(x), px(y)).width(px(w))

/**
 * The car from above over the mountains: temperatures, seats and heaters stand where they are in the car, tyres by their
 * wheels, what the drive does at the sides. While the engine runs its cylinders fire under the bonnet and fuel dots run from the tank.
 */
@Composable
internal fun CarScene(s: GraphiteCardsState, modifier: Modifier) {
    val base = LocalGr.current
    // Over a picture the greys go one step up.
    val p = remember(base) {
        base.copy(textSecondary = lerp(base.textSecondary, base.textPrimary, 0.55f), textTertiary = base.textSecondary, track = base.textPrimary.copy(alpha = 0.2f))
    }
    Box(modifier.grCard(base, photo = true)) {
        Image(painterResource(R.drawable.gr_car_mountains), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Canvas(Modifier.fillMaxSize()) {
            fun shade(a: Float) = base.bg.copy(alpha = a)
            drawRect(Brush.horizontalGradient(0f to shade(0.72f), 0.3f to shade(0.34f), 0.7f to shade(0.34f), 1f to shade(0.72f)))
            drawRect(Brush.verticalGradient(0f to shade(0.45f), 0.25f to shade(0.1f), 0.65f to shade(0.1f), 1f to shade(0.6f)))
        }
        CompositionLocalProvider(LocalGr provides p) {
            BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
                Box(Modifier.requiredSize(px(SCENE_W), px(SCENE_H)).scale(minOf(1f, maxHeight / px(SCENE_H)))) { Scene(s) }
            }
        }
    }
}

@Composable
private fun Scene(s: GraphiteCardsState) {
    val p = LocalGr.current
    val d = s.data
    val (climate, act) = rememberClimate()
    val rpm = rememberQuantizedRpm(d.engineRpm?.let { abs(it) }) ?: 0
    val kw = (d.batteryPowerKw ?: d.powerKw)?.roundToInt()
    val low = lowTyres(d.tyreKpa)

    Canvas(Modifier.offset(px(CAR_X), px(CAR_Y)).size(px(CAR_W * CAR_K), px(CAR_H * CAR_K))) {
        drawCarPlan(p, CarPlan(low.map { if (it) TYRE_LOW else null }, heat = climate.rearGlass == true))
    }
    Motion(rpm > 0, d.powerFlow(kw), if (kw != null && kw < 0 && d.chargingStatus != 2) p.cold else p.electric)
    if (s.carName.isNotBlank()) CardHeader(R.drawable.gr_ic_car, s.carName.trim(), Modifier.at(34, 30, 1232), iconTint = GrTint.CABIN)

    val t = s.power.temps
    val motor = stringResource(R.string.home_gr_motor)
    val inverter = stringResource(R.string.home_gr_inverter)
    Part(motor, ThermoScale.MOTOR, t?.motorFront, Modifier.at(414, 204, 168, 192))
    Part(inverter, ThermoScale.INVERTER, t?.inverterFront, Modifier.at(718, 204, 168, 192))
    Part(motor, ThermoScale.MOTOR, t?.motorRear, Modifier.at(414, 782, 230, 120))
    Part(inverter, ThermoScale.INVERTER, t?.inverterRear, Modifier.at(656, 782, 230, 120))
    Part(stringResource(R.string.home_gr_battery), ThermoScale.BATTERY, d.batteryTemp, Modifier.at(566, 534, 168, 236), cells = true)

    HeatKey(climate.wheel, act::toggleWheel, ClimateIcons.WHEEL, R.string.home_gr_cl_wheel, Modifier.at(414, 416, 140, 106))
    HeatKey(climate.wiperService, act::toggleWiper, ClimateIcons.WIPER, R.string.home_gr_cl_wipers, Modifier.at(746, 416, 140, 106))
    HeatKey(climate.rearGlass, act::toggleRearGlass, ClimateIcons.REAR, R.string.home_gr_cl_glass, Modifier.at(580, 914, 140, 104))
    val seats = GraphiteLookState.seats
    for (i in 0..3) {
        Box(Modifier.at(if (i % 2 == 0) 414 else 746, if (i < 2) 534 else 658, 140, 112)) {
            SeatButton(climate.seats.of(seats, i), i, seats, Modifier.fillMaxSize()) { act.cycleSeat(i) }
        }
    }
    for (i in 0..3) Tyre(d, i, low[i], Modifier.at(if (i % 2 == 0) 34 else 996, if (i < 2) 254 else 728, 270))
    Sides(s, kw, rpm)
    Fan(climate, act, Modifier.at(1004, 890, 262))
}

/** Which way the battery's power runs: 1 to the motors, −1 back into the battery, 0 nowhere. */
internal fun HomeData.powerFlow(kw: Int?): Int = when {
    kw == null || kw == 0 -> 0
    chargingStatus == 2 || kw < 0 -> -1
    else -> 1
}

/** Power on the left, the engine on the right (on the charger the time to full), the coolant and the drive mode. */
@Composable
private fun Sides(s: GraphiteCardsState, kw: Int?, rpm: Int) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    val unit = stringResource(R.string.home_gr_kw)
    if (d.chargingStatus == 2) {
        Reading(stringResource(R.string.home_gr_charging_title), kw?.let { grInt(abs(it), lang) } ?: "—", unit, p.electric, Modifier.at(34, 424, 280)) {
            PowerScale(abs(kw ?: 0), CHARGE_KW, step = 50, p.electric, it)
        }
    } else {
        val color = if ((kw ?: 0) < 0) p.cold else p.electric
        Reading(stringResource(R.string.home_gr_power_title), kw?.let { grInt(it, lang) } ?: "—", unit, color, Modifier.at(34, 424, 280)) {
            PowerScale(kw ?: 0, DRIVE_KW, step = 100, color, it)
        }
    }
    Column(Modifier.at(1004, 424, 262)) {
        if (d.chargingStatus == 2) {
            Label(stringResource(R.string.home_gr_full_title))
            FullInTile(s.fullInMinutes())
        } else {
            val on = rpm > 0
            Reading(
                stringResource(R.string.home_gr_engine_title), if (on) grInt(rpm, lang) else stringResource(R.string.home_gr_engine_off),
                if (on) "RPM" else "", if (on) p.fuel else p.textSecondary, Modifier,
            ) { RpmScale(rpm, it) }
        }
        Row(Modifier.fillMaxWidth().padding(top = px(22)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(stringResource(R.string.home_gr_coolant))
            val c = s.power.coolantC
            Text(grDeg(c, lang), maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.warnColor(ThermoScale.COOLANT, c) ?: p.textPrimary))
        }
    }
    val mode = d.driveMode ?: return
    Column(Modifier.at(34, 904, 262)) {
        Label(stringResource(R.string.home_gr_drive))
        Text(mode, maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, if (mode == "EV") p.electric else p.fuel, tnum = false))
    }
}

@Composable
private fun Label(text: String) =
    Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = LocalGr.current.textSecondary, tnum = false))

/** A figure under its [title], its [scale] under it. */
@Composable
private fun Reading(title: String, value: String, unit: String, tint: Color, modifier: Modifier, scale: @Composable (Modifier) -> Unit) = Column(modifier) {
    Label(title)
    Row(Modifier.padding(top = px(6), bottom = px(14))) {
        Text(value, Modifier.cssLine(GrType.ACCENT).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, tint))
        Spacer(Modifier.width(px(10)))
        Text(unit, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = tint, tnum = false))
    }
    scale(Modifier.fillMaxWidth())
}

/** A tyre by its wheel: the pressure and the temperature, on the outer side; amber when low. A tap opens «Tyre sensors». */
@Composable
private fun Tyre(d: HomeData, i: Int, low: Boolean, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val open = LocalOpenTyres.current
    Column(if (open != null) modifier.grPress(onClick = open) else modifier, horizontalAlignment = if (i % 2 == 0) Alignment.End else Alignment.Start) {
        val small = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption)
        Row {
            Text(tyreBarText(d.tyreKpa.getOrNull(i), lang), Modifier.alignByBaseline(), maxLines = 1, softWrap = false,
                style = grStyle(GrType.VALUE, GrType.W_VALUE, color = if (low) TYRE_LOW else p.textPrimary))
            Spacer(Modifier.width(px(10)))
            Text(stringResource(R.string.home_gr_bar), Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = small)
        }
        Text(grDeg(d.tyreC.getOrNull(i), lang), maxLines = 1, softWrap = false, style = small)
    }
}

/** A part of the car: its name over its temperature, lit past the comfortable band; the battery with its [cells] between them. */
@Composable
private fun Part(name: String, scale: ThermoScale, t: Int?, modifier: Modifier, cells: Boolean = false) {
    val p = LocalGr.current
    val warn = p.warnColor(scale, t)
    Column(modifier.grTile(warn ?: p.textSecondary, grey = warn == null), Arrangement.spacedBy(px(6), Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false))
        if (cells) Pack(((arcFraction(scale, t) ?: 0f) * PACK_CELLS).roundToInt(), warn ?: p.textTertiary)
        FitText(
            grDeg(t, LocalGrLang.current), grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, warn ?: p.textPrimary), GrType.ACCENT, GrType.VALUE,
            Modifier.padding(horizontal = px(8)).cssLine(GrType.ACCENT),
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

/** A tile that hides the drawing under it. */
@Composable
private fun Modifier.solid(): Modifier = background(LocalGr.current.cardBottom, RoundedCornerShape(px(GR_TILE_R)))

@Composable
private fun HeatKey(on: Boolean?, onClick: () -> Unit, icon: ClimateIcons, name: Int, modifier: Modifier) =
    GrTile(on == true, onClick, modifier.solid(), accent = LocalGr.current.fuel) { ink ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ClimateIcon(icon, ink, size = 48f)
            FitText(stringResource(name), grStyle(GrType.CAPTION, GrType.W_CAPTION, color = ink, tnum = false), GrType.CAPTION, 18f, Modifier.padding(horizontal = px(10)))
        }
    }

@Composable
private fun Fan(climate: ClimateState, act: ClimateActions, modifier: Modifier) = Column(modifier) {
    Label(stringResource(R.string.home_gr_cl_fan))
    Row(Modifier.fillMaxWidth().padding(top = px(8)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        val figure = grStyle(GrType.VALUE, GrType.W_VALUE, color = LocalGr.current.textPrimary)
        GrTile(false, { act.fan(false) }, Modifier.size(px(98)).solid()) { Text("−", style = figure) }
        Text(climate.fan?.takeIf { climate.climateOn != false }?.toString() ?: "—", style = figure)
        GrTile(false, { act.fan(true) }, Modifier.size(px(98)).solid()) { Text("+", style = figure) }
    }
}

/* ---------------------------------------------------------------- motion */

/** A step of the motion: a few redraws of one small layer a second, not every frame. */
private const val STEP_MS = 140L

/** The dots' pitch along a flow; a step moves them a third of it. */
private const val PITCH = 18f

/** The order an in-line four fires in. */
private val FIRING = intArrayOf(0, 2, 3, 1)

/** Counts [STEP_MS] steps while [on]; the frame clock stops it with the screen. */
@Composable
private fun rememberSteps(on: Boolean): IntState {
    val step = remember { mutableIntStateOf(0) }
    LaunchedEffect(on) {
        while (on) {
            delay(STEP_MS)
            withFrameMillis { step.intValue++ }
        }
    }
    return step
}

/** The engine's cylinders, the fuel running to them and the battery's power along the other sill ([flow] as [powerFlow]). */
@Composable
private fun Motion(running: Boolean, flow: Int, power: Color) {
    val p = LocalGr.current
    val step = rememberSteps(running || flow != 0)
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / SCENE_W
        val n = step.intValue
        if (running) {
            val c = Offset(650 * u, 256 * u)
            drawCircle(Brush.radialGradient(listOf(p.fuel.copy(alpha = 0.42f), Color.Transparent), c, 210 * u), 210 * u, c)
        }
        engine(p, u, n.takeIf { running })
        if (flow != 0) dots(power, 555f, u, n * flow) { Offset(403f, 855f - it) }
        if (running) dots(p.fuel, 879f, u, n) { if (it < 700f) Offset(897f, 860f - it) else Offset(897f - (it - 700f), 160f) }
    }
}

/** Dots every [PITCH] along [length], [n] steps on; [at] gives a place by its distance from the start. */
private fun DrawScope.dots(color: Color, length: Float, u: Float, n: Int, at: (Float) -> Offset) {
    var way = n.mod(3) * PITCH / 3
    while (way <= length) {
        drawCircle(color, 4.5f * u, at(way) * u)
        way += PITCH
    }
}

/** Four cylinders in a line, nose to cabin; [step] fires them in turn, null = the engine rests. */
private fun DrawScope.engine(p: GrPalette, u: Float, step: Int?) {
    val on = step != null
    val rim = if (on) p.fuel else p.textTertiary
    val box = Offset(594 * u, 116 * u)
    val r = CornerRadius(GR_TILE_R * u)
    drawRoundRect(lerp(p.cardBottom, rim, if (on) 0.2f else 0.04f), box, Size(112 * u, 280 * u), r)
    drawRoundRect(rim.copy(alpha = if (on) 0.7f else 0.2f), box, Size(112 * u, 280 * u), r, style = Stroke(2 * u))
    for (i in 0..3) {
        val c = Offset(650 * u, (160 + i * 64) * u)
        // How long ago it fired: bright, then cooling over the other three.
        val age = step?.let { (it - FIRING.indexOf(i)).mod(4) }
        drawCircle(rim.copy(alpha = if (on) 1f else 0.55f), 28 * u, c, style = Stroke(3 * u))
        if (age == null) drawCircle(rim.copy(alpha = 0.3f), 18 * u, c, style = Stroke(3 * u))
        else drawCircle(lerp(lerp(p.fuel, Color.White, 0.6f), p.fuelDeep, age / 3f), 18 * u, c)
    }
}
