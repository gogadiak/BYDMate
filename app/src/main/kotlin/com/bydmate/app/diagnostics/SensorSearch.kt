package com.bydmate.app.diagnostics

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.bydmate.app.data.nativestack.FidCatalog
import com.bydmate.app.data.nativestack.FidResolver
import com.bydmate.app.data.vehicle.BatchReadItem
import com.bydmate.app.data.vehicle.DumpFidsResult
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.helper.HelperBinderProtocol
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * «Поиск датчиков» (owner, 2026-12-01): what this car and head unit can tell beyond what the app
 * reads today. Lists the firmware's own temperature-like parameters (looking for the transmission
 * temperature) with the raw value each answers now, then the head unit's own sensors with one
 * reading of the compass and the barometer. Read-only: getInt through the daemon, no writes.
 */
object SensorSearch {
    private const val TX_GET_INT = 5
    private const val MAX_SYMBOLS = 400
    private const val SENSOR_WAIT_MS = 2_000L

    /** Names worth a look: temperatures, oil, the gearbox and the clutch, height and heading. */
    private val WANTED = Regex("TEMP|OIL|GEARBOX|TRANSM|CLUTCH|DCT|ALTI|COMPASS|HEADING|BAROM", RegexOption.IGNORE_CASE)

    /** The report as plain text, one finding per line. */
    suspend fun report(context: Context, helper: HelperClient): String = buildString {
        appendLine("BYDMate sensor search")
        appendLine("model: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")
        appendLine()
        appendLine("--- firmware parameters ---")
        firmwareLines(helper).forEach { appendLine(it) }
        appendLine()
        appendLine("--- head unit sensors ---")
        sensorLines(context).forEach { appendLine(it) }
    }

    private suspend fun firmwareLines(helper: HelperClient): List<String> {
        val dump = when (val r = helper.dumpFids()) {
            is DumpFidsResult.Success -> r.dump
            DumpFidsResult.BinderAbsent -> return listOf("daemon unreachable")
            is DumpFidsResult.ReadError -> return listOf("dump failed: ${r.detail}")
        }
        val catalog = FidCatalog.parse(dump)
        if (catalog.symbols.isEmpty()) return listOf("no nested symbols in the dump (${dump.lineSequence().count()} lines)")
        val wanted = catalog.symbols.filterKeys { WANTED.containsMatchIn(it.substringAfter('.')) }
            .toSortedMap().entries.take(MAX_SYMBOLS)
        val lines = mutableListOf("${wanted.size} of ${catalog.symbols.size} symbols match")
        val readable = wanted.mapNotNull { (symbol, fid) ->
            val device = FidResolver.PREFIX_DEVICE[symbol.substringBefore('.')]?.let { catalog.deviceOf(it) }
            if (device == null) {
                lines += "$symbol  fid=${hex(fid)}  (no device)"
                null
            } else {
                Triple(symbol, device, fid)
            }
        }
        for (chunk in readable.chunked(HelperBinderProtocol.MAX_BATCH_ITEMS)) {
            val reply = helper.readBatch(chunk.map { (_, dev, fid) -> BatchReadItem(TX_GET_INT, dev, fid) })
            chunk.forEachIndexed { i, (symbol, dev, fid) ->
                val answer = reply?.getOrNull(i)
                val value = when {
                    answer == null -> "no answer"
                    answer.first == 0 -> answer.second.toString()
                    else -> "status ${answer.first}"
                }
                lines += "$symbol = $value  (dev $dev, fid ${hex(fid)})"
            }
        }
        return lines
    }

    private suspend fun sensorLines(context: Context): List<String> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return listOf("no sensor service")
        val all = sm.getSensorList(Sensor.TYPE_ALL)
        val lines = mutableListOf("${all.size} sensors")
        all.forEach { lines += "${it.type} ${it.stringType}: ${it.name} (${it.vendor})" }
        sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let { s ->
            val v = readOnce(sm, s)
            lines += "magnetometer: " + (v?.joinToString(" ") { fmt(it) }?.let { "$it µT" } ?: "no reading")
        } ?: run { lines += "magnetometer: absent" }
        sm.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let { s ->
            val v = readOnce(sm, s)?.firstOrNull()
            lines += if (v == null) {
                "barometer: no reading"
            } else {
                "barometer: ${fmt(v)} hPa ≈ ${fmt(SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, v))} m"
            }
        } ?: run { lines += "barometer: absent" }
        return lines
    }

    /** One event of [sensor], or null when none arrives within [SENSOR_WAIT_MS]. */
    private suspend fun readOnce(sm: SensorManager, sensor: Sensor): FloatArray? = withTimeoutOrNull(SENSOR_WAIT_MS) {
        suspendCancellableCoroutine { cont ->
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    sm.unregisterListener(this)
                    if (cont.isActive) cont.resume(event.values.copyOf())
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, Handler(Looper.getMainLooper()))
            cont.invokeOnCancellation { sm.unregisterListener(listener) }
        }
    }

    private fun hex(v: Int) = "0x" + Integer.toHexString(v).uppercase(Locale.ROOT)

    private fun fmt(v: Float) = String.format(Locale.ROOT, "%.1f", v)
}
