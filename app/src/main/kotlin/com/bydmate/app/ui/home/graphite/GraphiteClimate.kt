@file:Suppress("TooManyFunctions") // one small composable per part of the window

package com.bydmate.app.ui.home.graphite

import android.content.Context
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.R
import com.bydmate.app.data.automation.ActionDispatcher
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.nativestack.FidCatalogManager
import com.bydmate.app.data.vehicle.ChannelTrace
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.data.vehicle.RearSeat
import com.bydmate.app.data.vehicle.RearSeatFunction
import com.bydmate.app.data.vehicle.RearSeatHeat
import com.bydmate.app.data.vehicle.WriteAllowlist
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.automation.LevelFamily
import com.bydmate.app.ui.design.CARD_HEADER_H
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrSeats
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/* ---------------------------------------------------------------- «Климат» tab (owner, 2026-12-09) */

/** The seats' [levels] (driver, passenger, rear left, rear right; 0 off … 2) in the [mode] they were read in. */
data class SeatLevels(val mode: GrSeats = GrSeats.HEAT, private val levels: List<Int?> = listOf(null, null, null, null)) {
    /** Seat [i] in the mode [shown]; unknown while these are the other mode's levels. */
    fun of(shown: GrSeats, i: Int): Int? = levels[i].takeIf { shown == mode }

    fun with(shown: GrSeats, i: Int, level: Int) = SeatLevels(shown, levels.indices.map { if (it == i) level else of(shown, it) })
}

/** What the climate buttons show; null = the car does not say (the button reads «off»). */
data class ClimateState(
    val wheel: Boolean? = null,
    val rearGlass: Boolean? = null,
    val seats: SeatLevels = SeatLevels(),
    val fan: Int? = null,
    val climateOn: Boolean? = null,
    val wiperService: Boolean? = null,
)

/** The seat heat levels the Leopard 5 has (owner, 2026-12-09). */
internal const val SEAT_LEVELS = 2

/** Fan speeds of the car. */
internal const val FAN_MIN = 1
internal const val FAN_MAX = 7

/** The command family of seat [i] (driver, passenger, rear left, rear right) in [mode]. */
internal fun seatFamily(mode: GrSeats, i: Int): LevelFamily = when (mode) {
    GrSeats.HEAT -> HEAT_FAMILIES[i]
    GrSeats.VENT -> VENT_FAMILIES[i]
}

private val HEAT_FAMILIES = listOf(
    LevelFamily.SEAT_HEAT_DRIVER, LevelFamily.SEAT_HEAT_PASSENGER,
    LevelFamily.SEAT_HEAT_REAR_LEFT, LevelFamily.SEAT_HEAT_REAR_RIGHT,
)
private val VENT_FAMILIES = listOf(
    LevelFamily.SEAT_VENT_DRIVER, LevelFamily.SEAT_VENT_PASSENGER,
    LevelFamily.SEAT_VENT_REAR_LEFT, LevelFamily.SEAT_VENT_REAR_RIGHT,
)

/** The next seat level a tap gives: off → 1 → 2 → off. */
internal fun nextSeatLevel(level: Int?): Int = when (level ?: 0) {
    // As the car's own menu (owner, 2.0.3): the first press heats at 2, the second at 1, the third stops.
    0 -> SEAT_LEVELS
    1 -> 0
    else -> 1
}

/**
 * The fan speed after a − or +: within 1…7; «+» with the climate off starts the fan at 1 (owner,
 * 2026-12-09); null = nothing to send.
 */
internal fun nextFan(fan: Int?, climateOn: Boolean?, up: Boolean): Int? = when {
    up && climateOn == false -> FAN_MIN
    fan == null -> if (up) FAN_MIN else null
    up -> (fan + 1).coerceAtMost(FAN_MAX).takeIf { it != fan }
    else -> (fan - 1).coerceAtLeast(FAN_MIN).takeIf { it != fan }
}

