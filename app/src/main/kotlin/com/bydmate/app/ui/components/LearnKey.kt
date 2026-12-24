package com.bydmate.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.cluster.SteeringWheelKeyService
import com.bydmate.app.cluster.isFirmwareMediaTrackKey
import com.bydmate.app.cluster.knownButtonNameRes
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull

internal sealed interface LearnUiState {
    data object Waiting : LearnUiState
    data class Rejected(val keyCode: Int) : LearnUiState
    /** Assignable key, but already taken by another feature; [reason] explains which one. */
    data class Occupied(val keyCode: Int, val reason: String) : LearnUiState
    data class Captured(val keyCode: Int, val companions: Set<Int> = emptySet()) : LearnUiState
    data object TimedOut : LearnUiState
}

/** A capture is occupied when its primary code or any companion the same press sent is taken. */
internal fun captureOccupiedReason(keyCode: Int, companions: Set<Int>, occupiedReason: (Int) -> String?): String? =
    occupiedReason(keyCode) ?: companions.firstNotNullOfOrNull(occupiedReason)

/**
 * Learn-the-button dialog. Puts SteeringWheelKeyService into learn mode while open and collects the
 * captured key from its StateFlow (same process). States: Waiting → (Rejected/Occupied loop) →
 * Captured (confirm) / TimedOut. learning always ends on dispose.
 *
 * [occupiedReason] lets a caller veto an otherwise assignable key: a non-null text means "this key
 * already does something else" and is shown while the dialog keeps waiting for another key.
 *
 * [onSaveWithCompanions], when set, replaces [onSave]: the caller also takes the other keycodes the
 * same press sent (shown as "label (304 + 327)"). Without it companions are neither shown nor saved.
 *
 * [onForget]: a key is assigned already and «Сбросить» drops it.
 */
@Composable
internal fun LearnButtonDialog(
    onSave: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    occupiedReason: (Int) -> String? = { null },
    onSaveWithCompanions: ((Int, Set<Int>) -> Unit)? = null,
    onForget: (() -> Unit)? = null,
) {
    var state by remember { mutableStateOf<LearnUiState>(LearnUiState.Waiting) }

    // Clear learn mode AND the captured value on close, so a later reopen can't latch a stale capture.
    DisposableEffect(Unit) { onDispose { SteeringWheelKeyService.learn(false) } }

    // Arm capture, then react ONLY to fresh emissions. The StateFlow replays its current value to a
    // new collector, so we reset it to null first and filterNotNull() drops both that reset and any
    // stale value left from a previous session — reopening therefore always starts at Waiting.
    LaunchedEffect(Unit) {
        SteeringWheelKeyService.learn(true)
        SteeringWheelKeyService.capturedKey
            .filterNotNull()
            .collect { r ->
                val occupied = if (r.assignable) captureOccupiedReason(r.keyCode, r.companions, occupiedReason) else null
                state = when {
                    !r.assignable -> LearnUiState.Rejected(r.keyCode)
                    // The service clears learn mode on capture; re-arm so the next press is caught.
                    occupied != null -> {
                        SteeringWheelKeyService.learnAnother()
                        LearnUiState.Occupied(r.keyCode, occupied)
                    }
                    else -> LearnUiState.Captured(r.keyCode, if (onSaveWithCompanions != null) r.companions else emptySet())
                }
            }
    }

    // Timeout while still waiting/rejected (no assignable capture yet).
    LaunchedEffect(state) {
        if (state.isWaitingForKey()) {
            delay(10_000)
            if (state.isWaitingForKey()) {
                SteeringWheelKeyService.learn(false)
                state = LearnUiState.TimedOut
            }
        }
    }

    // "Again": re-arm. The collector above keeps running (keyed on Unit), so just reset + Waiting.
    val restart = {
        SteeringWheelKeyService.learn(true)
        state = LearnUiState.Waiting
    }

    GrWindow(R.drawable.gr_ic_wheel, stringResource(R.string.learn_button_dialog_title), onDismiss, QUESTION_W) {
        LearnText(state)
        Row(Modifier.padding(top = px(24)).height(px(GR_BUTTON_H)), Arrangement.spacedBy(px(GR_GAP))) {
            val button = Modifier.weight(1f).fillMaxHeight()
            if (onForget != null) GrOption(stringResource(R.string.settings_app_toggle_reset), false, onForget, button)
            val captured = state as? LearnUiState.Captured
            if (captured != null || state is LearnUiState.TimedOut) {
                GrOption(stringResource(R.string.learn_button_again), captured == null, restart, button)
            } else {
                GrOption(stringResource(R.string.learn_button_cancel), false, onDismiss, button)
            }
            if (captured != null) {
                GrOption(stringResource(R.string.learn_button_save), true, {
                    if (onSaveWithCompanions != null) onSaveWithCompanions(captured.keyCode, captured.companions) else onSave(captured.keyCode)
                }, button)
            }
        }
    }
}

@Composable
private fun LearnText(state: LearnUiState) = Column(verticalArrangement = Arrangement.spacedBy(px(10))) {
    when (state) {
        is LearnUiState.Waiting -> Row(horizontalArrangement = Arrangement.spacedBy(px(20)), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(px(40)), LocalGr.current.highlight)
            GrBody(stringResource(R.string.learn_button_waiting))
        }
        is LearnUiState.Rejected -> {
            GrBody(stringResource(R.string.learn_button_rejected))
            GrNote(steeringButtonLabel(state.keyCode))
        }
        is LearnUiState.Occupied -> {
            GrBody(state.reason)
            GrNote("${steeringButtonLabel(state.keyCode)} (${state.keyCode})")
        }
        is LearnUiState.Captured -> {
            GrBody(stringResource(R.string.learn_button_captured), color = LocalGr.current.textSecondary)
            GrBody("${steeringButtonLabel(state.keyCode)} (${(listOf(state.keyCode) + state.companions.sorted()).joinToString(" + ")})")
            if (isFirmwareMediaTrackKey(state.keyCode)) GrNote(stringResource(R.string.learn_button_media_track_hint))
        }
        is LearnUiState.TimedOut -> GrBody(stringResource(R.string.learn_button_timeout))
    }
}

/** True while the dialog is still expecting a key press (nothing accepted yet). */
private fun LearnUiState.isWaitingForKey(): Boolean =
    this is LearnUiState.Waiting || this is LearnUiState.Rejected || this is LearnUiState.Occupied

/** Human label for a steering-wheel keycode: known name, else "Кнопка (код N)". */
@Composable
internal fun steeringButtonLabel(keyCode: Int): String {
    val res = knownButtonNameRes(keyCode)
    return if (res != 0) stringResource(res)
    else stringResource(R.string.steering_button_unknown, keyCode)
}
