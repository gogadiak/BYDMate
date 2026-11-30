package com.bydmate.app.ui.settings

import android.content.Context
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.bydmate.app.data.backup.AutoBackupPeriod
import com.bydmate.app.data.backup.AutoBackupRunner
import com.bydmate.app.data.backup.AutoBackupScheduler
import com.bydmate.app.data.backup.BackupPart
import com.bydmate.app.data.backup.BackupManager
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.util.applyAppLanguage
import com.bydmate.app.util.AppStrings
import com.bydmate.app.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.bydmate.app.service.BootReceiver
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/** A finished manual save (#238): the file in Download. */
data class SavedBackup(val file: File)

/** A backup picked for restore and the parts its manifest lists (#238). */
data class RestoreChoice(val file: File, val parts: Set<BackupPart>)

/** UI state for the Settings screen. */
data class SettingsUiState(
    val units: String = SettingsRepository.DEFAULT_UNITS,
    val pressureUnit: String = SettingsRepository.DEFAULT_PRESSURE_UNIT,
    val currency: String = SettingsRepository.DEFAULT_CURRENCY,
    val currencySymbol: String = "BYN",
    val appVersion: String = "0.0.0",
    val rangeCalcMethod: String = SettingsRepository.DEFAULT_RANGE_CALC_METHOD,
    val manualRangeTable: List<SettingsRepository.ManualRangePoint> = SettingsRepository.defaultManualRangeTable(),
    val showManualRangeTableDialog: Boolean = false,
    val lastBootInfo: String? = null,
    /** Status of the last config backup/restore operation. Red if starts with error prefix. */
    val configStatus: String? = null,
    /** Backups offered by the restore picker, newest first. Null = picker closed. */
    val restoreCandidates: List<File>? = null,
    /** Non-null = the «Что восстановить» dialog is open. */
    val restoreChoice: RestoreChoice? = null,
    /** A restore runs: save and restore stay disabled until it ends (the app restarts on success). */
    val restoreInProgress: Boolean = false,
    /** Result of the last manual save; non-null = the «Поделиться» dialog is open. */
    val savedBackup: SavedBackup? = null,
    /** Parts the manual save offers checked: the last choice (#238). */
    val manualBackupParts: Set<BackupPart> = BackupPart.DEFAULT,
    // Automatic backup (#237)
    val autoBackupPeriod: AutoBackupPeriod = AutoBackupPeriod.OFF,
    val autoBackupParts: Set<BackupPart> = BackupPart.DEFAULT,
    /** 0 = never ran. */
    val autoBackupLastTs: Long = 0L,
    val autoBackupLastResult: String = "",
    val mapTileSource: String = SettingsRepository.DEFAULT_MAP_TILE_SOURCE,
    /** #190: which map app the navigate action opens — "yandex" (default) or "dgis". */
    val routeNavigator: String = com.bydmate.app.data.automation.RouteNavigatorUris.YANDEX,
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
    val adbVerdict: StateFlow<com.bydmate.app.data.autoservice.AdbVerdict?> = adbVerdictMonitor.verdict
    val adbChecking: StateFlow<Boolean> = adbVerdictMonitor.checking

    fun recheckAdb() = adbVerdictMonitor.recheck("settings")

    fun enableAdbRestore() = adbVerdictMonitor.enableRestoreAndRecheck()

    private val _appLanguage = MutableStateFlow(localePreferences.getLanguage() ?: "ru")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    private val _fontScale = MutableStateFlow(localePreferences.getFontScale())
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    /** MainActivity listens to the same prefs file and re-provides the density on change. */
    fun setFontScale(scale: Float) {
        localePreferences.setFontScale(scale)
        _fontScale.value = scale
    }

    fun setAppLanguage(lang: String) {
        applyAppLanguage(appContext, localePreferences, lang)
        _appLanguage.value = lang
    }

    private val _uiState = MutableStateFlow(SettingsUiState(appVersion = getVersion()))
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private fun getVersion(): String = try {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "?"
    } catch (_: Exception) { "?" }

    init {
        loadSettings()
        observeAutoBackup()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val units = settingsRepository.getString(
                SettingsRepository.KEY_UNITS,
                SettingsRepository.DEFAULT_UNITS
            )
            val pressureUnit = settingsRepository.getString(
                SettingsRepository.KEY_PRESSURE_UNIT,
                SettingsRepository.DEFAULT_PRESSURE_UNIT
            )
            val currency = settingsRepository.getCurrency()
            val rangeCalcMethod = settingsRepository.getRangeCalcMethod()
            val manualRangeTable = settingsRepository.getManualRangeTable()
            val bootInfo = readBootInfo()
            val mapTileSource = settingsRepository.getMapTileSource()
            val routeNavigator = com.bydmate.app.data.automation.RouteNavigatorUris.normalize(
                appContext.getSharedPreferences(
                    com.bydmate.app.data.automation.RouteNavigatorUris.PREFS_NAME, Context.MODE_PRIVATE
                ).getString(com.bydmate.app.data.automation.RouteNavigatorUris.KEY_ROUTE_NAVIGATOR, null))
            _uiState.update {
                it.copy(
                    units = units,
                    pressureUnit = pressureUnit,
                    currency = currency.code,
                    currencySymbol = currency.symbol,
                    rangeCalcMethod = rangeCalcMethod,
                    manualRangeTable = manualRangeTable,
                    lastBootInfo = bootInfo,
                    mapTileSource = mapTileSource,
                    routeNavigator = routeNavigator,
                )
            }
        }
    }

    /** Switch between the learned (auto) and user-edited (manual) range calculators. */
    fun saveRangeCalcMethod(value: String) {
        _uiState.update { it.copy(rangeCalcMethod = value) }
        viewModelScope.launch { settingsRepository.setRangeCalcMethod(value) }
    }

    fun showManualRangeTableDialog() {
        _uiState.update { it.copy(showManualRangeTableDialog = true) }
    }

    fun hideManualRangeTableDialog() {
        _uiState.update { it.copy(showManualRangeTableDialog = false) }
    }

    fun saveManualRangeTable(table: List<SettingsRepository.ManualRangePoint>) {
        _uiState.update { it.copy(manualRangeTable = table, showManualRangeTableDialog = false) }
        viewModelScope.launch { settingsRepository.setManualRangeTable(table) }
    }

    fun resetManualRangeTable() {
        val defaults = SettingsRepository.defaultManualRangeTable()
        _uiState.update { it.copy(manualRangeTable = defaults, showManualRangeTableDialog = false) }
        viewModelScope.launch { settingsRepository.resetManualRangeTable() }
    }

    fun saveUnits(value: String) {
        _uiState.update { it.copy(units = value) }
        viewModelScope.launch {
            settingsRepository.setString(SettingsRepository.KEY_UNITS, value)
        }
    }

    /** Save tyre pressure unit preference (bar or psi). */
    fun savePressureUnit(value: String) {
        _uiState.update { it.copy(pressureUnit = value) }
        viewModelScope.launch {
            settingsRepository.setString(SettingsRepository.KEY_PRESSURE_UNIT, value)
        }
    }

    /** Save currency preference. */
    fun saveCurrency(code: String) {
        val currency = SettingsRepository.CURRENCIES.find { it.code == code }
            ?: SettingsRepository.CURRENCIES.first()
        _uiState.update { it.copy(currency = currency.code, currencySymbol = currency.symbol) }
        viewModelScope.launch {
            settingsRepository.setString(SettingsRepository.KEY_CURRENCY, code)
        }
    }

    private fun readBootInfo(): String? {
        return try {
            val prefs = appContext.getSharedPreferences(BootReceiver.PREFS_NAME, Context.MODE_PRIVATE)
            val ts = prefs.getLong(BootReceiver.KEY_LAST_BOOT_TS, 0L)
            if (ts == 0L) return null
            val method = prefs.getString(BootReceiver.KEY_LAST_BOOT_METHOD, "?") ?: "?"
            val sdf = SimpleDateFormat("dd.MM.yy HH:mm:ss", Locale.US)
            "${sdf.format(Date(ts))} ($method)"
        } catch (_: Exception) { null }
    }

    fun saveMapTileSource(source: String) {
        _uiState.update { it.copy(mapTileSource = source) }
        viewModelScope.launch {
            settingsRepository.setMapTileSource(source)
        }
    }

    fun setRouteNavigator(value: String) {
        val normalized = com.bydmate.app.data.automation.RouteNavigatorUris.normalize(value)
        _uiState.update { it.copy(routeNavigator = normalized) }
        appContext.getSharedPreferences(
            com.bydmate.app.data.automation.RouteNavigatorUris.PREFS_NAME, Context.MODE_PRIVATE
        ).edit()
            .putString(com.bydmate.app.data.automation.RouteNavigatorUris.KEY_ROUTE_NAVIGATOR, normalized)
            .apply()
    }

    fun saveConfiguration(parts: Set<BackupPart>) {
        if (parts.isEmpty()) return
        _uiState.update { it.copy(manualBackupParts = parts) }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(configStatus = appStrings.get(R.string.settings_export_in_progress)) }
            try {
                settingsRepository.setManualBackupParts(parts)
                val file = AutoBackupRunner(backupManager, settingsRepository).saveManual(parts)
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

    /** A file tapped in the picker: reads the parts its manifest lists, then opens «Что восстановить». */
    fun pickRestoreFile(file: File) {
        closeRestorePicker()
        viewModelScope.launch(ioDispatcher) {
            try {
                val parts = backupManager.archiveParts(file)
                _uiState.update { it.copy(restoreChoice = RestoreChoice(file, parts)) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(configStatus = appStrings.get(R.string.settings_error_with_message, e.message ?: "?"))
                }
            }
        }
    }

    fun dismissRestoreChoice() {
        _uiState.update { it.copy(restoreChoice = null) }
    }

    /**
     * Restore [parts] of the app state from a user-picked backup zip.
     * On success the process is immediately restarted so Room re-opens the replaced DB.
     * On failure configStatus is set to the error message.
     */
    fun restoreConfig(file: File, parts: Set<BackupPart>) {
        // One restore at a time: a second one would run over the first one's temp files.
        if (_uiState.value.restoreInProgress) return
        restoreScanJob?.cancel()
        _uiState.update { it.copy(restoreChoice = null, restoreInProgress = true) }
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(configStatus = appStrings.get(R.string.settings_export_in_progress)) }
            try {
                backupManager.restore(file, parts)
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
            val manualParts = settingsRepository.getManualBackupParts()
            _uiState.update { it.copy(manualBackupParts = manualParts) }
            combine(
                settingsRepository.observeAutoBackupPeriod(),
                settingsRepository.observeAutoBackupLastTs(),
                settingsRepository.observeAutoBackupLastResult(),
                settingsRepository.observeAutoBackupParts(),
            ) { period, lastTs, lastResult, parts ->
                { s: SettingsUiState ->
                    s.copy(
                        autoBackupPeriod = period,
                        autoBackupLastTs = lastTs,
                        autoBackupLastResult = lastResult,
                        autoBackupParts = parts,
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

    /** A part chip under the period chips; the last checked part cannot be unchecked. */
    fun toggleAutoBackupPart(part: BackupPart) {
        val parts = _uiState.value.autoBackupParts.let { if (part in it) it - part else it + part }
        if (parts.isEmpty()) return
        _uiState.update { it.copy(autoBackupParts = parts) }
        viewModelScope.launch { settingsRepository.setAutoBackupParts(parts) }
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

