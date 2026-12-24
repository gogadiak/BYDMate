package com.bydmate.app.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.cluster.ClusterEntryPoint
import com.bydmate.app.data.autoservice.AdbRestoreManager
import com.bydmate.app.data.autoservice.AdbRestoreState
import com.bydmate.app.ui.components.AdbVerdictBlock
import com.bydmate.app.ui.components.adbVerdictText
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrToggle
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.px
import dagger.hilt.android.EntryPointAccessors
import java.util.Date

/**
 * ADB restore (firmwares that close port 5555 on every reboot): how ADB is now; a tap opens what the restore does,
 * its switch and, when ADB does not work, what to do about it.
 */
@Composable
internal fun AdbTile(viewModel: SettingsViewModel, modifier: Modifier, adbRestore: AdbRestoreManager = rememberAdbRestore()) {
    val supported = remember { adbRestore.isSupported() }
    var enabled by remember { mutableStateOf(adbRestore.isEnabled() && supported) }
    var open by remember { mutableStateOf(false) }
    val state by adbRestore.state.collectAsStateWithLifecycle()
    val (problem, checking) = viewModel.adb()
    // Settings opened with the restore on, or just switched on: an attempt right away refreshes the state. It runs in
    // the manager's own scope, so leaving the page does not kill the helper's start that follows it.
    LaunchedEffect(enabled) { if (enabled) adbRestore.requestAttempt("settings") }
    val note = when {
        checking -> stringResource(R.string.adb_verdict_checking)
        problem != null -> adbVerdictText(problem)
        else -> adbRestoreText(state.takeIf { enabled || !supported } ?: AdbRestoreState.Disabled)
    }
    GrToggle(Icons.Outlined.Usb, stringResource(R.string.settings_adb_restore_title), note, enabled, { open = true }, modifier)
    if (!open) return
    GrWindow(R.drawable.gr_ic_plug, stringResource(R.string.settings_adb_restore_help_title), { open = false }, QUESTION_W) {
        if (problem != null) AdbVerdictBlock(problem, supported) else GrBody(note)
        GrBody(
            stringResource(R.string.settings_adb_restore_help_body),
            Modifier.weight(1f, fill = false).padding(top = px(20)).heightIn(max = px(HELP_H)).verticalScroll(rememberScrollState()), LocalGr.current.textSecondary,
        )
        Row(Modifier.padding(top = px(24)).height(px(GR_BUTTON_H)), Arrangement.spacedBy(px(GR_GAP))) {
            val button = Modifier.weight(1f).fillMaxHeight()
            GrOption(stringResource(R.string.auto_enum_off), !enabled, {
                enabled = false
                adbRestore.setEnabled(false)
            }, button)
            GrOption(stringResource(R.string.auto_enum_on), enabled, {
                enabled = true
                viewModel.enableAdbRestore()
            }, button, supported)
            GrButton(Icons.Outlined.Refresh, stringResource(R.string.adb_dialog_check), viewModel::recheckAdb, button)
        }
    }
}

private const val HELP_H = 480

@Composable
private fun rememberAdbRestore(): AdbRestoreManager {
    val context = LocalContext.current
    return remember { EntryPointAccessors.fromApplication(context.applicationContext, ClusterEntryPoint::class.java).adbRestoreManager() }
}

@Composable
private fun adbRestoreText(state: AdbRestoreState): String = when (state) {
    AdbRestoreState.Disabled -> stringResource(R.string.auto_enum_off)
    AdbRestoreState.Unsupported -> stringResource(R.string.settings_adb_restore_status_unsupported)
    AdbRestoreState.NotNeeded -> stringResource(R.string.settings_adb_restore_status_not_needed)
    AdbRestoreState.NeedsActivation -> stringResource(R.string.settings_adb_restore_status_needs_activation)
    AdbRestoreState.WaitingWifi -> stringResource(R.string.settings_adb_restore_status_waiting_wifi)
    AdbRestoreState.NeedsDialog -> stringResource(R.string.settings_adb_restore_status_needs_dialog)
    AdbRestoreState.AuthRejected -> stringResource(R.string.settings_adb_restore_status_auth_rejected)
    AdbRestoreState.Connecting -> stringResource(R.string.settings_adb_restore_status_connecting)
    is AdbRestoreState.Restored ->
        stringResource(R.string.settings_adb_restore_status_restored, DateFormat.getTimeFormat(LocalContext.current).format(Date(state.atMs)))
    is AdbRestoreState.Failed -> stringResource(R.string.settings_adb_restore_status_failed, state.reason)
}
