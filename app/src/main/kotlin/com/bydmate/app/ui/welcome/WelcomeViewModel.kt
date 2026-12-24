package com.bydmate.app.ui.welcome

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.R
import com.bydmate.app.data.autoservice.AdbOnDeviceClient
import com.bydmate.app.data.local.HistoryImporter
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.data.repository.TripRepository
import com.bydmate.app.service.TrackingService
import com.bydmate.app.util.appLocalizedContext
import com.bydmate.app.util.applyAppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WelcomeUiState(
    val step: Int = 1,
    val language: String = "ru",
    val isLoading: Boolean = false,
    val importStatus: String? = null,
    val isComplete: Boolean = false,
    val adbCheck: AdbCheck = AdbCheck.NotChecked,
)

/** State of the wizard's advisory ADB check. */
enum class AdbCheck { NotChecked, Checking, Failed, Ok }

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val localePreferences: LocalePreferences,
    private val tripRepository: TripRepository,
    private val historyImporter: HistoryImporter,
    private val adbClient: AdbOnDeviceClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WelcomeUiState(language = localePreferences.getLanguage() ?: "ru"))
    val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

    @Composable
    fun ui(): WelcomeUiState = uiState.collectAsStateWithLifecycle().value

    /** Applies the language right away so the following wizard steps render in it. */
    fun setLanguage(lang: String) {
        applyAppLanguage(appContext, localePreferences, lang)
        _uiState.update { it.copy(language = lang) }
    }

    /**
     * One connect to the on-device adbd. No daemon spawn here: the service does that once the
     * wizard ends. May block up to 60 s while DiLink shows its own «Allow debugging» dialog.
     */
    fun checkAdb() {
        if (_uiState.value.adbCheck == AdbCheck.Checking) return
        _uiState.update { it.copy(adbCheck = AdbCheck.Checking) }
        viewModelScope.launch {
            val ok = adbClient.connect().isSuccess
            if (!ok) Log.i(TAG, "ADB check failed: ${adbClient.lastConnectFailure()}")
            _uiState.update { it.copy(adbCheck = if (ok) AdbCheck.Ok else AdbCheck.Failed) }
        }
    }

    fun nextStep() = _uiState.update { it.copy(step = (it.step + 1).coerceAtMost(TOTAL_STEPS)) }
    fun prevStep() = _uiState.update { it.copy(step = (it.step - 1).coerceAtLeast(1)) }

    fun startBydMate() {
        viewModelScope.launch {
            // @ApplicationContext is not localized — resolve status strings via the app-selected language.
            val ctx = appContext.appLocalizedContext()
            _uiState.update { it.copy(isLoading = true, importStatus = ctx.getString(R.string.welcome_saving_settings_status)) }

            // Detect upgrade vs fresh install
            val tripCount = tripRepository.getTripCount()
            val isUpgrade = tripCount > 0

            _uiState.update {
                it.copy(importStatus = if (isUpgrade)
                    ctx.getString(R.string.welcome_updating_data_status)
                else
                    ctx.getString(R.string.welcome_importing_trips_status))
            }

            if (isUpgrade) {
                historyImporter.deduplicateWithExisting()
            }
            historyImporter.runSync()

            // Mark setup complete
            settingsRepository.setSetupCompleted()

            // Start tracking service
            TrackingService.start(appContext, com.bydmate.app.service.AutostartTrace.TRIGGER_WELCOME)

            _uiState.update { it.copy(isLoading = false, isComplete = true) }
        }
    }

    companion object {
        const val TOTAL_STEPS = 3
        private const val TAG = "Welcome"
    }
}
