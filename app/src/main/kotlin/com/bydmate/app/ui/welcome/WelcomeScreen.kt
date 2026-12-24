package com.bydmate.app.ui.welcome

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.bydmate.app.R
import com.bydmate.app.data.autoservice.AdbRestoreManager
import com.bydmate.app.ui.components.AdbEnableSteps
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrSection
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import com.bydmate.app.util.APP_LANGUAGES
import com.bydmate.app.util.AutostartScreen

/** The first start: the language, ADB, the start with the car. Two cards a step, «Назад» and «Далее» under them. */
@Composable
fun WelcomeScreen(viewModel: WelcomeViewModel = hiltViewModel(), onComplete: () -> Unit) {
    val state = viewModel.ui()
    LaunchedEffect(state.isComplete) { if (state.isComplete) onComplete() }
    WelcomeStep(state, viewModel)
}

@Composable
internal fun WelcomeStep(state: WelcomeUiState, viewModel: WelcomeViewModel) {
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(px(20))) {
        GrSection("Welcome to BYD Friend!", note = stringResource(R.string.welcome_step_indicator, state.step, WelcomeViewModel.TOTAL_STEPS))
        Row(Modifier.weight(1f), Arrangement.spacedBy(px(20))) {
            val card = Modifier.weight(1f).fillMaxHeight()
            when (state.step) {
                1 -> LanguageCard(state, viewModel, card)
                2 -> {
                    AdbCard(card)
                    AdbCheckCard(state, viewModel, card)
                }
                else -> {
                    AutostartCard(card)
                    DiPlusCard(card)
                }
            }
        }
        val last = state.step == WelcomeViewModel.TOTAL_STEPS
        Row(Modifier.fillMaxWidth().height(px(GR_BUTTON_H)), Arrangement.spacedBy(px(GR_GAP))) {
            val button = Modifier.weight(1f).fillMaxHeight()
            if (state.step > 1) GrOption(stringResource(R.string.welcome_back_button), false, viewModel::prevStep, button, !state.isLoading)
            val next = when {
                state.isLoading -> state.importStatus ?: stringResource(R.string.welcome_loading_default)
                last -> stringResource(R.string.welcome_done_button)
                else -> stringResource(R.string.welcome_next_button)
            }
            // «Далее» stays on: the ADB check is advisory, the user may skip it.
            GrOption(next, true, if (last) viewModel::startBydMate else viewModel::nextStep, button, !state.isLoading)
        }
    }
}

@Composable
private fun WelcomeCard(icon: Int, title: Int, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) =
    BoardCard(icon, stringResource(title), modifier) { Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(20)), content = content) }

@Composable
private fun LanguageCard(state: WelcomeUiState, viewModel: WelcomeViewModel, modifier: Modifier) =
    WelcomeCard(R.drawable.gr_ic_globe, R.string.welcome_language_title, modifier) {
        Row(Modifier.height(px(GR_BUTTON_H)), Arrangement.spacedBy(px(GR_GAP))) {
            APP_LANGUAGES.forEach { (code, label) ->
                GrOption(label, state.language == code, { if (state.language != code) viewModel.setLanguage(code) }, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }

@Composable
private fun AdbCard(modifier: Modifier) = WelcomeCard(R.drawable.gr_ic_plug, R.string.welcome_adb_title, modifier) {
    GrBody(stringResource(R.string.welcome_adb_intro), color = LocalGr.current.textSecondary)
    AdbEnableSteps()
    GrNote(stringResource(R.string.welcome_adb_gives))
}

@Composable
private fun AdbCheckCard(state: WelcomeUiState, viewModel: WelcomeViewModel, modifier: Modifier) =
    WelcomeCard(R.drawable.gr_ic_shield, R.string.welcome_adb_check_title, modifier) {
        val p = LocalGr.current
        when (state.adbCheck) {
            AdbCheck.Ok -> GrBody(stringResource(R.string.welcome_adb_state_ok), color = p.electric)
            AdbCheck.Failed -> GrBody(stringResource(R.string.welcome_adb_state_failed), color = p.heat)
            else -> GrBody(stringResource(R.string.welcome_adb_state_not_checked), color = p.textSecondary)
        }
        if (state.adbCheck == AdbCheck.Ok) {
            GrNote(stringResource(R.string.welcome_adb_ok_hint))
        } else {
            val label = when (state.adbCheck) {
                AdbCheck.Checking -> R.string.welcome_adb_checking
                AdbCheck.Failed -> R.string.welcome_adb_check_again_button
                else -> R.string.welcome_adb_check_button
            }
            GrButton(
                Icons.Outlined.Refresh, stringResource(label), viewModel::checkAdb, Modifier.fillMaxWidth().height(px(GR_BUTTON_H)),
                enabled = state.adbCheck != AdbCheck.Checking,
            )
            GrNote(stringResource(R.string.welcome_adb_check_hint))
        }
        // The restore runs on wireless debugging, which Android 10 does not have: nothing to explain there.
        if (AdbRestoreManager.isSupportedOn(Build.VERSION.SDK_INT)) {
            GrSection(stringResource(R.string.welcome_adb_instruction_title))
            GrNote(stringResource(R.string.settings_adb_restore_help_body))
        }
    }

@Composable
private fun AutostartCard(modifier: Modifier) = WelcomeCard(R.drawable.gr_ic_power, R.string.welcome_autostart_step_title, modifier) {
    val p = LocalGr.current
    val context = LocalContext.current
    GrBody(stringResource(R.string.welcome_autostart_step_description), color = p.textSecondary)
    GrBody(stringResource(R.string.welcome_autostart_instruction_1))
    GrBody(stringResource(R.string.welcome_autostart_instruction_2))
    GrBody(stringResource(R.string.welcome_autostart_instruction_3), color = p.highlight)
    GrNote(stringResource(R.string.welcome_autostart_off_note))
    GrNote(stringResource(R.string.welcome_autostart_apk_update_warning), color = p.fuel)
    GrButton(
        Icons.Outlined.PowerSettingsNew, stringResource(R.string.welcome_autostart_open_settings_button), { AutostartScreen.open(context) },
        Modifier.fillMaxWidth().height(px(GR_BUTTON_H)),
    )
}

/** The other way to start with the car; a tap on the command copies it. */
@Composable
private fun DiPlusCard(modifier: Modifier) = WelcomeCard(R.drawable.gr_ic_route, R.string.welcome_autostart_dilink_section_title, modifier) {
    val context = LocalContext.current
    val copied = stringResource(R.string.welcome_autostart_command_copied_toast)
    GrBody(stringResource(R.string.welcome_autostart_dilink_hint), color = LocalGr.current.textSecondary)
    GrBody(stringResource(R.string.welcome_autostart_dilink_instruction))
    GrBody(
        DIPLUS_COMMAND,
        Modifier.clickable {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("DiLink+ command", DIPLUS_COMMAND))
            Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
        },
        LocalGr.current.highlight,
    )
    GrNote(stringResource(R.string.welcome_autostart_command_explanation))
}

private const val DIPLUS_COMMAND = "打开应用com.bydmate.app"