/**
 * Reads the climate state while the tab is shown (every [POLL_MS]) and sends the buttons' commands
 * through the automation's dispatcher, so every write keeps its safety checks (allowlist, the wiper's
 * service channel). A tap shows its result at once; the next read confirms or corrects it.
 */
@HiltViewModel
class GraphiteClimateViewModel @Inject constructor(
    private val dispatcher: ActionDispatcher,
    private val helper: HelperClient,
    @ApplicationContext private val context: Context,
) : ViewModel(), ClimateActions {
    private val _state = MutableStateFlow(ClimateState())
    val state: StateFlow<ClimateState> = _state.asStateFlow()

    /** Until this time a tapped value stands even if a read says otherwise (the car takes a moment). */
    @Volatile private var holdUntil = 0L

    /** Reads the state again and again while [active] says so (the tab is on screen). */
    suspend fun poll() {
        while (true) {
            // The hold is checked after the read: a tap may land while the car is still answering.
            val fresh = read()
            if (fresh != null && System.currentTimeMillis() >= holdUntil) _state.value = fresh
            delay(POLL_MS)
        }
    }

    @Suppress("TooGenericExceptionCaught") // a failed read leaves the buttons as they are
    private suspend fun read(): ClimateState? = try {
        val live = TrackingService.lastData.value
        val catalog = FidCatalogManager.readCachedCatalog(context)
        val mode = GraphiteLookState.seats
        val vent = mode == GrSeats.VENT
        val rearFunction = if (vent) RearSeatFunction.VENT else RearSeatFunction.HEAT
        ClimateState(
            wheel = helper.read(WriteAllowlist.STEERING_HEAT_STATE_DEV, WriteAllowlist.STEERING_HEAT_STATE_FID)?.toInt()?.let { onOff(it, on = 2, off = 1) },
            // The catalog may not name it (owner, 2.0.2: the button stayed grey with the heat on), so
            // the BYD framework's AC_DEFROST_REAR_STATE fid stands in: 1 on, 0 off.
            rearGlass = helper.read(AC_DEV, catalog?.fidOf(REAR_DEFROST_STATE) ?: REAR_DEFROST_STATE_FID)?.toInt()
                ?.let { onOff(it, on = 1, off = 0) },
            seats = SeatLevels(mode, listOf(
                dispatcher.frontSeatLevel(driver = true, vent, live)?.coerceIn(0, SEAT_LEVELS),
                dispatcher.frontSeatLevel(driver = false, vent, live)?.coerceIn(0, SEAT_LEVELS),
                rearSeat(catalog, RearSeat.LEFT, rearFunction),
                rearSeat(catalog, RearSeat.RIGHT, rearFunction),
            )),
            fan = live?.fanLevel?.takeIf { it in FAN_MIN..FAN_MAX },
            climateOn = live?.acStatus?.let { it == 1 },
            wiperService = helper.read(WriteAllowlist.WIPER_DEV, WriteAllowlist.WIPER_SERVICE_STATE_FID)?.toInt()?.let { onOff(it, on = 1, off = 2) },
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "climate read failed", e)
        null
    }

    private suspend fun rearSeat(catalog: com.bydmate.app.data.nativestack.FidCatalog?, seat: RearSeat, function: RearSeatFunction): Int? {
        val fid = RearSeatHeat.addresses(catalog, seat, function)?.stateFid ?: return null
        // The Setting state reads the written value: 1 off, 2 level 1, 3 level 2.
        return helper.read(RearSeatHeat.READ_DEV, fid)?.toInt()?.takeIf { it in 1..SEAT_LEVELS + 1 }?.minus(1)
    }

    override fun toggleWheel() {
        val on = _state.value.wheel == true
        send(if (on) "关闭方向盘加热" else "方向盘加热") { it.copy(wheel = !on) }
    }

    override fun toggleRearGlass() {
        val on = _state.value.rearGlass == true
        send(if (on) "关闭后视镜加热" else "后视镜加热") { it.copy(rearGlass = !on) }
    }

    /** Seat [i] (driver, passenger, rear left, rear right) to its next level, heat or ventilation as Settings say. */
    override fun cycleSeat(i: Int) {
        val mode = GraphiteLookState.seats
        val level = nextSeatLevel(_state.value.seats.of(mode, i))
        send(seatFamily(mode, i).command(level)) { it.copy(seats = it.seats.with(mode, i, level)) }
    }

    override fun fan(up: Boolean) {
        val s = _state.value
        val next = nextFan(s.fan, s.climateOn, up) ?: return
        send("风量$next") { it.copy(fan = next, climateOn = true) }
    }

    override fun toggleWiper() {
        val on = _state.value.wiperService == true
        send(if (on) "退出雨刮维修模式" else "雨刮维修模式") { it.copy(wiperService = !on) }
    }

    private fun send(command: String, shown: (ClimateState) -> ClimateState) {
        val before = _state.value
        _state.update(shown)
        holdUntil = System.currentTimeMillis() + HOLD_MS
        viewModelScope.launch {
            val r = dispatcher.dispatch(ActionDef(command = command, displayName = "", kind = "param"), TrackingService.lastData.value)
            ChannelTrace.add("Климат: $command -> ${if (r.success) "OK" else "отказ: ${r.reason}"}")
            if (!r.success) {
                // Refused (the wipers not fitted, no such seat): the button goes back.
                Log.i(TAG, "climate $command refused: ${r.reason}")
                _state.value = before
                holdUntil = 0L
            }
        }
    }

    private companion object {
        const val TAG = "GraphiteClimate"
        const val POLL_MS = 2_000L
        const val HOLD_MS = 4_000L
        const val AC_DEV = 1000

        /** The rear window (and mirror) heat's state on the air-con device. */
        const val REAR_DEFROST_STATE = "Ac.AC_DEFROST_REAR_STATE"

        /** AC_DEFROST_REAR_STATE (0x43400031) from the BYD framework, when the catalog lacks the name. */
        const val REAR_DEFROST_STATE_FID = 1128267825

        fun onOff(v: Int, on: Int, off: Int): Boolean? = when (v) {
            on -> true
            off -> false
            else -> null
        }
    }
}

