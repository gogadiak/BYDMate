package com.bydmate.app.ui.settings

import com.bydmate.app.data.backup.AutoBackupPeriod
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.skin.TextButton // fork: skin
import com.bydmate.app.ui.skin.Text // fork: skin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.theme.AccentOrange
import com.bydmate.app.ui.theme.CardSurfaceElevated
import com.bydmate.app.ui.theme.SocRed
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** «Копия данных»: save and restore on one row, the automatic copy on the next, and their dialogs. */
@Composable
internal fun BackupRows(state: SettingsUiState, viewModel: SettingsViewModel) {
    SettingActionRow(
        title = stringResource(R.string.settings_backup_title),
        description = state.configStatus ?: stringResource(R.string.settings_backup_desc),
        buttonLabel = stringResource(R.string.settings_backup_save),
        onClick = viewModel::saveConfiguration,
        enabled = !state.restoreInProgress,
        secondButtonLabel = stringResource(R.string.settings_backup_restore),
        onSecondClick = viewModel::openRestorePicker,
    )
    SettingDivider()
    val periods = AutoBackupPeriod.entries
    SettingChipRow(
        title = stringResource(R.string.settings_auto_backup_title),
        description = lastAutoBackup(state),
        options = periods.map { stringResource(it.label()) },
        selectedIndex = periods.indexOf(state.autoBackupPeriod),
        onSelect = { viewModel.setAutoBackupPeriod(periods[it]) },
    )
    BackupDialogs(state, viewModel)
}

private fun AutoBackupPeriod.label(): Int = when (this) {
    AutoBackupPeriod.OFF -> R.string.settings_auto_backup_off
    AutoBackupPeriod.DAILY -> R.string.settings_auto_backup_daily
    AutoBackupPeriod.WEEKLY -> R.string.settings_auto_backup_weekly
    AutoBackupPeriod.MONTHLY -> R.string.settings_auto_backup_monthly
}

@Composable
private fun lastAutoBackup(state: SettingsUiState): String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    return when {
        state.autoBackupLastTs > 0L -> stringResource(
            R.string.settings_auto_backup_last,
            SimpleDateFormat("d MMM HH:mm", locale).format(Date(state.autoBackupLastTs)),
            autoBackupResultText(context, state.autoBackupLastResult),
        )
        // A first run that failed to export has no timestamp but does have a reason.
        state.autoBackupLastResult.isNotEmpty() -> autoBackupResultText(context, state.autoBackupLastResult)
        else -> stringResource(R.string.settings_auto_backup_never)
    }
}

@Composable
private fun BackupDialogs(state: SettingsUiState, viewModel: SettingsViewModel) {
    // Own picker over Download/ instead of SAF: on some firmwares ACTION_OPEN_DOCUMENT hands
    // back a URI without a read grant (#223). Non-null restoreCandidates = picker open.
    state.restoreCandidates?.let { files ->
        AppAlertDialog(
            onDismissRequest = { viewModel.closeRestorePicker() },
            title = {
                Text(
                    stringResource(R.string.settings_config_restore_pick_title),
                    color = TextPrimary,
                )
            },
            text = {
                if (files.isEmpty()) {
                    Text(
                        stringResource(R.string.settings_config_restore_pick_empty),
                        color = TextSecondary,
                    )
                } else {
                    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(files) { file ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.pickRestoreFile(file) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(file.name, color = TextPrimary, fontSize = 13.sp, maxLines = 1)
                                Text(
                                    dateFormat.format(Date(file.lastModified())),
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.closeRestorePicker() }) {
                    Text(
                        stringResource(R.string.settings_config_restore_confirm_cancel),
                        color = TextSecondary,
                    )
                }
            },
            containerColor = CardSurfaceElevated,
        )
    }

    state.restoreChoice?.let { file ->
        AppAlertDialog(
            onDismissRequest = { viewModel.dismissRestoreChoice() },
            containerColor = CardSurfaceElevated,
            title = { Text(file.name, color = TextPrimary) },
            text = { Text(stringResource(R.string.settings_config_restore_warning), color = AccentOrange, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { viewModel.restoreConfig(file) }, enabled = !state.restoreInProgress) {
                    Text(stringResource(R.string.settings_config_restore_confirm_ok), color = SocRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRestoreChoice() }) {
                    Text(stringResource(R.string.settings_config_restore_confirm_cancel), color = TextSecondary)
                }
            },
        )
    }

    // After a manual save: the file and the system share sheet (#237, #238).
    state.savedBackup?.let { saved ->
        SavedBackupDialog(
            saved = saved,
            onShare = { viewModel.shareExportedBackup() },
            onDismiss = { viewModel.dismissExportedBackup() },
        )
    }
}

/** «Сохранено»: file name and size, «Поделиться» and «Закрыть». */
@Composable
private fun SavedBackupDialog(saved: SavedBackup, onShare: () -> Unit, onDismiss: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val sizeMb = remember(saved.file, locale) {
        String.format(locale, "%.1f", saved.file.length() / (1024.0 * 1024.0))
    }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceElevated,
        title = { Text(stringResource(R.string.settings_config_saved_title), color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.settings_config_saved_file, saved.file.name, sizeMb), color = TextPrimary)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_backup_close), color = PrimaryColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onShare) {
                Text(stringResource(R.string.settings_backup_share), color = TextSecondary)
            }
        },
    )
}
