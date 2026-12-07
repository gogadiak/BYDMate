package com.bydmate.app.helper.offreport

import android.util.Log
import com.bydmate.app.helper.describeRootCause
import com.bydmate.app.helper.push.FID_PUSH_DEVICE_CLASSES
import com.bydmate.app.helper.push.FID_PUSH_OK
import com.bydmate.app.helper.push.FID_PUSH_SENT
import com.bydmate.app.helper.push.FidPushSink
import com.bydmate.app.helper.push.confirmRegistration
import com.bydmate.app.helper.push.deviceInstance
import com.bydmate.app.helper.push.findListenerMethod
import com.bydmate.app.helper.push.pushListenerFor
import java.lang.reflect.Method
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * The daemon's own power-off listener (fork: what upstream's OffReport keeps after the Telegram
 * report was taken out of Lite). The app is force-stopped within about a second of the power-off,
 * the daemon is not, so «Дворники при выключении» ([OffWiper]) runs here. Once [listen] was called
 * the power fid stays registered for the daemon's lifetime (retried every [REGISTER_RETRY_MS] while
 * it is not live) and the automaton is primed by a direct read, so a daemon started on a running car
 * knows the car is on.
 *
 * Locking: [lock] guards our own fields only, no vendor call runs while it is held (the firmware
 * dispatches events under its listener-map monitor and calls [onPower]).
 */
internal object OffPower {

    private const val TAG = "OffPower"

    /**
     * `BODYWORK_POWER_LEVEL` (0 off, 1 acc, 2 on): (device, fid). The firmware itself takes the car
     * for off on this fid alone. powerState dips to 0 for ~0.6 s when the start button is pressed on a
     * car already on, so it is not a power-off signal.
     */
    val POWER_FIDS = listOf(1001 to 315621418)

    const val REGISTER_RETRY_MS = 30_000L
    private const val FID_PENDING = "pending"

    private val lock = Any()
    private var automaton = PowerOffAutomaton()
    private val registrations = LinkedHashMap<Int, String>()
    private var retryScheduled = false

    /** Direct read of a power fid (autoservice getInt), installed by the daemon; null = unreadable. */
    @Volatile internal var reader: (dev: Int, fid: Int) -> Int? = { _, _ -> null }

    /** Test seams: the daemon uses the vendor listener, real threads and sleeps. */
    internal var registrar: (dev: Int, fid: Int, sink: FidPushSink) -> String = ::registerPowerFid
    internal var sleep: (Long) -> Unit = Thread::sleep

    /** The worker: registration, retries, priming reads and the wiper raise. [delayMs] 0 = now. */
    internal var schedule: (delayMs: Long, task: Runnable) -> Unit = { delayMs, task ->
        worker.schedule(task, delayMs, TimeUnit.MILLISECONDS)
    }

    private val worker: ScheduledExecutorService by lazy {
        Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "offpower-worker").apply { isDaemon = true } }
    }

    private val sink = FidPushSink { fid, intValue, _, _ -> onPower(fid, intValue) }

    /** Ensures the power-fid listener is registered and primed. */
    fun listen() {
        val first = synchronized(lock) {
            val unregistered = registrations.isEmpty()
            if (unregistered) POWER_FIDS.forEach { (_, fid) -> registrations[fid] = FID_PENDING }
            unregistered
        }
        schedule(0L, Runnable { guardedWork { if (first) registerPending() else prime() } })
    }

    /** Vendor binder thread: a power fid moved. Nothing here waits. */
    fun onPower(fid: Int, value: Int) {
        if (POWER_FIDS.none { it.second == fid }) return
        val fired = synchronized(lock) { automaton.onEvent(fid, value) }
        if (fired) {
            Log.i(TAG, "offpower: power off fid=$fid value=$value")
            OffWiper.onPowerOff()
        }
    }

    private fun registerPending() {
        val missing = synchronized(lock) { registrations.filterValues { !isLive(it) }.keys.toList() }
        for ((dev, fid) in POWER_FIDS.filter { it.second in missing }) {
            val outcome = runCatching { registrar(dev, fid, sink) }.getOrElse { describeRootCause(it) }
            val before = synchronized(lock) { registrations.put(fid, outcome) }
            if (before != outcome) Log.i(TAG, "offpower: listen dev=$dev fid=$fid -> $outcome")
        }
        prime()
        val again = synchronized(lock) {
            val need = registrations.values.any { !isLive(it) } && !retryScheduled
            if (need) retryScheduled = true
            need
        }
        if (again) {
            schedule(REGISTER_RETRY_MS, Runnable {
                synchronized(lock) { retryScheduled = false }
                guardedWork { registerPending() }
            })
        }
    }

    /** A read of 0 never unprimes; reads taken before a pushed event are stale and dropped. */
    private fun prime() {
        val generation = synchronized(lock) { automaton.generation }
        val seeds = POWER_FIDS.map { (dev, fid) -> fid to runCatching { reader(dev, fid) }.getOrNull() }
        synchronized(lock) {
            if (automaton.generation == generation) {
                seeds.forEach { (fid, value) -> if (value != null) automaton.seed(fid, value) }
            }
        }
    }

    private fun guardedWork(block: () -> Unit) {
        runCatching(block).onFailure { Log.w(TAG, "offpower: worker failed: ${it.javaClass.simpleName}") }
    }

    private fun isLive(outcome: String): Boolean = outcome == FID_PUSH_OK || outcome == FID_PUSH_SENT

    /** Test seam: a fresh daemon. */
    internal fun resetForTest() {
        synchronized(lock) {
            automaton = PowerOffAutomaton()
            registrations.clear()
            retryScheduled = false
        }
        devices.clear()
    }

    /** Device, listener and register method per device, kept once built; worker thread only. */
    private class DeviceHandle(val device: Any, val listener: Any, val register: Method)
    private val devices = HashMap<Int, DeviceHandle>()

    private fun registerPowerFid(dev: Int, fid: Int, sink: FidPushSink): String {
        val handle = devices[dev] ?: run {
            val className = FID_PUSH_DEVICE_CLASSES[dev] ?: error("no device class")
            val listener = pushListenerFor(dev, sink) ?: error("no listener class")
            val device = deviceInstance(className)
            DeviceHandle(device, listener, findListenerMethod(device, listener, "registerListener", withFeatureIds = true))
                .also { devices[dev] = it }
        }
        handle.register.invoke(handle.device, handle.listener, intArrayOf(fid))
        return confirmRegistration(handle.device, fid)
    }
}