/** What the climate buttons do. */
interface ClimateActions {
    fun toggleWheel()
    fun toggleRearGlass()
    fun cycleSeat(i: Int)
    fun fan(up: Boolean)
    fun toggleWiper()
}

/** The climate as the car says, read while the caller is on screen, and its buttons' actions. */
@Composable
internal fun rememberClimate(): Pair<ClimateState, ClimateActions> {
    // The screenshot test draws the buttons from a given state, without a car or Hilt.
    LocalClimatePreview.current?.let { return it to NoClimate }
    val vm: GraphiteClimateViewModel = hiltViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.poll() } }
    return state to vm
}

private object NoClimate : ClimateActions {
    override fun toggleWheel() = Unit
    override fun toggleRearGlass() = Unit
    override fun cycleSeat(i: Int) = Unit
    override fun fan(up: Boolean) = Unit
    override fun toggleWiper() = Unit
}

/**
 * The pane: captions over rows of square-cornered buttons — the wheel and the rear glass (with the
 * mirrors), four seats (two level dots each), the fan (− speed +, a 7-step scale) and the front
 * wipers' service position (any gear, owner 2.0.1). Off is the bare pictogram, on the scheme's fuel orange.
 */
@Composable
internal fun ClimatePane() {
    val (state, act) = rememberClimate()
    ClimateButtons(state, act::toggleWheel, act::toggleRearGlass, act::cycleSeat, act::fan, act::toggleWiper)
}

/** A fixed state for the screenshot test; null on the car. */
internal val LocalClimatePreview = staticCompositionLocalOf<ClimateState?> { null }

/** The wall clock the GPS fix age is counted by; a preview gives its own. */
internal val LocalGrClock = staticCompositionLocalOf<() -> Long> { { System.currentTimeMillis() } }

