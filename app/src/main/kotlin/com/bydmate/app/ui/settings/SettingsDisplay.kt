package com.bydmate.app.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.Context
import com.bydmate.app.cluster.ClusterEntryPoint
import com.bydmate.app.cluster.ClusterPrefs
import dagger.hilt.android.EntryPointAccessors
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.bydmate.app.ui.skin.RoundedCornerShape // fork: skin
import com.bydmate.app.ui.skin.Card // fork: skin
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.theme.*
import com.bydmate.app.hud.HudController

@Composable
internal fun DisplaySection() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(ClusterPrefs.PREFS_NAME, Context.MODE_PRIVATE)
    }
    val entryPoint = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, ClusterEntryPoint::class.java)
    }

    SectionHeader(text = stringResource(R.string.settings_section_display_title))
    // HUD navigation output (factory head-up display via the SOME/IP bus); HudController is a
    // @Singleton behind ClusterEntryPoint.
    val hudController = remember { entryPoint.hudController() }
    var hudEnabled by remember { mutableStateOf(hudController.isEnabled()) }
    var hudSpeedSign by remember { mutableStateOf(hudController.isSpeedSignEnabled()) }
    var hudMode by remember { mutableStateOf(hudController.mode()) }
    val hudStatus by hudController.status.collectAsState()

    SettingCollapsibleCard(
        title = stringResource(R.string.settings_display_card_hud_title),
        subtitle = stringResource(
            R.string.settings_display_card_hud_sub,
            stringResource(
                if (hudEnabled) R.string.settings_display_state_on
                else R.string.settings_display_state_off
            ),
        ),
        checked = hudEnabled,
        onCheckedChange = {
            hudEnabled = it
            hudController.setEnabled(it)
        },
    ) {
        if (hudEnabled) {
            // No gateway (#301): the hints go to the cluster card, the glass settings do not apply.
            if (hudStatus != HudController.Status.CLUSTER_ONLY) {
                SettingToggleRow(
                    title = stringResource(R.string.settings_hud_speed_sign_title),
                    traceId = "hud_speed_sign",
                    description = stringResource(R.string.settings_hud_speed_sign_desc),
                    checked = hudSpeedSign,
                    onCheckedChange = {
                        hudSpeedSign = it
                        hudController.setSpeedSignEnabled(it)
                    },
                )
                SettingDivider()
                // «Способ вывода на стекло» (#266): way 1 (default) never raises the car's navigation
                // status, ways 2 and 3 do and add their channels (HudWayChannels).
                val hudWays = listOf(HudController.MODE_GLASS_ONLY, HudController.MODE_NAVI_STATUS, HudController.MODE_LMCN)
                SettingChipRow(
                    title = stringResource(R.string.settings_hud_mode_title),
                    options = listOf(
                        stringResource(R.string.settings_hud_mode_1),
                        stringResource(R.string.settings_hud_mode_2),
                        stringResource(R.string.settings_hud_mode_3),
                    ),
                    selectedIndex = hudWays.indexOf(hudMode).coerceAtLeast(0),
                    onSelect = { idx ->
                        val mode = hudWays[idx]
                        if (mode != hudMode) {
                            Trace.event(TraceArea.USER, "choice", "id" to "hud_mode", "mode" to mode)
                            hudMode = mode
                            hudController.setMode(mode)
                        }
                    },
                )
                SettingHint(text = stringResource(R.string.settings_hud_mode_pick_hint))
                SettingHint(text = stringResource(R.string.settings_hud_mode_1_desc))
                SettingHint(text = stringResource(R.string.settings_hud_mode_2_desc))
                HudTrialHint(
                    text = stringResource(R.string.settings_hud_mode_3_desc),
                    tag = stringResource(R.string.settings_hud_mode_trial),
                )
                SettingDivider()
            }
            SettingStatusRow(
                title = when (hudStatus) {
                    HudController.Status.ON -> stringResource(R.string.settings_hud_status_on)
                    HudController.Status.UNSUPPORTED -> stringResource(R.string.settings_hud_status_unsupported)
                    HudController.Status.BIND_FAILED -> stringResource(R.string.settings_hud_status_bind_failed)
                    HudController.Status.CLUSTER_ONLY -> stringResource(R.string.settings_hud_status_cluster_only)
                    else -> stringResource(R.string.settings_hud_status_connecting)
                },
                ok = hudStatus == HudController.Status.ON || hudStatus == HudController.Status.CLUSTER_ONLY,
            )
        }
        if (hudStatus != HudController.Status.CLUSTER_ONLY) {
            SettingHint(text = stringResource(R.string.settings_hud_hint))
        }
        // Outside the switch: the check is meant to run with HUD output turned off too.
        SettingDivider()
        HudCheckRow(onWayChosen = { hudMode = it })
        HudCustomIconsSwitch() // fork: custom HUD icons switch
    }

    // Instrument music card: mirrors Yandex music, which the stock controller leaves blank.
    // ClusterMusicBridge reads the flag on every poll, so no restart is needed.
    var clusterMusicCard by remember {
        mutableStateOf(prefs.getBoolean(ClusterPrefs.KEY_CLUSTER_MUSIC_CARD, false))
    }
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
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
        }
    }
}

/** App label for the cluster picker row; falls back to the package name when not installed/resolvable. */
internal fun resolveAppLabel(context: Context, pkg: String): String =
    try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }

/** Human label for a steering-wheel keycode: known name, else "Кнопка (код N)". */
@Composable
internal fun steeringButtonLabel(keyCode: Int): String {
    val res = com.bydmate.app.cluster.knownButtonNameRes(keyCode)
    return if (res != 0) stringResource(res)
    else stringResource(R.string.steering_button_unknown, keyCode)
}
