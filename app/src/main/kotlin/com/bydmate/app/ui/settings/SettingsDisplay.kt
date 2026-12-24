package com.bydmate.app.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.cluster.AppToggleKey
import com.bydmate.app.cluster.ClusterEntryPoint
import com.bydmate.app.cluster.ClusterPrefs
import com.bydmate.app.cluster.SteeringWheelKeyService
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import com.bydmate.app.hud.HudController
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.components.LearnButtonDialog
import com.bydmate.app.ui.components.steeringButtonLabel
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GrToggle
import com.bydmate.app.ui.design.TileRow
import dagger.hilt.android.EntryPointAccessors

/** The Navigator's hints on the glass and on the cluster, the track there, and the steering key that hides the app. */
@Composable
internal fun HudCard(modifier: Modifier) {
    val context = LocalContext.current
    val hud = remember { EntryPointAccessors.fromApplication(context.applicationContext, ClusterEntryPoint::class.java).hudController() }
    val status by hud.status.collectAsState()
    var enabled by remember { mutableStateOf(hud.isEnabled()) }
    var cluster by remember { mutableStateOf(hud.isClusterEnabled()) }
    var speedSign by remember { mutableStateOf(hud.isSpeedSignEnabled()) }
    val prefs = remember { context.getSharedPreferences(ClusterPrefs.PREFS_NAME, Context.MODE_PRIVATE) }
    // ClusterMusicBridge reads the flag on every poll, so no restart is needed.
    var track by remember { mutableStateOf(prefs.getBoolean(ClusterPrefs.KEY_CLUSTER_MUSIC_CARD, false)) }
    BoardCard(R.drawable.gr_ic_navigation, stringResource(R.string.settings_section_hud), modifier) {
        HudTiles(
            status.takeIf { enabled }, cluster, speedSign,
            onEnabled = { enabled = it; hud.setEnabled(it) },
            onCluster = { cluster = it; hud.setClusterEnabled(it) },
            onSpeedSign = { speedSign = it; hud.setSpeedSignEnabled(it) },
        )
        TileRow { tile ->
            TrackTile(track, tile) {
                track = it
                prefs.edit().putBoolean(ClusterPrefs.KEY_CLUSTER_MUSIC_CARD, it).apply()
            }
            AppKeyTile(prefs, tile)
        }
    }
}

/** [status] null = switched off. Without a HUD (#301) the hints go to the cluster alone, there is nothing to choose. */
@Composable
internal fun ColumnScope.HudTiles(
    status: HudController.Status?, cluster: Boolean, speedSign: Boolean,
    onEnabled: (Boolean) -> Unit, onCluster: (Boolean) -> Unit, onSpeedSign: (Boolean) -> Unit,
) = TileRow { tile ->
    val choice = status != null && status != HudController.Status.CLUSTER_ONLY
    Switchable(Icons.Outlined.Navigation, R.string.settings_hud_title, stringResource(hudStatusText(status)), status != null, "hud", tile, onChange = onEnabled)
    Switchable(
        Icons.Outlined.Speed, R.string.settings_hud_cluster_title, stringResource(R.string.settings_hud_cluster_desc),
        cluster, "hud_cluster", tile, choice, onCluster,
    )
    Switchable(
        Icons.Outlined.DoNotDisturbOn, R.string.settings_hud_speed_sign_title, stringResource(R.string.settings_hud_speed_sign_desc),
        speedSign, "hud_speed_sign", tile, choice, onSpeedSign,
    )
}

@Composable
internal fun TrackTile(on: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) = Switchable(
    Icons.Outlined.MusicNote, R.string.settings_cluster_music_card_title, stringResource(R.string.settings_cluster_music_card_desc),
    on, "cluster_music_card", modifier, onChange = onChange,
)

/** A setting switched by its own tile; [traceId] names it in the trace (the title is translated and never goes there). */
@Composable
private fun Switchable(
    icon: ImageVector, title: Int, note: String, on: Boolean, traceId: String, modifier: Modifier,
    enabled: Boolean = true, onChange: (Boolean) -> Unit,
) = GrToggle(icon, stringResource(title), note, on, {
    Trace.event(TraceArea.USER, "toggle", "id" to traceId, "on" to !on)
    onChange(!on)
}, modifier, enabled)

private fun hudStatusText(status: HudController.Status?): Int = when (status) {
    null -> R.string.settings_hud_status_off
    HudController.Status.ON -> R.string.settings_hud_status_on
    HudController.Status.UNSUPPORTED -> R.string.settings_hud_status_unsupported
    HudController.Status.BIND_FAILED -> R.string.settings_hud_status_bind_failed
    HudController.Status.CLUSTER_ONLY -> R.string.settings_hud_status_cluster_only
    HudController.Status.OFF, HudController.Status.CONNECTING -> R.string.settings_hud_status_connecting
}

/**
 * «Кнопка руля» (owner, 2026-12-01): learns a steering-wheel key that hides the app when it is in front and brings it
 * back from any other one (AppToggleKey). A tap on an assigned one learns it anew or forgets it.
 */
@Composable
private fun AppKeyTile(prefs: SharedPreferences, modifier: Modifier) {
    var code by remember { mutableIntStateOf(AppToggleKey.code(prefs)) }
    var learning by remember { mutableStateOf(false) }
    val note = when {
        code <= 0 -> stringResource(R.string.settings_app_toggle_desc)
        !SteeringWheelKeyService.isConnected -> stringResource(R.string.settings_app_toggle_a11y_off)
        else -> steeringButtonLabel(code)
    }
    AppKeyTile(note, code > 0, modifier) { learning = true }
    if (!learning) return
    val occupied = stringResource(R.string.settings_app_toggle_occupied)
    LearnButtonDialog(
        onSave = { learned ->
            AppToggleKey.save(prefs, learned)
            code = learned
            Trace.event(TraceArea.USER, "choice", "id" to "app_toggle_key", "code" to learned)
            learning = false
        },
        onDismiss = { learning = false },
        occupiedReason = { learned -> if (TrackingService.steeringKeyAssigned(learned)) occupied else null },
        onForget = if (code <= 0) null else ({
            AppToggleKey.clear(prefs)
            code = 0
            learning = false
        }),
    )
}

@Composable
internal fun AppKeyTile(note: String, assigned: Boolean, modifier: Modifier, onClick: () -> Unit) =
    GrToggle(Icons.Outlined.TouchApp, stringResource(R.string.settings_app_toggle_title), note, assigned, onClick, modifier)
