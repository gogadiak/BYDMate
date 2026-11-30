package com.bydmate.app.ui.navigation

import android.content.Context

/** The app version whose post-install reminder was dismissed (the updater's old prefs file). */
internal object LastSeenVersion {
    private const val PREFS_NAME = "update_prefs"
    private const val KEY_LAST_SEEN_VERSION = "last_seen_version"

    fun get(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LAST_SEEN_VERSION, null)

    fun set(context: Context, version: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LAST_SEEN_VERSION, version).apply()
    }
}
