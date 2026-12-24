package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.data.backup.AutoBackupPeriod
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.FileTile
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrQuestion
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.TileRow
import com.bydmate.app.ui.design.px
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

/** «Копия данных»: save and restore, the automatic copy's period, how the last one went, and their windows. */
@Composable
internal fun BackupCard(state: SettingsUiState, viewModel: SettingsViewModel, modifier: Modifier) {
    BackupTiles(state, modifier, viewModel::saveConfiguration, viewModel::openRestorePicker, viewModel::setAutoBackupPeriod)
    // Own picker over Download/ instead of SAF: on some firmwares ACTION_OPEN_DOCUMENT hands
    // back a URI without a read grant (#223). Non-null restoreCandidates = picker open.
    state.restoreCandidates?.let { RestorePicker(it, viewModel::pickRestoreFile, viewModel::closeRestorePicker) }
    state.restoreChoice?.let { file ->
        GrQuestion(
            BACKUP_ICON, file.name, Icons.Outlined.Restore, stringResource(R.string.settings_config_restore_confirm_ok),
            { viewModel.restoreConfig(file) }, viewModel::dismissRestoreChoice, !state.restoreInProgress, danger = true,
        ) { GrBody(stringResource(R.string.settings_config_restore_warning), color = LocalGr.current.fuel) }
    }
    // After a manual save: the file and the system share sheet (#237, #238).
    state.savedBackup?.let { saved ->
        val locale = LocalConfiguration.current.locales[0]
        val mb = String.format(locale, "%.1f", saved.file.length() / BYTES_IN_MB)
        GrQuestion(
            BACKUP_ICON, stringResource(R.string.settings_config_saved_title), Icons.Outlined.Share, stringResource(R.string.settings_backup_share),
            viewModel::shareExportedBackup, viewModel::dismissExportedBackup,
        ) { GrBody(stringResource(R.string.settings_config_saved_file, saved.file.name, mb)) }
    }
}

private val BACKUP_ICON = R.drawable.gr_ic_shield
private const val BYTES_IN_MB = 1024.0 * 1024.0

@Composable
internal fun BackupTiles(state: SettingsUiState, modifier: Modifier, onSave: () -> Unit, onRestore: () -> Unit, onPeriod: (AutoBackupPeriod) -> Unit) =
    BoardCard(BACKUP_ICON, stringResource(R.string.settings_backup_title), modifier, state.configStatus ?: lastAutoBackup(state)) {
        TileRow { tile ->
            GrButton(Icons.Outlined.Save, stringResource(R.string.settings_backup_save), onSave, tile, !state.restoreInProgress)
            GrButton(Icons.Outlined.Restore, stringResource(R.string.settings_backup_restore), onRestore, tile, !state.restoreInProgress)
        }
        TileRow { tile ->
            AutoBackupPeriod.entries.forEach { GrOption(stringResource(it.label()), it == state.autoBackupPeriod, { onPeriod(it) }, tile) }
        }
    }

private fun AutoBackupPeriod.label(): Int = when (this) {
    AutoBackupPeriod.OFF -> R.string.settings_auto_backup_off
    AutoBackupPeriod.DAILY -> R.string.settings_auto_backup_daily
    AutoBackupPeriod.WEEKLY -> R.string.settings_auto_backup_weekly
    AutoBackupPeriod.MONTHLY -> R.string.settings_auto_backup_monthly
}

@Composable
private fun lastAutoBackup(state: SettingsUiState): String {
    val result = autoBackupResultText(LocalContext.current, state.autoBackupLastResult)
    return when {
        state.autoBackupLastTs > 0L -> {
            val at = SimpleDateFormat("d MMM HH:mm", LocalConfiguration.current.locales[0]).format(Date(state.autoBackupLastTs))
            stringResource(R.string.settings_auto_backup_last, at, result)
        }
        // A first run that failed to export has no timestamp but does have a reason.
        state.autoBackupLastResult.isNotEmpty() -> result
        else -> ""
    }
}

@Composable
private fun RestorePicker(files: List<File>, onPick: (File) -> Unit, onDismiss: () -> Unit) =
    GrWindow(BACKUP_ICON, stringResource(R.string.settings_config_restore_pick_title), onDismiss, QUESTION_W) {
        if (files.isEmpty()) GrBody(stringResource(R.string.settings_config_restore_pick_empty), color = LocalGr.current.textSecondary)
        Column(Modifier.heightIn(max = px(LIST_H)).verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(GR_GAP))) {
            files.forEach { FileTile(it) { onPick(it) } }
        }
    }

private const val LIST_H = 800
