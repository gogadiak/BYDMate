package com.bydmate.app.ui.widget

import android.content.Context
import android.util.Log
import com.bydmate.app.fork.cells.coolant.CoolantReader
import com.bydmate.app.fork.cells.motors.MotorTemps
import com.bydmate.app.fork.cells.motors.MotorTempsReader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The Leopard 5 readers the widget polls itself (they are read only on the Tech screen otherwise). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetPowertrainEntryPoint {
    fun motorTempsReader(): MotorTempsReader
    fun coolantReader(): CoolantReader
}

/** Motor / inverter and coolant °C for the widget; null = not read (a dash on screen). */
internal data class WidgetPowertrain(val temps: MotorTemps? = null, val coolantC: Int? = null)

/** How often the widget re-reads the temperatures while it is on screen. Temperatures move slowly. */
internal const val POWERTRAIN_POLL_MS = 3_000L

/**
 * Reads motor / inverter and coolant temperatures every [POWERTRAIN_POLL_MS] while [visible] says
 * the widget is shown, and hands each result to [onRead]. Read-only (getInt); runs until cancelled
 * with the widget's scope. A failed read is a null, never a stale or invented value.
 */
@Suppress("TooGenericExceptionCaught") // runs on the widget scope, which has no exception handler
internal suspend fun pollWidgetPowertrain(
    appCtx: Context,
    visible: () -> Boolean,
    onRead: (WidgetPowertrain) -> Unit,
) {
    val ep = try {
        EntryPointAccessors.fromApplication(appCtx, WidgetPowertrainEntryPoint::class.java)
    } catch (e: Exception) {
        Log.w(TAG, "powertrain readers unavailable: ${e.message}")
        return
    }
    val motors = ep.motorTempsReader()
    val coolant = ep.coolantReader()
    while (true) {
        if (visible()) {
            val temps = readOrNull { motors.read() }
            val coolantC = readOrNull { coolant.readC() }
            onRead(WidgetPowertrain(temps, coolantC))
        }
        delay(POWERTRAIN_POLL_MS)
    }
}

@Suppress("TooGenericExceptionCaught")
private suspend fun <T> readOrNull(read: suspend () -> T?): T? = try {
    withContext(Dispatchers.IO) { read() }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(TAG, "powertrain read failed: ${e.message}")
    null
}

private const val TAG = "WidgetPowertrain"
