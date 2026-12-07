package com.bydmate.app.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.util.Log
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.bydmate.app.R
import com.bydmate.app.cluster.ClusterEntryPoint
import com.bydmate.app.diagnostics.SensorSearch
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.home.graphite.TripLog
import com.bydmate.app.ui.skin.Text // fork: skin
import com.bydmate.app.ui.skin.TextButton // fork: skin
import com.bydmate.app.ui.theme.CardSurfaceElevated
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary
import dagger.hilt.android.EntryPointAccessors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * «Поиск датчиков» (owner, 2026-12-01): runs [SensorSearch] and shows the report; it is also saved
 * to Download so it can be sent on.
 */
@Composable
internal fun SensorSearchRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val helper = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, ClusterEntryPoint::class.java).helperClient()
    }
    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf<File?>(null) }
    SettingActionRow(
        title = stringResource(R.string.settings_sensor_search_title),
        description = stringResource(R.string.settings_sensor_search_desc),
        buttonLabel = stringResource(
            if (running) R.string.settings_sensor_search_running else R.string.settings_sensor_search_button,
        ),
        onClick = {
            running = true
            scope.launch {
                val text = SensorSearch.report(context.applicationContext, helper)
                saved = withContext(Dispatchers.IO) { saveReport(text, "sensors") }
                report = text
                running = false
            }
        },
        enabled = !running,
    )
    report?.let { text ->
        AppAlertDialog(
            onDismissRequest = { report = null },
            containerColor = CardSurfaceElevated,
            title = { Text(stringResource(R.string.settings_sensor_search_title), color = TextPrimary) },
            text = {
                SelectionContainer(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text(text, color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = {
                saved?.let { file ->
                    TextButton(onClick = { share(context, file) }) {
                        Text(stringResource(R.string.settings_sensor_search_share))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { report = null }) { Text(stringResource(R.string.settings_sensor_search_close)) }
            },
        )
    }
}

/** Download/BYDFriend-<kind>-<time>.txt, or null when Download cannot be written. */
private fun saveReport(text: String, kind: String): File? = runCatching {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.ROOT).format(Date())
    val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    File(dir, "BYDFriend-$kind-$stamp.txt").apply { writeText(text) }
}.onFailure { Log.w("SensorSearch", "report not saved", it) }.getOrNull()

/**
 * «Журнал поездок» (owner, 2026-12-07): the trip log of the last days (every reading of gear, speed,
 * rpm and the car's kWh / fuel counters, what the trip card made of them) saved to Download, to check
 * the trip card's figures against a real drive. No position, no names.
 */
@Composable
internal fun TripLogExportRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf<File?>(null) }
    var failed by remember { mutableStateOf(false) }
    SettingActionRow(
        title = stringResource(R.string.settings_trip_log_title),
        description = saved?.let { stringResource(R.string.settings_trip_log_saved, it.name) }
            ?: stringResource(if (failed) R.string.settings_trip_log_failed else R.string.settings_trip_log_desc),
        buttonLabel = stringResource(R.string.settings_trip_log_button),
        onClick = {
            running = true
            scope.launch {
                val file = withContext(Dispatchers.IO) {
                    saveReport(TripLog.readLines().joinToString("\n"), "trips")
                }
                saved = file
                failed = file == null
                running = false
            }
        },
        enabled = !running,
        secondButtonLabel = saved?.let { stringResource(R.string.settings_sensor_search_share) },
        onSecondClick = saved?.let { f -> { share(context, f) } },
    )
}

private fun share(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { Log.w("SensorSearch", "share failed", it) }
}