/** The buttons for [s]; split from [ClimatePane] so the screenshot test draws it without a car. */
@Composable
internal fun ClimateButtons(
    s: ClimateState,
    onWheel: () -> Unit,
    onGlass: () -> Unit,
    onSeat: (Int) -> Unit,
    onFan: (Boolean) -> Unit,
    onWiper: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(px(16))) {
        val warm = LocalGr.current.fuel
        CaptionRow(stringResource(R.string.home_gr_cl_wheel), stringResource(R.string.home_gr_cl_glass))
        ButtonRow {
            GrTile(s.wheel == true, onWheel, Modifier.weight(1f).fillMaxHeight(), accent = warm) { ClimateIcon(ClimateIcons.WHEEL, it) }
            GrTile(s.rearGlass == true, onGlass, Modifier.weight(1f).fillMaxHeight(), accent = warm) { ClimateIcon(ClimateIcons.REAR, it) }
        }
        val mode = GraphiteLookState.seats
        CaptionRow(stringResource(if (mode == GrSeats.VENT) R.string.home_gr_cl_seats_vent else R.string.home_gr_cl_seats))
        for (row in 0..1) {
            ButtonRow {
                for (i in row * 2..row * 2 + 1) SeatButton(s.seats.of(mode, i), i, mode, Modifier.weight(1f)) { onSeat(i) }
            }
        }
        CaptionRow(stringResource(R.string.home_gr_cl_fan))
        FanRow(s.fan.takeIf { s.climateOn != false }, onFan, Modifier.fillMaxWidth().weight(1f))
        ButtonRow {
            GrTile(s.wiperService == true, onWiper, Modifier.weight(1f).fillMaxHeight(), accent = warm) { tint ->
                ClimateIcon(ClimateIcons.WIPER, tint)
                Spacer(Modifier.width(px(14)))
                FitText(
                    stringResource(R.string.home_gr_cl_wiper), grStyle(GrType.LABEL, GrType.W_LABEL, color = tint, tnum = false),
                    GrType.LABEL, 22f, Modifier.weight(1f, fill = false), lineBox = true,
                )
            }
        }
    }
}

/** Pano's climate card: the wipers level with the title, the seats as they stand in the car, beside them the wheel and the glass over the fan. */
@Composable
internal fun ClimateWideCard(modifier: Modifier) = CardBody(modifier, bottom = 24) {
    val (s, act) = rememberClimate()
    val warm = LocalGr.current.fuel
    Box(Modifier.height(px(CARD_HEADER_H))) {
        CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_climate_tab), iconTint = warm)
        GrTile(s.wiperService == true, act::toggleWiper, Modifier.align(Alignment.CenterEnd).requiredSize(px(320), px(68)), accent = warm) { ink ->
            ClimateIcon(ClimateIcons.WIPER, ink, size = 44f)
            Spacer(Modifier.width(px(14)))
            FitText(stringResource(R.string.home_gr_cl_wiper), grStyle(GrType.TILE, GrType.W_LABEL, color = ink, tnum = false), GrType.TILE, 20f, Modifier.weight(1f, fill = false).padding(end = px(10)), lineBox = true)
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(28)), Arrangement.spacedBy(px(28))) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(px(16))) {
            for (row in 0..1) ButtonRow { for (i in row * 2..row * 2 + 1) SidedSeat(s, i, Modifier.weight(1f).fillMaxHeight()) { act.cycleSeat(i) } }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(px(16))) {
            ButtonRow {
                GrTile(s.wheel == true, act::toggleWheel, Modifier.weight(1f).fillMaxHeight(), accent = warm) { ClimateIcon(ClimateIcons.WHEEL, it) }
                GrTile(s.rearGlass == true, act::toggleRearGlass, Modifier.weight(1f).fillMaxHeight(), accent = warm) { ClimateIcon(ClimateIcons.REAR, it) }
            }
            FanRow(s.fan.takeIf { s.climateOn != false }, act::fan, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

/**
 * Grey captions over the buttons: two stand over the two columns, a single one spans both. The caption reports 8 px
 * less than its height, so it reaches 8 px into the gap and sits 8 px over its buttons (CSS margin −8).
 */
@Composable
private fun CaptionRow(vararg text: String) {
    val p = LocalGr.current
    Row(
        Modifier.fillMaxWidth().layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val pull = px(CAPTION_PULL).roundToPx()
            layout(placeable.width, (placeable.height - pull).coerceAtLeast(0)) { placeable.place(0, 0) }
        },
        horizontalArrangement = Arrangement.spacedBy(px(16)),
    ) {
        text.forEach {
            FitText(
                it, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f,
                Modifier.weight(1f), lineBox = true,
            )
        }
    }
}

/** The fan in the vent seat's 32-unit box: its 24-unit drawing scaled into the waves' place. */
private const val SEAT_FAN_X = 12.5f
private const val SEAT_FAN_Y = 3.5f
private const val SEAT_FAN_K = 0.6f

/** How far a caption reaches into the gap under it, mockup px. */
private const val CAPTION_PULL = 8f

@Composable
private fun ColumnScope.ButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(px(16)), content = content)
}

