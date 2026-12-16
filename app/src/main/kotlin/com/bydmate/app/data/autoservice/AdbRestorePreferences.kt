package com.bydmate.app.data.autoservice

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings

/**
 * Our last `adb_wifi_enabled=1` write: on which network, when on the monotonic clock
 * (`elapsedRealtime`, which no NTP or GPS correction moves), and in which boot.
 */
data class WriteMark(val network: String?, val atMs: Long, val boot: Int) {

    /** Still our write's window: the same boot and [nowMs] less than [windowMs] after it. */
    fun isRecent(nowMs: Long, boot: Int, windowMs: Long): Boolean = this.boot == boot && nowMs - atMs in 0 until windowMs
}

/** `Settings.Global.BOOT_COUNT`, or [AdbRestorePreferencesImpl.UNKNOWN_BOOT] when it cannot be read. */
fun readBootCount(context: Context): Int = runCatching {
    Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
}.getOrDefault(AdbRestorePreferencesImpl.UNKNOWN_BOOT)

/**
 * Persistent state of the ADB restore feature: the user's toggle plus the record of the
 * last `adb_wifi_enabled` write. The write record is persisted (not kept in memory) because
 * the service is restarted far more often than the 10 minute cooldown it guards — without
 * it every restart would pop another system dialog on a network the user has not approved.
 */
interface AdbRestorePreferences {
    fun isEnabled(): Boolean
    fun setEnabled(enabled: Boolean)

    /** Our last enable-write, null if there was none. */
    fun lastWrite(): WriteMark?

    /** Records [mark]; null forgets the last write. */
    fun recordWrite(mark: WriteMark?)
}

/** SharedPreferences-backed production implementation, file "adb_restore". */
class AdbRestorePreferencesImpl(context: Context) : AdbRestorePreferences {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // fork (gogadiak): on by default, so ADB comes back after every reboot without a trip to Settings.
    override fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    override fun lastWrite(): WriteMark? {
        if (!prefs.contains(KEY_LAST_WRITE_AT)) return null
        return WriteMark(
            prefs.getString(KEY_LAST_WRITE_NETWORK, null),
            prefs.getLong(KEY_LAST_WRITE_AT, 0L),
            prefs.getInt(KEY_LAST_WRITE_BOOT, UNKNOWN_BOOT),
        )
    }

    override fun recordWrite(mark: WriteMark?) {
        val edit = prefs.edit().remove(KEY_OLD_WRITE_AT)
        if (mark == null) {
            WRITE_KEYS.forEach(edit::remove)
        } else {
            edit.putString(KEY_LAST_WRITE_NETWORK, mark.network)
                .putLong(KEY_LAST_WRITE_AT, mark.atMs)
                .putInt(KEY_LAST_WRITE_BOOT, mark.boot)
        }
        edit.apply()
    }

    companion object {
        const val PREFS_NAME = "adb_restore"
        const val KEY_ENABLED = "adb_restore_enabled"
        const val KEY_LAST_WRITE_NETWORK = "last_write_network"

        /** The write's monotonic time; a new key, so a wall-clock stamp from before 2.0.9 is never read as one. */
        const val KEY_LAST_WRITE_AT = "last_write_mono"
        const val KEY_LAST_WRITE_BOOT = "last_write_boot"
        private const val KEY_OLD_WRITE_AT = "last_write_at"

        /** The record of our last write: this head unit's alone, never carried by a backup. */
        val WRITE_KEYS = setOf(KEY_LAST_WRITE_NETWORK, KEY_LAST_WRITE_AT, KEY_LAST_WRITE_BOOT, KEY_OLD_WRITE_AT)

        /** `Settings.Global.BOOT_COUNT` could not be read. */
        const val UNKNOWN_BOOT = -1
    }
}
