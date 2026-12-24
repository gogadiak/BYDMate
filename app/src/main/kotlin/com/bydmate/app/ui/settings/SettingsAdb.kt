package com.bydmate.app.ui.settings

import com.bydmate.app.cluster.ClusterEntryPoint
import com.bydmate.app.data.autoservice.AdbVerdict
import dagger.hilt.android.EntryPointAccessors
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.skin.TextButton // fork: skin
import com.bydmate.app.ui.skin.Text // fork: skin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.components.AdbVerdictDialog
import com.bydmate.app.ui.components.adbVerdictColor
import com.bydmate.app.ui.components.adbVerdictText
import com.bydmate.app.ui.theme.AccentBlue
import com.bydmate.app.ui.theme.AccentGreen
import com.bydmate.app.ui.theme.CardSurface
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary
import java.util.Date
import com.bydmate.app.data.autoservice.AdbRestoreManager
import com.bydmate.app.data.autoservice.AdbRestoreState

/**
 * ADB restore (firmwares that close port 5555 on every reboot): the switch with its state, the line
 * about a broken ADB and their dialogs. Shown on every car: where the port survives a reboot the
 * state simply says so.
 */
@Composable
internal fun AdbRestoreRow(viewModel: SettingsViewModel, adbRestore: AdbRestoreManager = rememberAdbRestore()) {
    var adbRestoreEnabled by remember { mutableStateOf(adbRestore.isEnabled()) }
    val adbRestoreSupported = remember { adbRestore.isSupported() }
    var adbRestoreHelpOpen by remember { mutableStateOf(false) }
    val adbRestoreState by adbRestore.state.collectAsStateWithLifecycle()
    val adbVerdict by viewModel.adbVerdict.collectAsStateWithLifecycle()
    val adbChecking by viewModel.adbChecking.collectAsStateWithLifecycle()
    // The verdict the dialog was opened for; cleared when the problem goes away.
    var openAdbVerdict by remember { mutableStateOf<AdbVerdict?>(null) }
    LaunchedEffect(adbVerdict) {
        if (adbVerdict == null || adbVerdict == AdbVerdict.OK) openAdbVerdict = null
    }
    // Opening Settings with the feature on refreshes the status line (and picks the port back
    // up if it is down) instead of showing whatever the last trigger left behind. Keyed on the
    // toggle, so switching it on runs an attempt right away. The attempt runs in the manager's
    // own scope, not this composition: leaving the screen used to kill the helper bootstrap that
    // follows a successful restore.
    LaunchedEffect(adbRestoreEnabled) {
        if (adbRestoreEnabled) adbRestore.requestAttempt("settings")
    }
    // Android 10: the switch is off for good, its hint says the restore is not available there.
    SettingToggleRow(
        title = stringResource(R.string.settings_adb_restore_title),
        traceId = "adb_restore",
        description = when {
            !adbRestoreSupported -> stringResource(R.string.settings_adb_restore_status_unsupported)
            else -> adbRestoreStatusText(adbRestoreState) ?: stringResource(R.string.settings_adb_restore_desc)
        },
        checked = adbRestoreEnabled && adbRestoreSupported,
        onCheckedChange = { enabled ->
            adbRestoreEnabled = enabled
            adbRestore.setEnabled(enabled)
        },
        enabled = adbRestoreSupported,
        onHelp = { adbRestoreHelpOpen = true },
    )
    AdbVerdictLine(adbVerdict, adbChecking) { openAdbVerdict = it }
    val dialogVerdict = adbVerdict
    if (openAdbVerdict != null && dialogVerdict != null && dialogVerdict != AdbVerdict.OK) {
        AdbVerdictDialog(
            verdict = dialogVerdict,
            restoreEnabled = adbRestoreEnabled,
            restoreSupported = adbRestoreSupported,
            onCheck = { viewModel.recheckAdb() },
            onEnableRestore = {
                // Keep the toggle above in step with the dialog's switch-on.
                adbRestoreEnabled = true
                viewModel.enableAdbRestore()
            },
            onOpenDiagnostics = null,
            onDismiss = { openAdbVerdict = null },
        )
    }
    if (adbRestoreHelpOpen) {
        AppAlertDialog(
            onDismissRequest = { adbRestoreHelpOpen = false },
            containerColor = CardSurface,
            title = {
                Text(stringResource(R.string.settings_adb_restore_help_title), color = TextPrimary)
            },
            text = {
                Text(
                    stringResource(R.string.settings_adb_restore_help_body),
                    color = TextSecondary, fontSize = 14.sp, lineHeight = 19.sp,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { adbRestoreHelpOpen = false }) {
                    Text(stringResource(R.string.nav_autostart_dialog_button), color = AccentGreen)
                }
            },
        )
    }
}

@Composable
private fun rememberAdbRestore(): AdbRestoreManager {
    val context = LocalContext.current
    return remember {
        EntryPointAccessors.fromApplication(context.applicationContext, ClusterEntryPoint::class.java).adbRestoreManager()
    }
}

/** Said only when ADB does not work; a press opens what to do. */
@Composable
private fun AdbVerdictLine(verdict: AdbVerdict?, checking: Boolean, onOpen: (AdbVerdict) -> Unit) {
    if (checking) {
        Text(
            stringResource(R.string.adb_verdict_checking),
            color = TextSecondary, fontSize = 12.5.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    } else if (verdict != null && verdict != AdbVerdict.OK) {
        val link = stringResource(
            if (verdict == AdbVerdict.NOT_ENABLED) R.string.adb_verdict_link_how
            else R.string.adb_verdict_link_more
        )
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = adbVerdictColor(verdict))) { append(adbVerdictText(verdict)) }
                append(" ")
                withStyle(SpanStyle(color = AccentBlue, fontWeight = FontWeight.SemiBold)) { append(link) }
            },
            fontSize = 12.5.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpen(verdict) }
                .padding(bottom = 8.dp),
        )
    }
}

/** The restore's state, the hint of its row; null while the feature is off. */
@Composable
private fun adbRestoreStatusText(state: AdbRestoreState): String? = when (state) {
    AdbRestoreState.Disabled -> null
    AdbRestoreState.Unsupported -> stringResource(R.string.settings_adb_restore_status_unsupported)
    AdbRestoreState.NotNeeded -> stringResource(R.string.settings_adb_restore_status_not_needed)
    AdbRestoreState.NeedsActivation -> stringResource(R.string.settings_adb_restore_status_needs_activation)
    AdbRestoreState.WaitingWifi -> stringResource(R.string.settings_adb_restore_status_waiting_wifi)
    AdbRestoreState.NeedsDialog -> stringResource(R.string.settings_adb_restore_status_needs_dialog)
    AdbRestoreState.AuthRejected -> stringResource(R.string.settings_adb_restore_status_auth_rejected)
    AdbRestoreState.Connecting -> stringResource(R.string.settings_adb_restore_status_connecting)
    is AdbRestoreState.Restored -> stringResource(
        R.string.settings_adb_restore_status_restored,
        android.text.format.DateFormat.getTimeFormat(LocalContext.current)
            .format(java.util.Date(state.atMs)),
    )
    is AdbRestoreState.Failed -> stringResource(R.string.settings_adb_restore_status_failed, state.reason)
}
