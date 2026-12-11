package com.bydmate.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.bydmate.app.R
import com.bydmate.app.ui.tech.TyreIdsViewModel
import com.bydmate.app.ui.tech.TyreWindow

/** «Датчики колёс»: opens upstream's tyre-sensor window (IDs, winter and summer sets, writing them). */
@Composable
internal fun TyreSensorsRow(viewModel: TyreIdsViewModel = hiltViewModel()) {
    SettingActionRow(
        title = stringResource(R.string.settings_tyre_sensors_title),
        description = stringResource(R.string.settings_tyre_sensors_desc),
        buttonLabel = stringResource(R.string.settings_tyre_sensors_open),
        onClick = viewModel::open,
    )
    TyreWindow(viewModel)
}

/** «Диагностика» (BYD Friend 2.0.0): opens the window that reads and erases the modules' fault codes. */
@Composable
internal fun DiagnosticsRow(viewModel: com.bydmate.app.ui.tech.DiagnosticsViewModel = hiltViewModel()) {
    SettingActionRow(
        title = stringResource(R.string.settings_diag_title),
        description = stringResource(R.string.settings_diag_desc),
        buttonLabel = stringResource(R.string.settings_diag_open),
        onClick = viewModel::open,
    )
    com.bydmate.app.ui.tech.DiagnosticsWindow(viewModel)
}

/** The temporary «Журнал» (2.0.2): raw values and the last commands, for a photo to the developer. */
@Composable
internal fun CommandJournalRow(viewModel: com.bydmate.app.ui.tech.CommandJournalViewModel = hiltViewModel()) {
    SettingActionRow(
        title = "Журнал (временный)",
        description = "Сырые значения машины и последние команды: дворники, сиденья, обогрев, топливо",
        buttonLabel = stringResource(R.string.settings_diag_open),
        onClick = viewModel::open,
    )
    com.bydmate.app.ui.tech.CommandJournalWindow(viewModel)
}
