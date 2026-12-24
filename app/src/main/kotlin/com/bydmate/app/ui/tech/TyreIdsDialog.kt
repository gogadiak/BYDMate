@file:Suppress("TooManyFunctions") // the tyre window: car, sets table, plan, confirmations, result and their small parts

package com.bydmate.app.ui.tech

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.zIndex
import com.bydmate.app.R
import com.bydmate.app.data.tpms.TpmsError
import com.bydmate.app.data.tpms.TpmsPhase
import com.bydmate.app.data.tpms.TpmsProbe
import com.bydmate.app.data.tpms.TpmsRepository
import com.bydmate.app.data.tpms.TyreBattery
import com.bydmate.app.data.tpms.TyrePlan
import com.bydmate.app.data.tpms.TyrePlanError
import com.bydmate.app.data.tpms.TyrePlans
import com.bydmate.app.data.tpms.TyreSetName
import com.bydmate.app.data.tpms.TyreWheelStatus
import com.bydmate.app.data.tpms.TyreWheelStatuses
import com.bydmate.app.data.tpms.tyreHex
import com.bydmate.app.helper.dtc.TpmsStatus
import com.bydmate.app.helper.dtc.TpmsVerdict
import com.bydmate.app.helper.dtc.TpmsWire
import com.bydmate.app.ui.design.CAR_FRONT_AXLE
import com.bydmate.app.ui.design.CAR_H
import com.bydmate.app.ui.design.CAR_REAR_AXLE
import com.bydmate.app.ui.design.CAR_W
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBlock
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrField
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrSection
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.drawCar
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import kotlin.math.roundToInt

/** The window's screens, as the states of mock `2026-11-20-tyre-ids-firmware-ui.html`. */
private enum class TyreStep { VIEW, PLAN, ONE, CONFIRM1, CONFIRM2, RESULT }

/**
 * What the confirmations lead to: the target per wheel (null = leave), the set it comes from or the
 * single [wheel], or [undo] = «Вернуть как было» of the last write.
 */
private data class TyreDraft(val target: List<String?>, val set: TyreSetName?, val wheel: Int?, val undo: Boolean = false)

/** What the window asks of the repository; [onStep] logs a step it does not see. */
@Suppress("LongParameterList") // one callback per window action
internal class TyreIdsActions(
    val onTake: (TyreSetName) -> Unit,
    val onSave: (TyreSetName, Int, String?) -> Unit,
    /** target, set, wheel, and the «было» IDs the confirmation showed. */
    val onWrite: (List<String?>, TyreSetName?, Int?, List<Int?>) -> Unit,
    val onUndo: (List<Int?>) -> Unit,
    val onStep: (String) -> Unit,
    /** A new gear or service sample, or a job ended, while the window is open (TpmsRepository.onParkAgain). */
    val onParkAgain: () -> Unit,
    /** «Проверить доступ» on a block the write does not take (TpmsRepository.probe). */
    val onProbe: () -> Unit = {},
)

/**
 * «Вернуть как было» opens the first confirmation afresh: the draft back to the last write's
 * «было», and the box of confirmation 1 unticked, so «Далее» waits for a new tick.
 */
private fun undoStart(before: List<Int?>): Pair<TyreDraft, Boolean> =
    TyreDraft(before.map { it?.let(::tyreHex) }, null, null, undo = true) to false

/** The IDs now in the block and the one write this window is about, worked out once per frame. */
private class TyreCtx(
    val state: TyreWindowState,
    val actions: TyreIdsActions,
    val current: List<Int?>,
    val before: List<Int?>,
) {
    val block: TyreWriteBlock? get() = state.tyreWriteBlock

    /**
     * The plan of [draft] from its «было», [current], the last read: for an undo too, as that is
     * the last write's read-back or the read on P after an incomplete write (TpmsRepository.onParkAgain).
     */
    fun plan(draft: TyreDraft): TyrePlan = TyrePlans.build(current, draft.target)
}

/**
 * «Датчики колёс» (CONTEXT.md «Номера датчиков колёс»): the car on the left with pressure, temperature,
 * sensor ID and battery per wheel, the winter and summer sets on the right. Writing goes through two
 * confirmations and needs a Leopard 3 shaped read on P; pressure and temperature are always live.
 */
