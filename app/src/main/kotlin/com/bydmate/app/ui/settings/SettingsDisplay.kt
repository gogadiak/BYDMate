package com.bydmate.app.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import com.bydmate.app.cluster.AppToggleKey
import com.bydmate.app.cluster.SteeringWheelKeyService
import com.bydmate.app.service.TrackingService
import com.bydmate.app.cluster.ClusterEntryPoint
import com.bydmate.app.cluster.ClusterPrefs
import dagger.hilt.android.EntryPointAccessors
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.theme.*
import com.bydmate.app.hud.HudController

/** Settings › «HUD и приборка». */
@Composable
internal fun DisplaySection() {
    val context = LocalContext.current
    HudCard(
        remember {
            EntryPointAccessors.fromApplication(context.applicationContext, ClusterEntryPoint::class.java).hudController()
        },
    )
    ClusterCard()
}

/** The track on the cluster and the steering key that hides the app. */
@Composable
internal fun ClusterCard() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(ClusterPrefs.PREFS_NAME, Context.MODE_PRIVATE) }
    // Instrument music card: mirrors Yandex music, which the stock controller leaves blank.
    // ClusterMusicBridge reads the flag on every poll, so no restart is needed.
    var clusterMusicCard by remember {
        mutableStateOf(prefs.getBoolean(ClusterPrefs.KEY_CLUSTER_MUSIC_CARD, false))
    }
    SettingCard {
        SettingToggleRow(
            title = stringResource(R.string.settings_cluster_music_card_title),
            traceId = "cluster_music_card",
            description = stringResource(R.string.settings_cluster_music_card_desc),
            checked = clusterMusicCard,
            onCheckedChange = {
                clusterMusicCard = it
                prefs.edit().putBoolean(ClusterPrefs.KEY_CLUSTER_MUSIC_CARD, it).apply()
            },
        )
        SettingDivider()
        AppToggleKeyRow(prefs)
    }
}

/** The Navigator's hints on the glass and, if switched on, on the instrument cluster. */
@Composable
private fun HudCard(hud: HudController) {
    var enabled by remember { mutableStateOf(hud.isEnabled()) }
    var cluster by remember { mutableStateOf(hud.isClusterEnabled()) }
    var speedSign by remember { mutableStateOf(hud.isSpeedSignEnabled()) }
    val status by hud.status.collectAsState()
    HudCardContent(
        status = status.takeIf { enabled },
        cluster = cluster,
        speedSign = speedSign,
        onEnabled = { enabled = it; hud.setEnabled(it) },
        onCluster = { cluster = it; hud.setClusterEnabled(it) },
        onSpeedSign = { speedSign = it; hud.setSpeedSignEnabled(it) },
    )
}

/** [status] null = switched off: only the main row is left. */
@Composable
internal fun HudCardContent(
    status: HudController.Status?,
    cluster: Boolean,
    speedSign: Boolean,
    onEnabled: (Boolean) -> Unit,
    onCluster: (Boolean) -> Unit,
    onSpeedSign: (Boolean) -> Unit,
) {
    SettingCard {
        SettingToggleRow(
            title = stringResource(R.string.settings_hud_title),
            description = stringResource(hudStatusText(status)),
            checked = status != null,
            onCheckedChange = onEnabled,
            traceId = "hud",
        )
        // No gateway (#301): the hints go to the cluster card alone, there is nothing to choose.
        if (status == null || status == HudController.Status.CLUSTER_ONLY) return@SettingCard
        SettingDivider()
        SettingToggleRow(
            title = stringResource(R.string.settings_hud_cluster_title),
            description = stringResource(R.string.settings_hud_cluster_desc),
            checked = cluster,
            onCheckedChange = onCluster,
            traceId = "hud_cluster",
        )
        SettingDivider()
        SettingToggleRow(
            title = stringResource(R.string.settings_hud_speed_sign_title),
            description = stringResource(R.string.settings_hud_speed_sign_desc),
            checked = speedSign,
            onCheckedChange = onSpeedSign,
            traceId = "hud_speed_sign",
        )
    }
}

private fun hudStatusText(status: HudController.Status?): Int = when (status) {
    null -> R.string.settings_hud_status_off
    HudController.Status.ON -> R.string.settings_hud_status_on
    HudController.Status.UNSUPPORTED -> R.string.settings_hud_status_unsupported
    HudController.Status.BIND_FAILED -> R.string.settings_hud_status_bind_failed
    HudController.Status.CLUSTER_ONLY -> R.string.settings_hud_status_cluster_only
    HudController.Status.OFF, HudController.Status.CONNECTING -> R.string.settings_hud_status_connecting
}

/**
 * «Кнопка руля: свернуть / развернуть» (owner, 2026-12-01): learns a steering-wheel key that hides
 * BYDMateLite when it is in front and brings it back from any other app (AppToggleKey).
 */
@Composable
private fun AppToggleKeyRow(prefs: SharedPreferences) {
    var code by remember { mutableIntStateOf(AppToggleKey.code(prefs)) }
    var learning by remember { mutableStateOf(false) }
    val occupied = stringResource(R.string.settings_app_toggle_occupied)
    val reset: () -> Unit = {
        AppToggleKey.clear(prefs)
        code = 0
    }
    SettingActionRow(
        title = stringResource(R.string.settings_app_toggle_title),
        description = when {
            code <= 0 -> stringResource(R.string.settings_app_toggle_desc)
            !SteeringWheelKeyService.isConnected -> stringResource(R.string.settings_app_toggle_a11y_off)
            else -> stringResource(R.string.settings_app_toggle_assigned, "${steeringButtonLabel(code)} ($code)")
        },
        buttonLabel = stringResource(
            if (code > 0) R.string.settings_app_toggle_change else R.string.settings_app_toggle_assign,
        ),
        onClick = { learning = true },
        secondButtonLabel = if (code > 0) stringResource(R.string.settings_app_toggle_reset) else null,
        onSecondClick = reset.takeIf { code > 0 },
    )
    if (learning) {
        LearnButtonDialog(
            onSave = { learned ->
                AppToggleKey.save(prefs, learned)
                code = learned
                Trace.event(TraceArea.USER, "choice", "id" to "app_toggle_key", "code" to learned)
                learning = false
            },
            onDismiss = { learning = false },
            occupiedReason = { learned -> if (TrackingService.steeringKeyAssigned(learned)) occupied else null },
        )
    }
}

/** Human label for a steering-wheel keycode: known name, else "Кнопка (код N)". */
@Composable
internal fun steeringButtonLabel(keyCode: Int): String {
    val res = com.bydmate.app.cluster.knownButtonNameRes(keyCode)
    return if (res != 0) stringResource(res)
    else stringResource(R.string.steering_button_unknown, keyCode)
}
