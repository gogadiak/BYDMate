package com.bydmate.app.ui.settings

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.R
import com.bydmate.app.data.autoservice.AdbVerdict
import com.bydmate.app.data.backup.AutoBackupPeriod
import com.bydmate.app.data.backup.AutoBackupRunner
import com.bydmate.app.data.backup.AutoBackupScheduler
import com.bydmate.app.data.backup.BackupManager
import com.bydmate.app.data.backup.BackupPart
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.service.BootReceiver
import com.bydmate.app.util.AppStrings
import com.bydmate.app.util.applyAppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** A finished manual save (#238): the file in Download. */
data class SavedBackup(val file: File)

/** UI state for the Settings screen. */
data class SettingsUiState(
    val appVersion: String = "0.0.0",
    val lastBootInfo: String? = null,
    /** Status of the last config backup/restore operation. Red if starts with error prefix. */
    val configStatus: String? = null,
    /** Backups offered by the restore picker, newest first. Null = picker closed. */
    val restoreCandidates: List<File>? = null,
    /** The backup picked for restore; non-null = its confirmation is open. */
    val restoreChoice: File? = null,
    /** A restore runs: save and restore stay disabled until it ends (the app restarts on success). */
    val restoreInProgress: Boolean = false,
    /** Result of the last manual save; non-null = the «Поделиться» dialog is open. */
    val savedBackup: SavedBackup? = null,
    // Automatic backup (#237)
    val autoBackupPeriod: AutoBackupPeriod = AutoBackupPeriod.OFF,
    /** 0 = never ran. */
    val autoBackupLastTs: Long = 0L,
    val autoBackupLastResult: String = "",
)

@HiltViewModel
class SettingsViewModel @Inject @Suppress("LongParameterList") constructor( // Hilt-injected dependencies
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val localePreferences: LocalePreferences,
    private val backupManager: BackupManager,
    private val adbVerdictMonitor: com.bydmate.app.data.autoservice.AdbVerdictMonitor,
    private val autoBackupScheduler: AutoBackupScheduler,
    private val appStrings: AppStrings,
) : ViewModel() {

    /** ADB control-channel verdict for the line under the ADB-restore toggle. */
    /** What is wrong with ADB (null: nothing, or not known yet) and whether a check runs. */
    @Composable
    internal fun adb(): Pair<AdbVerdict?, Boolean> =
        adbVerdictMonitor.verdict.collectAsStateWithLifecycle().value.takeIf { it != AdbVerdict.OK } to adbVerdictMonitor.checking.collectAsStateWithLifecycle().value

    fun recheckAdb() = adbVerdictMonitor.recheck("settings")

    fun enableAdbRestore() = adbVerdictMonitor.enableRestoreAndRecheck()

    private val _appLanguage = MutableStateFlow(localePreferences.getLanguage() ?: "ru")

    @Composable
    internal fun language(): String = _appLanguage.collectAsStateWithLifecycle().value

    fun setAppLanguage(lang: String) {
        applyAppLanguage(appContext, localePreferences, lang)
        _appLanguage.value = lang
    }

    private val _uiState = MutableStateFlow(SettingsUiState(appVersion = getVersion()))
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** The state as the board reads it, live. */
    @Composable
    fun ui(): SettingsUiState = uiState.collectAsStateWithLifecycle().value

    private fun getVersion(): String = try {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "?"
    } catch (_: Exception) { "?" }

    init {
        _uiState.update { it.copy(lastBootInfo = readBootInfo()) }
        observeAutoBackup()
    }

    private fun readBootInfo(): String? {
        return try {
            val prefs = appContext.getSharedPreferences(BootReceiver.PREFS_NAME, Context.MODE_PRIVATE)
            val ts = prefs.getLong(BootReceiver.KEY_LAST_BOOT_TS, 0L)
            if (ts == 0L) return null
            SimpleDateFormat("d MMM HH:mm", appContext.resources.configuration.locales[0]).format(Date(ts))
        } catch (_: Exception) { null }
    }

    fun saveConfiguration() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(configStatus = appStrings.get(R.string.settings_export_in_progress)) }
            try {
                val file = AutoBackupRunner(backupManager, settingsRepository).saveManual()
                // The «Поделиться» dialog shows the saved file instead of the status line.
                _uiState.update { it.copy(configStatus = null, savedBackup = SavedBackup(file)) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(configStatus = appStrings.get(R.string.settings_error_with_message, e.message ?: "?"))
                }
            }
        }
    }

    /** Export zips found in the public Download folder, newest first. */
    /** Lists the backups off the main thread (a scan of the whole Download folder), then opens the picker. */
    // Scan behind the picker: repeated taps don't start a second one, and a closed picker
    // must not be reopened by a late result.
    private var restoreScanJob: Job? = null

    // Test seam: tests swap it for a test dispatcher so the restore scan runs on virtual time.
    internal var ioDispatcher: CoroutineDispatcher = Dispatchers.IO

    fun openRestorePicker() {
        if (restoreScanJob?.isActive == true) return
        restoreScanJob = viewModelScope.launch(ioDispatcher) {
            val files = backupManager.listBackups()
            ensureActive()
            _uiState.update { it.copy(restoreCandidates = files) }
        }
    }

    fun closeRestorePicker() {
        restoreScanJob?.cancel()
        _uiState.update { it.copy(restoreCandidates = null) }
    }

    /** A file tapped in the picker: asks before the current data is replaced. */
    fun pickRestoreFile(file: File) {
        closeRestorePicker()
        _uiState.update { it.copy(restoreChoice = file) }
    }

    fun dismissRestoreChoice() {
        _uiState.update { it.copy(restoreChoice = null) }
    }

    /**
     * Restore the app state from a user-picked backup zip: the parts it carries of [BackupPart.DEFAULT].
     * On success the process is immediately restarted so Room re-opens the replaced DB.
     * On failure configStatus is set to the error message.
     */
    fun restoreConfig(file: File) {
        // One restore at a time: a second one would run over the first one's temp files.
        if (_uiState.value.restoreInProgress) return
        restoreScanJob?.cancel()
        _uiState.update { it.copy(restoreChoice = null, restoreInProgress = true) }
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(configStatus = appStrings.get(R.string.settings_export_in_progress)) }
            try {
                backupManager.restore(file, BackupPart.DEFAULT)
                restartApp()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(configStatus = appStrings.get(R.string.settings_error_with_message, e.message ?: "?"))
                }
            } finally {
                _uiState.update { it.copy(restoreInProgress = false) }
            }
        }
    }

    /** «Поделиться» in the dialog after a manual export (#237). */
    fun shareExportedBackup() {
        val file = _uiState.value.savedBackup?.file ?: return
        _uiState.update { it.copy(savedBackup = null) }
        try {
            shareFile(file, "application/zip")
        } catch (e: Exception) {
            _uiState.update {
                it.copy(configStatus = appStrings.get(R.string.settings_error_with_message, e.message ?: "?"))
            }
        }
    }

    fun dismissExportedBackup() {
        _uiState.update { it.copy(savedBackup = null) }
    }

    /** Standard ACTION_SEND share sheet for a file in Download (or the app's external files). */
    private fun shareFile(file: File, mime: String) {
        val uri = FileProvider.getUriForFile(
            appContext, "${appContext.packageName}.fileprovider", file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(chooser)
    }

    // -------------------------------------------------------------------------
    // Automatic backup (#237)
    // -------------------------------------------------------------------------

    /** Mirrors period and last run live so the status follows the worker. */
    private fun observeAutoBackup() {
        viewModelScope.launch {
            combine(
                settingsRepository.observeAutoBackupPeriod(),
                settingsRepository.observeAutoBackupLastTs(),
                settingsRepository.observeAutoBackupLastResult(),
            ) { period, lastTs, lastResult ->
                { s: SettingsUiState ->
                    s.copy(
                        autoBackupPeriod = period,
                        autoBackupLastTs = lastTs,
                        autoBackupLastResult = lastResult,
                    )
                }
            }.collect { apply -> _uiState.update(apply) }
        }
    }

    fun setAutoBackupPeriod(period: AutoBackupPeriod) {
        _uiState.update { it.copy(autoBackupPeriod = period) }
        if (period == AutoBackupPeriod.OFF) autoBackupScheduler.cancelScheduled(appContext)
        viewModelScope.launch { settingsRepository.setAutoBackupPeriod(period) }
    }

    /**
     * Relaunch the app from scratch so Room re-opens the freshly restored DB file.
     * FLAG_ACTIVITY_CLEAR_TASK terminates all existing activities before the new launch.
     */
    private fun restartApp() {
        val intent = appContext.packageManager
            .getLaunchIntentForPackage(appContext.packageName)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        if (intent != null) {
            appContext.startActivity(intent)
        }
        Runtime.getRuntime().exit(0)
    }
}

/** Localized text for the stored auto backup result key (see [AutoBackupRunner] RESULT_*). */
internal fun autoBackupResultText(context: Context, key: String): String = when (key) {
    AutoBackupRunner.RESULT_EXPORT_ERROR -> context.getString(R.string.settings_auto_backup_result_export_error)
    // Older runs also stored «sent» / «send_error:…» from the removed Telegram upload: the file was saved.
    else -> context.getString(R.string.settings_auto_backup_result_local_only)
}

