package com.bydmate.app.cluster

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import java.lang.ref.WeakReference

/**
 * The steering-wheel key that hides and brings back BYDMateLite (owner, 2026-12-01): pressed while
 * the app is in front, it goes to the back and the app under it returns; pressed anywhere else, the
 * app comes to the front. The key is consumed either way. Saved in the cluster prefs, so config
 * backups carry it.
 */
object AppToggleKey {
    private const val TAG = "AppToggleKey"
    const val KEY_CODE = "app_toggle_key"

    @Volatile private var top: WeakReference<Activity>? = null

    /** True while one of the app's activities is resumed. */
    @Volatile var foreground: Boolean = false
        private set

    fun code(prefs: SharedPreferences): Int = prefs.getInt(KEY_CODE, 0)

    fun save(prefs: SharedPreferences, code: Int) {
        prefs.edit().putInt(KEY_CODE, code).apply()
    }

    fun clear(prefs: SharedPreferences) {
        prefs.edit().remove(KEY_CODE).apply()
    }

    /** Every resumed activity: the latest is the one to send back. */
    fun onResumed(activity: Activity) {
        top = WeakReference(activity)
        foreground = true
    }

    /** The app's last resumed activity paused: something else is in front now. */
    fun onBackground() {
        foreground = false
    }

    /** Hides the app when it is in front, else brings it to the front. */
    fun toggle(context: Context) {
        val activity = top?.get()
        runCatching {
            if (foreground && activity != null && !activity.isFinishing) {
                activity.moveTaskToBack(true)
            } else {
                val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(intent)
            }
        }.onFailure { Log.w(TAG, "toggle failed", it) }
    }
}
