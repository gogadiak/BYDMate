package com.bydmate.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.bydmate.app.R
import com.bydmate.app.ui.skin.Text // fork: skin
import com.bydmate.app.ui.theme.TextMuted
import com.bydmate.app.util.AutostartScreen

/** Settings › «Приложение»: the version and its update, the start with the car, the copies, the journal. */
@Composable
internal fun AppSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    SettingCard {
        UpdateRow()
        SettingDivider()
        AutostartRow(state.lastBootInfo)
        SettingDivider()
        AdbRestoreRow(viewModel)
    }
    SettingCard { BackupRows(state, viewModel) }
    SettingCard { CommandJournalRow() }
    BasedOnNotice()
}

/** PolyForm Noncommercial: every copy carries the licensor's Required Notice. */
@Composable
internal fun BasedOnNotice() = Text(stringResource(R.string.settings_based_on), color = TextMuted, fontSize = 12.sp)

/** [lastBoot]: when the app last started with the car; the button opens the system's own list. */
@Composable
internal fun AutostartRow(lastBoot: String?) {
    val context = LocalContext.current
    SettingActionRow(
        title = stringResource(R.string.settings_autostart_title),
        description = if (lastBoot == null) {
            stringResource(R.string.settings_autostart_not_recorded)
        } else {
            stringResource(R.string.settings_autostart_recorded, lastBoot)
        },
        buttonLabel = stringResource(R.string.settings_open),
        onClick = { AutostartScreen.open(context) },
    )
}