/** Seat [i]: its pictogram (the right seats mirrored) and two level dots, lit in orange for heat, blue for ventilation. */
@Composable
internal fun SeatButton(level: Int?, i: Int, mode: GrSeats, modifier: Modifier, onClick: () -> Unit) {
    GrTile((level ?: 0) > 0, onClick, modifier.fillMaxHeight(), accent = mode.accent(LocalGr.current)) { tint -> SeatFace(level, i, mode, tint) }
}

/** The colour of what the seats do: warm or cool. */
internal fun GrSeats.accent(p: GrPalette): Color = if (this == GrSeats.VENT) p.cold else p.fuel

/** What a seat's key shows, in [tint]: the pictogram and its level; a right seat is the left one's mirror image, dots and all. */
@Composable
internal fun SeatFace(level: Int?, i: Int, mode: GrSeats, tint: Color, size: Float = 52f, gap: Float = 14f, dot: Float = 8f) {
    val l = level ?: 0
    val accent = mode.accent(LocalGr.current)
    val right = i % 2 == 1
    val dots = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(px(6))) {
            for (n in SEAT_LEVELS downTo 1) {
                val color = if (l >= n) accent else if (l > 0) accent.copy(alpha = 0.3f) else LocalGr.current.track
                Box(Modifier.size(px(dot)).lamp(color, lit = l >= n))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(px(gap)), verticalAlignment = Alignment.CenterVertically) {
        if (right) dots()
        ClimateIcon(if (mode == GrSeats.VENT) ClimateIcons.SEAT_VENT else ClimateIcons.SEAT, tint, mirror = right, size = size)
        if (!right) dots()
    }
}

/** − | the fan icon and speed over a 7-step scale | +, in the grey tile (owner, 2026-12-10); [tiled]: «−» and «+» on tiles of their own. */
@Composable
internal fun FanRow(fan: Int?, onFan: (Boolean) -> Unit, modifier: Modifier, keyW: Float = 76f, tiled: Boolean = false) {
    val p = LocalGr.current
    Row(
        modifier.grTile(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val key = Modifier.width(px(keyW)).fillMaxHeight()
        FanKey("−", key, tiled) { onFan(false) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClimateIcon(ClimateIcons.FAN, p.textSecondary, size = 30f)
                Spacer(Modifier.width(px(10)))
                Text(fan?.toString() ?: "—", maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary))
            }
            FanSteps(fan, Modifier.padding(top = px(4)).width(px(136)))
        }
        FanKey("+", key, tiled) { onFan(true) }
    }
}