@Composable
internal fun TyreIdsDialog(state: TyreWindowState, actions: TyreIdsActions, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val tpms = state.tpms
    var step by remember { mutableStateOf(TyreStep.VIEW) }
    var draft by remember { mutableStateOf<TyreDraft?>(null) }
    var agreed by remember { mutableStateOf(false) }
    // The last write when «Прописать» was tapped: a different one is the result of that tap.
    var writeFrom by remember { mutableStateOf<TpmsStatus?>(null) }
    val last = tpms.lastWrite
    val ctx = TyreCtx(state, actions, TpmsRepository.idsOf(tpms.lastRead), before = TpmsRepository.idsOf(last))
    val go: (TyreStep, String) -> Unit = { next, why ->
        actions.onStep("step $step -> $next $why")
        step = next
    }
    // The read on P after an incomplete write (READING) keeps the result on screen.
    val result = last?.takeIf { step == TyreStep.RESULT && it !== writeFrom && tpms.phase != TpmsPhase.WRITING }
    // Until the repository's WRITING reaches this frame there is neither a result nor an error: still writing.
    val writing = step == TyreStep.RESULT && result == null && (tpms.phase == TpmsPhase.WRITING || tpms.error == null)
    // While the window is open: after an incomplete write the repository reads the block once on a fresh P.
    LaunchedEffect(state.gear, state.serviceRunning, tpms.phase) { actions.onParkAgain() }

    GrWindow(
        R.drawable.gr_ic_circle_dot, titleText(step, draft, result, tpms.lastWriteComplete, context), onDismiss,
        aside = {
            GrNote(
                when {
                    tpms.phase == TpmsPhase.READING -> stringResource(R.string.tyre_reading)
                    tpms.lastReadAt != null -> stringResource(R.string.tyre_read_at, dtcWhen(context, tpms.lastReadAt))
                    else -> stringResource(R.string.tyre_never_read)
                },
                maxLines = 1,
            )
        },
    ) {
        Row(
            Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = px(BODY_HEIGHT)),
            horizontalArrangement = Arrangement.spacedBy(px(40)),
        ) {
            Column(modifier = Modifier.weight(LEFT_WEIGHT).fillMaxHeight().verticalScroll(rememberScrollState())) {
                LeftSide(ctx, step, draft, result,
                    onSwap = { a, b ->
                        draft?.let { d ->
                            val t = d.target.toMutableList()
                            t[a] = t[b].also { t[b] = t[a] }
                            actions.onStep("drag swap ${WHEEL_KEYS[a]}<->${WHEEL_KEYS[b]} target=${t.joinToString(",") { it ?: "-" }}")
                            draft = d.copy(target = t)
                        }
                    },
                    onHold = { wheel ->
                        draft = TyreDraft(List(TpmsWire.DIDS.size) { null }, null, wheel)
                        go(TyreStep.ONE, "hold wheel=${WHEEL_KEYS[wheel]}")
                    },
                )
            }
            Column(modifier = Modifier.weight(1f - LEFT_WEIGHT).fillMaxHeight()) {
                RightSide(
                    ctx, step, draft, agreed, result, writing,
                    RightCallbacks(
                        onDraft = { draft = it },
                        onGo = go,
                        onAgree = {
                            agreed = it
                            actions.onStep("confirm1 agreed=$it")
                        },
                        onConfirmed = { d ->
                            writeFrom = last
                            go(TyreStep.RESULT, "confirm2 write undo=${d.undo} plan=${planText(ctx.current, d.target)}")
                            if (d.undo) actions.onUndo(ctx.current) else actions.onWrite(d.target, d.set, d.wheel, ctx.current)
                        },
                        onUndo = {
                            val (undoDraft, undoAgreed) = undoStart(ctx.before)
                            draft = undoDraft
                            agreed = undoAgreed
                            go(TyreStep.CONFIRM1, "undo tap agreed=$undoAgreed")
                        },
                        onResetAgree = { agreed = false },
                    ),
                )
            }
        }
    }
}

private fun titleText(
    step: TyreStep,
    draft: TyreDraft?,
    result: TpmsStatus?,
    complete: Boolean,
    context: android.content.Context,
): String = when {
    step == TyreStep.VIEW || draft == null -> context.getString(R.string.tyre_title)
    step == TyreStep.RESULT && result != null -> context.getString(resultTitle(draft, complete))
    draft.undo -> context.getString(R.string.tyre_undo)
    draft.set == TyreSetName.WINTER -> context.getString(R.string.tyre_title_plan_winter)
    draft.set == TyreSetName.SUMMER -> context.getString(R.string.tyre_title_plan_summer)
    else -> context.getString(R.string.tyre_title_one, wheelName(context, draft.wheel ?: 0).lowercase())
}

/** [complete]: the repository's verdict on the result shown (TpmsUiState.lastWriteComplete). */
private fun resultTitle(draft: TyreDraft, complete: Boolean): Int = when {
    !complete -> R.string.tyre_title_not_done
    draft.undo -> R.string.tyre_title_undone
    draft.set == TyreSetName.WINTER -> R.string.tyre_title_done_winter
    draft.set == TyreSetName.SUMMER -> R.string.tyre_title_done_summer
    else -> R.string.tyre_title_done_one
}

// ---- left: the car ----

@Composable
private fun LeftSide(
    ctx: TyreCtx,
    step: TyreStep,
    draft: TyreDraft?,
    result: TpmsStatus?,
    onSwap: (Int, Int) -> Unit,
    onHold: (Int) -> Unit,
) {
    val header = when {
        step == TyreStep.VIEW || draft == null -> R.string.tyre_hd_now
        step == TyreStep.RESULT && result != null -> R.string.tyre_hd_after
        draft.undo -> R.string.tyre_hd_undo
        draft.set == TyreSetName.WINTER -> R.string.tyre_hd_plan_winter
        draft.set == TyreSetName.SUMMER -> R.string.tyre_hd_plan_summer
        else -> R.string.tyre_hd_one
    }
    GrSection(stringResource(header))
    when {
        step == TyreStep.VIEW || draft == null -> ViewCar(ctx, onHold)
        step == TyreStep.RESULT && result != null -> ResultCar(result)
        // Result requested but nothing came back yet (or the start was refused): what was planned.
        else -> PlanCar(ctx, draft, draggable = step == TyreStep.PLAN, single = step == TyreStep.ONE, onSwap = onSwap)
    }
    when {
        step == TyreStep.VIEW && ctx.block == null && ctx.state.tpms.lastRead != null ->
            HintBanner(stringResource(R.string.tyre_hint_hold))
        step == TyreStep.PLAN -> HintBanner(stringResource(R.string.tyre_hint_drag))
        step == TyreStep.RESULT && result != null ->
            GrNote(stringResource(R.string.tyre_after_hint), Modifier.padding(top = px(12)))
        else -> Unit
    }
}

