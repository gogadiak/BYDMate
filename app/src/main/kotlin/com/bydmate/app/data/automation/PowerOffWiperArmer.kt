package com.bydmate.app.data.automation

import android.util.Log
import com.bydmate.app.data.vehicle.HelperClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App side of «Дворники при выключении» (fork: the wiper part of upstream's PowerOffArmer, without
 * the Telegram report Lite does not have). While the service runs, every [REFRESH_MS] the engine's
 * verdict ([PowerOffWiperRule.wanted]) is sent to the daemon when it changed, and an arm again every
 * [REARM_MS], since the daemon spends an arm on each power-off and a restarted daemon has none. The
 * first tick always sends, so an earlier process's arm is cleared. A failed send is retried on the
 * next tick.
 */
@Singleton
class PowerOffWiperArmer @Inject constructor(
    private val helper: HelperClient,
    private val wiper: PowerOffWiperRule,
) {
    companion object {
        private const val TAG = "OffWiper"
        const val REFRESH_MS = 10_000L
        const val REARM_MS = 60_000L
    }

    /** Test seam. */
    internal var clock: () -> Long = System::currentTimeMillis

    private var armed: Boolean? = null
    private var lastArmAt = 0L
    private var failLogged = false

    /** The arming loop, for the service's lifetime. */
    suspend fun run() {
        while (true) {
            tick()
            delay(REFRESH_MS)
        }
    }

    /** One pass; public for the tests. */
    @Suppress("TooGenericExceptionCaught") // a failure costs this tick only; the loop goes on
    suspend fun tick() {
        try {
            refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "offwiper tick failed: ${e.javaClass.simpleName}")
        }
    }

    private suspend fun refresh() {
        val want = wiper.wanted
        val now = clock()
        if (want == armed && (!want || now - lastArmAt < REARM_MS)) return
        if (helper.offWiperArm(want)) {
            val changed = armed != want
            armed = want
            lastArmAt = now
            failLogged = false
            if (changed) Log.i(TAG, "offwiper ${if (want) "arm" else "disarm"} rc=ok")
        } else {
            armed = null
            if (!failLogged) {
                failLogged = true
                Log.w(TAG, "offwiper ${if (want) "arm" else "disarm"} rc=not_confirmed, retrying every tick")
            }
        }
    }
}