/** The same with no pictogram, for a tile under the fan's name: − | speed | + over the scale. */
@Composable
internal fun FanTile(fan: Int?, onFan: (Boolean) -> Unit, modifier: Modifier) {
    val p = LocalGr.current
    Column(modifier.grTile()) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            val key = Modifier.width(px(98)).fillMaxHeight()
            val line = @Composable { Box(Modifier.size(px(1), px(52)).background(p.divider)) }
            FanKey("−", key) { onFan(false) }
            line()
            Text(fan?.toString() ?: "—", Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary))
            line()
            FanKey("+", key) { onFan(true) }
        }
        FanSteps(fan, Modifier.fillMaxWidth().padding(start = px(20), end = px(20), bottom = px(16)))
    }
}

@Composable
private fun FanSteps(fan: Int?, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(px(4))) {
    val p = LocalGr.current
    for (i in 1..FAN_MAX) (fan != null && i <= fan).let { on -> Box(Modifier.weight(1f).height(px(6)).lamp(if (on) p.fuel else p.track, on)) }
}

@Composable
private fun FanKey(sign: String, modifier: Modifier, tiled: Boolean = false, onClick: () -> Unit) {
    val p = LocalGr.current
    Box(modifier.grPress(onClick = onClick), contentAlignment = Alignment.Center) {
        if (tiled) Box(Modifier.size(px(88)).grTile())
        Text(sign, maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
            style = grStyle(40f, 400, color = p.textPrimary, tnum = false).copy(lineHeight = fs(48f)))
    }
}

/** The tab's pictograms, as the mockup draws them (Tabler-like strokes in a 32 box; the fan in 24). */
internal enum class ClimateIcons { WHEEL, REAR, SEAT, SEAT_VENT, FAN, WIPER }

/** A wavy heat line, 6 × 10 at its own origin. */
private const val WAVE = "M3 0.8 q1.6 1.4 0 2.8 q-1.6 1.4 0 2.8 q1.6 1.4 0 2.8"

private object ClimatePaths {
    val wave = svgPath(WAVE)
    val wheelRim = svgPath("M7 19a9 9 0 1 0 18 0a9 9 0 1 0 -18 0")
    val wheelHub = svgPath("M13.4 19a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0")
    val wheelSpokes = svgPath("M7.3 18 L13.4 18.6 M24.7 18 L18.6 18.6 M16 21.6 L16 28")
    val rear = svgPath("M4 11 Q16 7.5 28 11 L26 26 Q16 28 6 26 Z")
    val rearWaves = svgPath(
        "M11 23 q1.6 -1.4 0 -2.8 q-1.6 -1.4 0 -2.8 q1.6 -1.4 0 -2.8 M16 23 q1.6 -1.4 0 -2.8 q-1.6 -1.4 0 -2.8 q1.6 -1.4 0 -2.8 " +
            "M21 23 q1.6 -1.4 0 -2.8 q-1.6 -1.4 0 -2.8 q1.6 -1.4 0 -2.8",
    )
    val mirrorL = svgPath("M2.3 3.5h2.5a1.5 1.5 0 0 1 1.5 1.5v1a1.5 1.5 0 0 1 -1.5 1.5h-2.5a1.5 1.5 0 0 1 -1.5 -1.5v-1a1.5 1.5 0 0 1 1.5 -1.5z")
    val mirrorR = svgPath("M27.2 3.5h2.5a1.5 1.5 0 0 1 1.5 1.5v1a1.5 1.5 0 0 1 -1.5 1.5h-2.5a1.5 1.5 0 0 1 -1.5 -1.5v-1a1.5 1.5 0 0 1 1.5 -1.5z")
    val headrest = svgPath("M7 2h2a2 2 0 0 1 2 2v0.5a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-0.5a2 2 0 0 1 2 -2z")
    val seat = svgPath("M6.2 8.5 L8.6 19.5 Q9 21 10.6 21 L24 21 Q26 21 26 23 L26 24 Q26 26 24 26 L9.5 26 Q6.6 26 6 23 L3.8 10.5 Q3.4 8.5 5.2 8.5 Z")
    val fanHub = svgPath("M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val fanBlades = svgPath(
        "M12 10 C10 6 11 2.5 13.6 3 C16.2 3.5 15.2 7.5 12.7 10.3 M13.8 13 C18.2 12.6 21.2 14.6 20.2 17 C19.3 19.4 15.5 17.8 13.4 14.1 " +
            "M10.3 13 C7.9 16.7 4.5 17.9 3.5 15.5 C2.6 13 6.2 11.4 10.2 11.7",
    )
    val wiperArc = svgPath("M3 26 Q16 4 29 26")
    val wiperBlade = svgPath("M16 27 L9.5 11")
    val wiperArrow = svgPath("M22 9 v-6 M19.5 5.5 l2.5 -2.5 l2.5 2.5")
}