/** «Сейчас в машине»: live pressure and temperature, the ID and the sensor state from the last read. */
@Composable
private fun ViewCar(ctx: TyreCtx, onHold: (Int) -> Unit) {
    val s = ctx.state
    val pressures = listOf(s.tirePressFL, s.tirePressFR, s.tirePressRL, s.tirePressRR)
    val temps = listOf(s.tyreTempFL, s.tyreTempFR, s.tyreTempRL, s.tyreTempRR)
    val deviates = TechPanelVisuals.tyreDeviates(pressures)
    val wheels = TyreWheelStatuses.of(TpmsRepository.slots(s.tpms.lastRead), s.tpms.lastRead?.dtcBefore)
    val canHold = ctx.block == null
    val p = LocalGr.current
    var pressed by remember { mutableStateOf<Int?>(null) }
    val latestHold by rememberUpdatedState(onHold)
    TyreCar(deviates.map { warn -> p.fuel.takeIf { warn } }) { i ->
        val w = wheels[i]
        val warn = deviates[i] || w.heard == false || w.battery == TyreBattery.LOW
        WheelTile(
            when {
                pressed == i -> p.cold
                warn && w.battery != TyreBattery.NOT_REGISTERED -> p.fuel
                else -> null
            },
            modifier = if (!canHold) Modifier else Modifier.pointerInput(i) {
                // Hold 0,6 s: a plain tap does nothing, so the write screen never opens by accident.
                awaitEachGesture {
                    awaitFirstDown()
                    pressed = i
                    var released = false
                    withTimeoutOrNull(HOLD_MS) {
                        waitForUpOrCancellation()
                        released = true
                    }
                    pressed = null
                    if (!released) {
                        latestHold(i)
                        waitForUpOrCancellation()
                    }
                }
            },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(px(16)), verticalAlignment = Alignment.CenterVertically) {
                Text(pressures[i]?.let { stringResource(R.string.tech_value_tyre_pressure, it / KPA_PER_BAR) } ?: DASH, maxLines = 1, style = grStyle(PRESSURE, GrType.W_SMALL, color = if (deviates[i]) p.fuel else p.textPrimary))
                GrNote(temps[i]?.let { stringResource(R.string.tech_value_deg, it) } ?: DASH, maxLines = 1)
            }
            GrBody(w.id?.let(::tyreHex) ?: DASH, color = p.textSecondary, maxLines = 1)
            SensorState(w)
        }
    }
}

/** The target of [draft] on the car: blue = will be written, the rest stays; [draggable] swaps tiles. */
@Composable
private fun PlanCar(ctx: TyreCtx, draft: TyreDraft, draggable: Boolean, single: Boolean, onSwap: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val from = ctx.current
    val shown = draft.target.mapIndexed { i, t -> TyrePlans.normalize(t) ?: from[i]?.let(::tyreHex) }
    val changed = shown.mapIndexed { i, id -> id != null && id != from[i]?.let(::tyreHex) }
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var dragging by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var over by remember { mutableStateOf<Int?>(null) }
    val latestSwap by rememberUpdatedState(onSwap)
    val p = LocalGr.current
    TyreCar(changed.map { write -> p.cold.takeIf { write } }) { i ->
        val lifted = dragging == i
        val status = when {
            single && i != draft.wheel -> R.string.tyre_status_untouched
            changed[i] || (single && i == draft.wheel) -> R.string.tyre_status_will_write
            else -> R.string.tyre_status_in_block
        }
        val blue = status == R.string.tyre_status_will_write
        WheelTile(
            when {
                over == i -> p.electric
                blue -> p.cold
                else -> null
            },
            modifier = Modifier
                .onGloballyPositioned { bounds[i] = it.boundsInParent() }
                .zIndex(if (lifted) 1f else 0f)
                .graphicsLayer {
                    if (lifted) {
                        translationX = offset.x
                        translationY = offset.y
                        alpha = LIFT_ALPHA
                        shadowElevation = px(24).toPx()
                    }
                }
                .then(
                    if (!draggable) Modifier else Modifier.pointerInput(i) {
                        var start: Rect? = null
                        detectDragGestures(
                            onDragStart = {
                                dragging = i
                                offset = Offset.Zero
                                start = bounds[i]
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount
                                val centre = start?.center?.plus(offset)
                                over = centre?.let { c -> bounds.entries.firstOrNull { (j, r) -> j != i && r.contains(c) }?.key }
                            },
                            onDragEnd = {
                                over?.let { latestSwap(i, it) }
                                dragging = null
                                over = null
                                offset = Offset.Zero
                            },
                            onDragCancel = {
                                dragging = null
                                over = null
                                offset = Offset.Zero
                            },
                        )
                    },
                ),
        ) {
            GrNote(wheelName(context, i), maxLines = 1)
            GrBody(shown[i] ?: DASH, maxLines = 1)
            GrNote(stringResource(status), color = if (blue) p.cold else p.caption)
        }
    }
}

