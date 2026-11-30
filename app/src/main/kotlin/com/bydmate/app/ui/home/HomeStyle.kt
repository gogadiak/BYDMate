package com.bydmate.app.ui.home

import androidx.annotation.StringRes
import com.bydmate.app.R

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bydmate.app.ui.home.graphite.GraphiteLookState
import com.bydmate.app.ui.home.graphite.GraphiteWarm
import com.bydmate.app.ui.home.graphite.LiveTrip

/**
 * Which home screen the Dashboard tab shows. fork-local; stored in its own prefs file.
 * Owner's build (2026-11-30): the standard screen and Graphite, shown as «Pro» (its id stays
 * "graphite" so a stored choice survives); the retro stacks are gone.
 */
enum class HomeStyle(val id: String, @StringRes val titleRes: Int) {
    STANDARD("standard", R.string.home_style_standard),
    GRAPHITE("graphite", R.string.home_style_pro),
    ;

    companion object {
        /** A removed retro stack reads Pro; anything else unknown is the author's screen. */
        fun fromId(id: String?): HomeStyle =
            if (id in REMOVED) GRAPHITE else entries.firstOrNull { it.id == id } ?: STANDARD

        internal const val REMOVED_RS = "hybrid"
        internal val REMOVED = setOf(REMOVED_RS, "kenwood", "onkyo", "cdrive")
    }
}

object HomeStyleState {
    private const val PREFS = "bydmate_home"
    private const val KEY = "home_style"

    var current: HomeStyle by mutableStateOf(HomeStyle.STANDARD)
        private set

    fun init(context: Context) {
        val id = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        }.getOrNull()
        current = HomeStyle.fromId(id)
        if (id in HomeStyle.REMOVED) select(context, current)
        CassetteRotation.init(context)
        HomeBitmaps.preload(context, current)
        DayMileage.init(context)
        LiveTrip.init(context)
        GraphiteWarm.init(context)
        GraphiteLookState.init(context)
    }

    fun select(context: Context, style: HomeStyle) {
        current = style
        HomeBitmaps.preload(context, style)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, style.id).apply()
    }
}