/** One pictogram, [size] mockup px (52 for the buttons), in [tint]; [mirror] flips it left-right. */
@Composable
internal fun ClimateIcon(icon: ClimateIcons, tint: Color, mirror: Boolean = false, size: Float = 52f) {
    Canvas(Modifier.size(px(size))) {
        val box = if (icon == ClimateIcons.FAN) 24f else 32f
        val k = this.size.width / box
        scale(if (mirror) -k else k, k, pivot = Offset.Zero) {
            translate(left = if (mirror) -box else 0f) { drawClimateIcon(icon, tint) }
        }
    }
}

private fun DrawScope.drawClimateIcon(icon: ClimateIcons, tint: Color) {
    val s = ClimatePaths
    fun stroke(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun waves(xs: List<Float>, y: Float, h: Float) {
        for (x in xs) translate(x, y) { scale(5f / 6f, h / 10f, pivot = Offset.Zero) { drawPath(s.wave, tint, style = stroke(1.5f * 6f / 5f)) } }
    }
    when (icon) {
        ClimateIcons.WHEEL -> {
            drawPath(s.wheelRim, tint, style = stroke(2f))
            drawPath(s.wheelHub, tint, style = stroke(2f))
            drawPath(s.wheelSpokes, tint, style = stroke(2f))
            waves(listOf(9.5f, 13.5f, 17.5f), 0f, 8f)
        }
        ClimateIcons.REAR -> {
            drawPath(s.rear, tint, style = stroke(2f))
            drawPath(s.rearWaves, tint, style = stroke(1.6f))
            drawPath(s.mirrorL, tint, style = stroke(1.6f))
            drawPath(s.mirrorR, tint, style = stroke(1.6f))
        }
        ClimateIcons.SEAT -> {
            drawPath(s.headrest, tint, style = stroke(2f))
            drawPath(s.seat, tint, style = stroke(2f))
            waves(listOf(13f, 18f, 23f), 5f, 12f)
        }
        // Ventilation: the fan where the heat waves stand, at the strokes' width of the rest.
        ClimateIcons.SEAT_VENT -> {
            drawPath(s.headrest, tint, style = stroke(2f))
            drawPath(s.seat, tint, style = stroke(2f))
            translate(SEAT_FAN_X, SEAT_FAN_Y) {
                scale(SEAT_FAN_K, pivot = Offset.Zero) {
                    drawPath(s.fanHub, tint, style = stroke(1.7f / SEAT_FAN_K))
                    drawPath(s.fanBlades, tint, style = stroke(1.7f / SEAT_FAN_K))
                }
            }
        }
        ClimateIcons.FAN -> {
            drawPath(s.fanHub, tint, style = stroke(1.7f))
            drawPath(s.fanBlades, tint, style = stroke(1.7f))
        }
        ClimateIcons.WIPER -> {
            drawPath(s.wiperArc, tint, style = stroke(2f))
            drawPath(s.wiperBlade, tint, style = stroke(2.4f))
            drawCircle(tint, 1.8f, Offset(16f, 27f))
            drawPath(s.wiperArrow, tint, style = stroke(1.7f))
        }
    }
}