/** «Прочитано из блока после записи»: the read-back per wheel and what the write got there. */
@Composable
private fun ResultCar(result: TpmsStatus) {
    val p = LocalGr.current
    val context = LocalContext.current
    TyreCar(TpmsWire.DIDS.map { null }) { i ->
        val did = TpmsWire.DIDS[i]
        val slot = slotOf(result, did)
        val after = TpmsWire.parseSlot(did, slot?.afterUds)
        val text = resultStatusRes(slot?.verdict, after?.heard)
        val tint = when (text) {
            R.string.tyre_status_not_changed, R.string.tyre_status_in_block -> null
            R.string.tyre_status_written -> p.electric
            else -> p.fuel
        }
        WheelTile(tint) {
            GrNote(wheelName(context, i), maxLines = 1)
            GrBody(after?.id?.let(::tyreHex) ?: DASH, maxLines = 1)
            GrNote(stringResource(text), color = tint ?: p.caption)
        }
    }
}

/**
 * The result tile text of a wheel by its [verdict] and whether the block hears the sensor after the
 * write ([heard], null = not read back). UNVERIFIED (the `2E` went out, the read-back did not
 * decide) asks for a read, never says «не записан».
 */
internal fun resultStatusRes(verdict: TpmsVerdict?, heard: Boolean?): Int = when (verdict) {
    null -> R.string.tyre_status_not_changed
    TpmsVerdict.WRITTEN -> if (heard == true) R.string.tyre_status_written else R.string.tyre_status_written_wait
    TpmsVerdict.ALREADY -> R.string.tyre_status_in_block
    TpmsVerdict.UNVERIFIED -> R.string.tyre_status_unverified
    else -> R.string.tyre_status_not_written
}

/**
 * The big car with a tile at each wheel, as the card's TyreTopView: tiles sit at the axle lines and
 * size to their text up to half the width; tall tiles (font 1,3) push the car down or the rear
 * pair lower instead of overlapping.
 */
@Composable
private fun TyreCar(lit: List<Color?>, tile: @Composable (Int) -> Unit) {
    Layout(
        content = {
            WheelCar(lit, TILE_SPACE)
            repeat(TpmsWire.DIDS.size) { tile(it) }
        },
        modifier = Modifier.fillMaxWidth().padding(vertical = px(12)),
    ) { measurables, constraints ->
        val car = measurables[0].measure(Constraints())
        val centre = constraints.maxWidth / 2
        val gap = car.width / 2 + px(TILE_SPACE).roundToPx()
        val tileMax = (centre - gap).coerceAtLeast(0)
        val tiles = measurables.drop(1).map { it.measure(Constraints(maxWidth = tileMax)) }
        val k = car.height / CAR_H
        val frontY = CAR_FRONT_AXLE * k
        val top = maxOf(0f, tiles[0].height / 2f - frontY, tiles[1].height / 2f - frontY)
        val frontBottom = top + frontY + maxOf(tiles[0].height, tiles[1].height) / 2f
        val rearHalf = maxOf(tiles[2].height, tiles[3].height) / 2f
        val rearY = maxOf(CAR_REAR_AXLE * k + top, frontBottom + px(TILE_SPACE).toPx() + rearHalf)
        val height = maxOf(car.height + top, rearY + rearHalf)
        layout(constraints.maxWidth, height.roundToInt()) {
            fun y(axle: Float, h: Int) = (axle - h / 2f).roundToInt()
            car.place(centre - car.width / 2, top.roundToInt())
            tiles[0].place(centre - gap - tiles[0].width, y(frontY + top, tiles[0].height))
            tiles[1].place(centre + gap, y(frontY + top, tiles[1].height))
            tiles[2].place(centre - gap - tiles[2].width, y(rearY, tiles[2].height))
            tiles[3].place(centre + gap, y(rearY, tiles[3].height))
        }
    }
}

/** The dashboard's contour car at its own size, a line [reach] long from each wheel to its tile; [lit] colours a wheel. */
@Composable
private fun WheelCar(lit: List<Color?>, reach: Int) {
    val line = LocalGr.current.track
    Canvas(Modifier.size(px(CAR_W), px(CAR_H))) {
        val u = size.height / CAR_H
        for (y in listOf(CAR_FRONT_AXLE, CAR_REAR_AXLE)) {
            drawLine(line, Offset(0f, y * u), Offset(-reach * u, y * u), 2 * u)
            drawLine(line, Offset(size.width, y * u), Offset(size.width + reach * u, y * u), 2 * u)
        }
        drawCar(lit)
    }
}

/** A wheel's tile: grey while calm, [tint]ed when it needs a look or changes. */
@Composable
private fun WheelTile(tint: Color?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.widthIn(min = px(TILE_MIN_WIDTH)).grTile(tint ?: LocalGr.current.textSecondary, grey = tint == null).padding(horizontal = px(22), vertical = px(14)),
    Arrangement.spacedBy(px(6)), content = content,
)

