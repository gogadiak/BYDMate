package com.bydmate.app.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.skin.TextButton // fork: skin
import com.bydmate.app.ui.skin.Text // fork: skin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.bydmate.app.cluster.SteeringWheelKeyService
import com.bydmate.app.cluster.isFirmwareMediaTrackKey
import com.bydmate.app.cluster.readSteeringKeyOwners
import com.bydmate.app.cluster.steeringKeyOwner
import com.bydmate.app.ui.automation.steeringKeyOwnerText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import com.bydmate.app.R
import com.bydmate.app.ui.theme.*

/**
 * Voice and projection learn dialogs: the split key is taken, as in the rule editor; otherwise the
 * earlier filter stage would win and the split key would silently stop working. Only the split
 * owner is checked here, so these dialogs keep accepting what they accepted before.
 */
internal fun splitKeyOccupiedReason(context: Context): (Int) -> String? = { code ->
    val owners = readSteeringKeyOwners(context)
        .copy(voiceEnabled = false, knobEnabled = false, projectionEnabled = false)
    steeringKeyOwner(code, owners)?.let { steeringKeyOwnerText(context, it) }
}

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
 * Captured (confirm) / TimedOut. learnMode is always cleared on dispose.
 *
 * [occupiedReason] lets a caller veto an otherwise assignable key: a non-null text means "this key
 * already does something else" and is shown while the dialog keeps waiting for another key.
 *
 * [onSaveWithCompanions], when set, replaces [onSave]: the caller also takes the other keycodes the
 * same press sent (shown as "label (304 + 327)"). Without it companions are neither shown nor saved.
 */
@Composable
internal fun LearnButtonDialog(
    onSave: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    occupiedReason: (Int) -> String? = { null },
    onSaveWithCompanions: ((Int, Set<Int>) -> Unit)? = null,
) {
    var state by remember { mutableStateOf<LearnUiState>(LearnUiState.Waiting) }

    // Clear learn mode AND the captured value on close, so a later reopen can't latch a stale capture.
    DisposableEffect(Unit) {
        onDispose {
            SteeringWheelKeyService.learnMode = false
            SteeringWheelKeyService.capturedKey.value = null
        }
    }

    // Arm capture, then react ONLY to fresh emissions. The StateFlow replays its current value to a
    // new collector, so we reset it to null first and filterNotNull() drops both that reset and any
    // stale value left from a previous session — reopening therefore always starts at Waiting.
    LaunchedEffect(Unit) {
        SteeringWheelKeyService.capturedKey.value = null
        SteeringWheelKeyService.learnMode = true
        SteeringWheelKeyService.capturedKey
            .filterNotNull()
            .collect { r ->
                val occupied = if (r.assignable) captureOccupiedReason(r.keyCode, r.companions, occupiedReason) else null
                state = when {
                    !r.assignable -> LearnUiState.Rejected(r.keyCode)
                    // The service clears learn mode on capture; re-arm so the next press is caught.
                    occupied != null -> {
                        SteeringWheelKeyService.learnMode = true
                        LearnUiState.Occupied(r.keyCode, occupied)
                    }
                    else -> {
                        SteeringWheelKeyService.learnMode = false
                        LearnUiState.Captured(
                            r.keyCode, if (onSaveWithCompanions != null) r.companions else emptySet())
                    }
                }
            }
    }

    // Timeout while still waiting/rejected (no assignable capture yet).
    LaunchedEffect(state) {
        if (state.isWaitingForKey()) {
            delay(10_000)
            if (state.isWaitingForKey()) {
                SteeringWheelKeyService.learnMode = false
                state = LearnUiState.TimedOut
            }
        }
    }

    // "Again": re-arm. The collector above keeps running (keyed on Unit), so just reset + Waiting.
    val restart = {
        SteeringWheelKeyService.capturedKey.value = null
        SteeringWheelKeyService.learnMode = true
        state = LearnUiState.Waiting
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.learn_button_dialog_title)) },
        text = {
            when (val s = state) {
                is LearnUiState.Waiting -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AccentGreen)
                    Text(stringResource(R.string.learn_button_waiting))
                }
                is LearnUiState.Rejected -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.learn_button_rejected))
                    Text(steeringButtonLabel(s.keyCode), color = TextSecondary, fontSize = 12.sp)
                }
                is LearnUiState.Occupied -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.reason)
                    Text(
                        "${steeringButtonLabel(s.keyCode)} (${s.keyCode})",
                        color = TextSecondary, fontSize = 12.sp,
                    )
                }
                is LearnUiState.Captured -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.learn_button_captured))
                    Text(
                        "${steeringButtonLabel(s.keyCode)} " +
                            "(${(listOf(s.keyCode) + s.companions.sorted()).joinToString(" + ")})",
                        color = TextPrimary, fontWeight = FontWeight.Medium,
                    )
                    if (isFirmwareMediaTrackKey(s.keyCode)) {
                        Text(
                            stringResource(R.string.learn_button_media_track_hint),
                            color = TextSecondary, fontSize = 12.sp,
                        )
                    }
                }
                is LearnUiState.TimedOut -> Text(stringResource(R.string.learn_button_timeout))
            }
        },
        confirmButton = {
            when (val s = state) {
                is LearnUiState.Captured -> TextButton(onClick = {
                    if (onSaveWithCompanions != null) onSaveWithCompanions(s.keyCode, s.companions)
                    else onSave(s.keyCode)
                }) {
                    Text(stringResource(R.string.learn_button_save))
                }
                is LearnUiState.TimedOut -> TextButton(onClick = restart) {
                    Text(stringResource(R.string.learn_button_again))
                }
                else -> {}
            }
        },
        dismissButton = {
            when (state) {
                is LearnUiState.Captured -> TextButton(onClick = restart) {
                    Text(stringResource(R.string.learn_button_again))
                }
                else -> TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.learn_button_cancel))
                }
            }
        },
    )
}

/** True while the dialog is still expecting a key press (nothing accepted yet). */
private fun LearnUiState.isWaitingForKey(): Boolean =
    this is LearnUiState.Waiting || this is LearnUiState.Rejected || this is LearnUiState.Occupied