/** «нет сигнала» when the block does not hear the sensor, else its battery. */
@Composable
private fun SensorState(w: TyreWheelStatus) {
    val p = LocalGr.current
    when {
        w.id == null || (w.heard != false && w.battery == TyreBattery.UNKNOWN) -> Unit
        w.battery == TyreBattery.NOT_REGISTERED -> GrNote(stringResource(R.string.tyre_not_registered))
        w.heard == false -> GrNote(stringResource(R.string.tyre_no_signal), color = p.fuel)
        else -> {
            val low = w.battery == TyreBattery.LOW
            val color = if (low) p.fuel else p.electric
            Row(horizontalArrangement = Arrangement.spacedBy(px(10)), verticalAlignment = Alignment.CenterVertically) {
                GrIcon(R.drawable.gr_ic_battery, GrType.CAPTION, color)
                GrNote(stringResource(if (low) R.string.tyre_battery_low else R.string.tyre_battery_ok), color = color, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HintBanner(text: String) {
    val p = LocalGr.current
    Row(
        Modifier.padding(top = px(12)).fillMaxWidth().grTile(p.cold).padding(horizontal = px(22), vertical = px(16)),
        horizontalArrangement = Arrangement.spacedBy(px(16)), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.TouchApp, contentDescription = null, tint = p.cold, modifier = Modifier.size(px(38)))
        GrBody(text, color = p.cold)
    }
}

// ---- right: sets, plan, confirmations, result ----

private class RightCallbacks(
    val onDraft: (TyreDraft) -> Unit,
    val onGo: (TyreStep, String) -> Unit,
    val onAgree: (Boolean) -> Unit,
    val onConfirmed: (TyreDraft) -> Unit,
    val onUndo: () -> Unit,
    val onResetAgree: () -> Unit,
)

@Composable
private fun ColumnScope.RightSide(
    ctx: TyreCtx,
    step: TyreStep,
    draft: TyreDraft?,
    agreed: Boolean,
    result: TpmsStatus?,
    writing: Boolean,
    cb: RightCallbacks,
) {
    if (step == TyreStep.VIEW || draft == null) {
        SetsView(ctx, cb)
        return
    }
    val p = LocalGr.current
    val plan = ctx.plan(draft)
    val back = if (draft.undo) TyreStep.RESULT else if (draft.wheel != null) TyreStep.ONE else TyreStep.PLAN
    when (step) {
        TyreStep.PLAN -> {
            Scroll {
                GrSection(stringResource(R.string.tyre_hd_changes))
                DiffBox(ctx.current, draft.target, sameText = R.string.tyre_diff_in_block)
                GrNote(stringResource(R.string.tyre_plan_count, (plan as? TyrePlan.Ok)?.entries?.size ?: 0), Modifier.padding(top = px(20)))
                GrNote(stringResource(R.string.tyre_plan_note))
                PlanProblem(plan)
                BlockLine(ctx)
            }
            Buttons(
                TyreButtonSpec(stringResource(R.string.settings_cancel_button)) { cb.onGo(TyreStep.VIEW, "plan cancel") },
                TyreButtonSpec(stringResource(R.string.tyre_next), TyreButtonKind.PRIMARY, plan is TyrePlan.Ok && ctx.block == null) {
                    cb.onResetAgree()
                    cb.onGo(TyreStep.CONFIRM1, "plan next")
                },
            )
        }
        TyreStep.ONE -> OneWheel(ctx, draft, plan, cb)
        TyreStep.CONFIRM1 -> {
            Scroll {
                GrSection(stringResource(R.string.tyre_hd_experimental))
                GrBlock(color = p.fuel) {
                    GrBody(stringResource(R.string.tyre_exp_text))
                    GrNote(stringResource(R.string.tyre_exp_log))
                }
                GrButton(
                    if (agreed) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank, stringResource(R.string.tyre_exp_agree),
                    { cb.onAgree(!agreed) }, Modifier.padding(top = px(GR_GAP)).fillMaxWidth().height(px(GR_BUTTON_H)), on = agreed,
                )
            }
            Buttons(
                TyreButtonSpec(stringResource(R.string.tyre_back)) { cb.onGo(back, "confirm1 back") },
                TyreButtonSpec(stringResource(R.string.tyre_next), TyreButtonKind.PRIMARY, agreed) {
                    cb.onGo(TyreStep.CONFIRM2, "confirm1 next")
                },
            )
        }
        TyreStep.CONFIRM2 -> {
            Scroll {
                GrSection(stringResource(R.string.tyre_hd_check))
                DiffBox(ctx.current, draft.target, sameText = R.string.tyre_status_unchanged)
                PlanProblem(plan)
                BlockLine(ctx)
            }
            Buttons(
                TyreButtonSpec(stringResource(R.string.tyre_back)) {
                    cb.onGo(TyreStep.CONFIRM1, "confirm2 back")
                },
                TyreButtonSpec(stringResource(R.string.tyre_write), TyreButtonKind.PRIMARY, plan is TyrePlan.Ok && ctx.block == null) {
                    cb.onConfirmed(draft)
                },
            )
        }
        TyreStep.RESULT -> ResultSide(ctx, result, writing, cb)
        TyreStep.VIEW -> Unit
    }
}

/** «Комплекты»: the table, «Взять с машины», «Сохранить», then «Прописать» or the reason it is off. */
@Composable
private fun ColumnScope.SetsView(ctx: TyreCtx, cb: RightCallbacks) {
    val sets = ctx.state.tpms.sets
    var winter by remember(sets.winter) { mutableStateOf(sets.winter.ids.map { it.orEmpty() }) }
    var summer by remember(sets.summer) { mutableStateOf(sets.summer.ids.map { it.orEmpty() }) }
    val drafts = mapOf(TyreSetName.WINTER to winter, TyreSetName.SUMMER to summer)
    val bad = drafts.mapValues { (_, cells) -> cells.map { c -> TyrePlans.normalize(c)?.let { TyrePlans.cellError(it) } != null } }
    val dirty = drafts.any { (name, cells) -> cells.indices.any { TyrePlans.normalize(cells[it]) != sets.of(name).ids[it] } }
    val anyBad = bad.values.any { it.any { b -> b } }
    val hasRead = TpmsRepository.idsOf(ctx.state.tpms.lastRead).none { it == null }
    Scroll {
        GrSection(stringResource(R.string.tyre_hd_sets))
        val gap = Arrangement.spacedBy(px(GR_GAP))
        Row(Modifier.padding(bottom = px(8)), gap) {
            GrNote(stringResource(R.string.tyre_col_place), Modifier.width(px(PLACE_WIDTH)), maxLines = 1)
            GrNote(stringResource(R.string.tyre_col_winter), Modifier.weight(1f))
            GrNote(stringResource(R.string.tyre_col_summer), Modifier.weight(1f))
        }
        for (i in TpmsWire.DIDS.indices) {
            Row(Modifier.padding(bottom = px(10)), gap, Alignment.CenterVertically) {
                GrBody(placeShort(i), Modifier.width(px(PLACE_WIDTH)), LocalGr.current.textSecondary)
                IdField(winter[i], bad.getValue(TyreSetName.WINTER)[i], Modifier.weight(1f)) { v ->
                    winter = winter.toMutableList().also { it[i] = v }
                }
                IdField(summer[i], bad.getValue(TyreSetName.SUMMER)[i], Modifier.weight(1f)) { v ->
                    summer = summer.toMutableList().also { it[i] = v }
                }
            }
        }
        if (anyBad) GrNote(stringResource(R.string.tyre_bad_id), color = LocalGr.current.heat)
        Row(Modifier.padding(top = px(10)), gap) {
            for (name in TyreSetName.entries) {
                TyreButton(
                    TyreButtonSpec(
                        stringResource(if (name == TyreSetName.WINTER) R.string.tyre_take_winter else R.string.tyre_take_summer),
                        enabled = hasRead,
                    ) { ctx.actions.onTake(name) },
                    Modifier.weight(1f),
                )
            }
            TyreButton(
                TyreButtonSpec(stringResource(R.string.tyre_save), TyreButtonKind.PRIMARY, dirty && !anyBad) {
                    ctx.actions.onStep("save tap")
                    drafts.forEach { (name, cells) ->
                        cells.indices.filter { TyrePlans.normalize(cells[it]) != sets.of(name).ids[it] }
                            .forEach { ctx.actions.onSave(name, it, cells[it]) }
                    }
                },
                Modifier.weight(1f),
            )
        }
        ctx.state.tpms.error?.let { tpmsErrorString(it, ctx.state.tpms.securityWaitMin) }?.let {
            GrNote(it, Modifier.padding(top = px(20)), LocalGr.current.fuel)
        }
    }
    val block = ctx.block
    when (block) {
        null -> Buttons(
            TyreSetName.entries.map { name ->
                val cells = drafts.getValue(name)
                val usable = cells.any { TyrePlans.normalize(it) != null } && bad.getValue(name).none { it }
                TyreButtonSpec(
                    stringResource(if (name == TyreSetName.WINTER) R.string.tyre_write_winter else R.string.tyre_write_summer),
                    enabled = usable,
                ) {
                    val target = cells.mapIndexed { i, c -> TyrePlans.normalize(c) ?: ctx.current[i]?.let(::tyreHex) }
                    cb.onDraft(TyreDraft(target, name, null))
                    cb.onGo(TyreStep.PLAN, "write $name target=${target.joinToString(",") { it ?: "-" }}")
                }
            },
        )
        TyreWriteBlock.NOT_L3 -> GrBlock(Modifier.padding(top = px(GR_GAP)), LocalGr.current.fuel) {
            GrBody(stringResource(R.string.tyre_not_l3_title), color = LocalGr.current.fuel)
            GrNote(stringResource(R.string.tyre_not_l3_text))
            ProbeAccess(ctx)
        }
        else -> GrNote(stringResource(blockText(block)), Modifier.padding(top = px(GR_GAP)))
    }
}

/**
 * «Проверить доступ» (#461, #465, #474, #481): asks the block once whether it lets the IDs be
 * written, writes nothing; its result, or what it is for until one ran. The gates of the write.
 */
@Composable
private fun ProbeAccess(ctx: TyreCtx) {
    val s = ctx.state
    val tpms = s.tpms
    val probing = tpms.phase == TpmsPhase.PROBING
    val text = when {
        probing -> R.string.tyre_probe_running
        tpms.probe == TpmsProbe.ACCEPTED -> R.string.tyre_probe_accepted
        tpms.probe == TpmsProbe.REJECTED -> R.string.tyre_probe_rejected
        tpms.probe == TpmsProbe.NO_SESSION -> R.string.tyre_probe_no_session
        else -> R.string.tyre_probe_hint
    }
    GrNote(stringResource(text), color = if (tpms.probe == null || probing) LocalGr.current.caption else LocalGr.current.textPrimary)
    Buttons(
        TyreButtonSpec(stringResource(R.string.tyre_probe_button), enabled = s.canProbeTyres) {
            ctx.actions.onStep("probe tap")
            ctx.actions.onProbe()
        },
    )
}

/** «Одно колесо»: the ID in the block now and the new one; then the same two confirmations. */
@Composable
private fun ColumnScope.OneWheel(ctx: TyreCtx, draft: TyreDraft, plan: TyrePlan, cb: RightCallbacks) {
    val context = LocalContext.current
    val p = LocalGr.current
    val wheel = draft.wheel ?: 0
    val input = draft.target[wheel].orEmpty()
    val problem = if (TyrePlans.normalize(input) == null) null else planErrorText(plan)
    Scroll {
        GrSection(wheelName(context, wheel))
        GrBlock {
            Row {
                GrBody(stringResource(R.string.tyre_now_in_block), Modifier.weight(1f), p.textSecondary)
                GrBody(ctx.current[wheel]?.let(::tyreHex) ?: DASH)
            }
        }
        GrSection(stringResource(R.string.tyre_hd_new_id), Modifier.padding(top = px(28)))
        IdField(input, problem != null && problem != R.string.tyre_plan_nothing, Modifier.fillMaxWidth()) { v ->
            cb.onDraft(draft.copy(target = draft.target.toMutableList().also { it[wheel] = v }))
        }
        GrNote(stringResource(problem ?: R.string.tyre_id_help), Modifier.padding(top = px(12)), if (problem != null) p.heat else p.caption)
        BlockLine(ctx)
    }
    Buttons(
        TyreButtonSpec(stringResource(R.string.settings_cancel_button)) { cb.onGo(TyreStep.VIEW, "one cancel") },
        TyreButtonSpec(stringResource(R.string.tyre_next), TyreButtonKind.PRIMARY, plan is TyrePlan.Ok && ctx.block == null) {
            cb.onResetAgree()
            cb.onGo(TyreStep.CONFIRM1, "one next id=$input")
        },
    )
}

/** The write running, then its read-back verdict and «Вернуть как было». */
@Composable
private fun ColumnScope.ResultSide(ctx: TyreCtx, result: TpmsStatus?, writing: Boolean, cb: RightCallbacks) {
    val p = LocalGr.current
    val tpms = ctx.state.tpms
    val errorText = tpms.error?.let { tpmsErrorString(it, tpms.securityWaitMin) }
    Scroll {
        when {
            writing -> {
                GrSection(stringResource(R.string.tyre_hd_writing))
                GrBody(stringResource(R.string.tyre_writing))
                LinearProgressIndicator(color = p.electric, trackColor = p.track, modifier = Modifier.fillMaxWidth().padding(vertical = px(20)))
            }
            result == null -> {
                // The start was refused before anything went to the car.
                GrSection(stringResource(R.string.tyre_hd_not_done))
                GrBody(errorText ?: stringResource(R.string.tyre_err_failed), color = p.fuel)
            }
            tpms.lastWriteComplete -> {
                GrSection(stringResource(R.string.tyre_hd_done))
                GrBlock { GrBody(stringResource(R.string.tyre_done_ok), color = p.electric) }
            }
            else -> {
                // Every ID read back as confirmed, but the job stopped before its end: the stop reason, not «Готово».
                val reached = tpms.lastWriteTargetReached
                GrSection(stringResource(if (reached) R.string.tyre_title_not_done else R.string.tyre_hd_not_done))
                GrBlock(color = p.fuel) {
                    GrBody(stringResource(if (reached) R.string.tyre_done_stopped else R.string.tyre_done_partial), color = p.fuel)
                    errorText?.let { GrNote(it) }
                }
            }
        }
        if (result != null) BlockLine(ctx)
    }
    // Undo from the last read: the write's read-back, or the read on P after an incomplete write.
    val changed = result != null && ctx.before.indices.any { ctx.before[it] != null && ctx.current[it] != null && ctx.before[it] != ctx.current[it] }
    Buttons(
        TyreButtonSpec(stringResource(R.string.tyre_undo), TyreButtonKind.WARN, changed && ctx.block == null) { cb.onUndo() },
        TyreButtonSpec(stringResource(R.string.tyre_close), TyreButtonKind.PRIMARY, ctx.state.tpms.phase != TpmsPhase.WRITING) {
            cb.onGo(TyreStep.VIEW, "result close complete=${result?.let { ctx.state.tpms.lastWriteComplete }}")
        },
    )
}

/** Per wheel «было → станет»; a wheel that keeps its ID shows [sameText]. */
@Composable
private fun DiffBox(from: List<Int?>, target: List<String?>, sameText: Int) {
    val context = LocalContext.current
    val p = LocalGr.current
    GrBlock {
        for (i in TpmsWire.DIDS.indices) {
            val old = from[i]?.let(::tyreHex)
            val new = TyrePlans.normalize(target[i]) ?: old
            Row(verticalAlignment = Alignment.CenterVertically) {
                GrBody(wheelName(context, i), Modifier.weight(DIFF_NAME_WEIGHT), p.textSecondary)
                Row(Modifier.weight(1f - DIFF_NAME_WEIGHT)) {
                    val same = stringResource(sameText)
                    when {
                        new != old -> {
                            GrBody("${old ?: DASH} → ", color = p.caption)
                            GrBody(new ?: DASH, color = p.cold)
                        }
                        sameText == R.string.tyre_diff_in_block -> GrBody("${old ?: DASH} $same", color = p.caption)
                        else -> GrBody(same, color = p.caption)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanProblem(plan: TyrePlan) {
    planErrorText(plan)?.let {
        GrNote(stringResource(it), Modifier.padding(top = px(16)), LocalGr.current.fuel)
    }
}

/** Why the write button is off right now (left the car's P, a scan started, …); nothing when it is on. */
@Composable
private fun BlockLine(ctx: TyreCtx) {
    val block = ctx.block ?: return
    GrNote(
        stringResource(if (block == TyreWriteBlock.NOT_L3) R.string.tyre_not_l3_title else blockText(block)),
        Modifier.padding(top = px(16)), LocalGr.current.fuel,
    )
}

@Composable
private fun IdField(value: String, bad: Boolean, modifier: Modifier, onChange: (String) -> Unit) = GrField(
    value, { onChange(it.uppercase().take(ID_INPUT_MAX)) }, modifier, bad = bad,
    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
)

@Composable
private fun ColumnScope.Scroll(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), content = content)
}

private enum class TyreButtonKind { NEUTRAL, PRIMARY, WARN }

private class TyreButtonSpec(
    val text: String,
    val kind: TyreButtonKind = TyreButtonKind.NEUTRAL,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
private fun Buttons(vararg buttons: TyreButtonSpec) = Buttons(buttons.asList())

@Composable
private fun Buttons(buttons: List<TyreButtonSpec>) {
    Row(Modifier.fillMaxWidth().padding(top = px(20)), Arrangement.spacedBy(px(GR_GAP))) {
        buttons.forEach { TyreButton(it, Modifier.weight(1f)) }
    }
}

@Composable
private fun TyreButton(spec: TyreButtonSpec, modifier: Modifier) = GrOption(
    spec.text, spec.kind != TyreButtonKind.NEUTRAL, spec.onClick, modifier.height(px(GR_BUTTON_H)), spec.enabled,
    if (spec.kind == TyreButtonKind.WARN) LocalGr.current.fuel else LocalGr.current.highlight,
)

// ---- texts and small helpers ----

private fun wheelName(context: android.content.Context, i: Int): String = context.getString(
    when (i) {
        0 -> R.string.tyre_wheel_fl
        1 -> R.string.tyre_wheel_fr
        2 -> R.string.tyre_wheel_rl
        else -> R.string.tyre_wheel_rr
    },
)

@Composable
private fun placeShort(i: Int): String = stringResource(
    when (i) {
        0 -> R.string.tyre_place_fl
        1 -> R.string.tyre_place_fr
        2 -> R.string.tyre_place_rl
        else -> R.string.tyre_place_rr
    },
)

private fun planErrorText(plan: TyrePlan): Int? = when (plan) {
    is TyrePlan.Ok -> null
    TyrePlan.NothingToWrite -> R.string.tyre_plan_nothing
    is TyrePlan.Invalid -> when (plan.error) {
        TyrePlanError.INVALID_HEX, TyrePlanError.INVALID_LENGTH -> R.string.tyre_bad_id
        TyrePlanError.INVALID_VALUE -> R.string.tyre_bad_value
        TyrePlanError.DUPLICATE -> R.string.tyre_duplicate
        TyrePlanError.NOT_READ -> R.string.tyre_why_no_read
    }
}

@Composable
private fun tpmsErrorString(error: TpmsError, waitMin: Int): String =
    if (error == TpmsError.SECURITY_WAIT) stringResource(R.string.tyre_err_security_wait, waitMin) else stringResource(tpmsErrorText(error))

private fun tpmsErrorText(error: TpmsError): Int = when (error) {
    TpmsError.NOT_PARK -> R.string.tyre_why_only_p
    TpmsError.BUSY -> R.string.tyre_why_busy
    TpmsError.STATUS_LOST -> R.string.tyre_err_lost
    TpmsError.NOT_L3 -> R.string.tyre_not_l3_title
    TpmsError.NO_DIAG_SERVICE -> R.string.tech_dtc_no_diag_service
    TpmsError.READ_ONLY_FIRMWARE -> R.string.tech_dtc_read_only_firmware
    else -> R.string.tyre_err_failed
}

private fun blockText(block: TyreWriteBlock): Int = when (block) {
    TyreWriteBlock.READING -> R.string.tyre_reading
    TyreWriteBlock.WRITING -> R.string.tyre_writing
    TyreWriteBlock.NO_READ -> R.string.tyre_why_no_read
    TyreWriteBlock.NOT_L3 -> R.string.tyre_not_l3_text
    TyreWriteBlock.NOT_PARK -> R.string.tyre_why_only_p
    TyreWriteBlock.BUSY -> R.string.tyre_why_busy
}

private fun slotOf(status: TpmsStatus, did: Int) = status.slots.firstOrNull { it.did == did }

/** The daemon leaves unplanned wheels without a verdict, so the planned ones are those with one. */
private fun planText(from: List<Int?>, target: List<String?>): String = TpmsWire.DIDS.indices.joinToString(" ") { i ->
    val old = from[i]?.let(::tyreHex) ?: "-"
    val new = TyrePlans.normalize(target[i]) ?: old
    "${WHEEL_KEYS[i]}=" + if (new == old) "same" else "$old>$new"
}

private const val KPA_PER_BAR = 100.0
private val WHEEL_KEYS = listOf("FL", "FR", "RL", "RR")
private const val BODY_HEIGHT = 940
private const val LEFT_WEIGHT = 0.46f

/** Space between the car's side and a tile. */
private const val TILE_SPACE = 24
private const val TILE_MIN_WIDTH = 280
private const val PLACE_WIDTH = 100
private const val PRESSURE = 38f
private const val DIFF_NAME_WEIGHT = 0.42f
private const val HOLD_MS = 600L
private const val ID_INPUT_MAX = 12
private const val LIFT_ALPHA = 0.85f
