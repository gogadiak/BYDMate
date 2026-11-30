package com.bydmate.app.ui.dashboard

import android.content.Context
import com.bydmate.app.R

/** Trip distance at which the trend-aware range takes over from the plain estimate. */
internal const val TRIP_DISTANCE_TREND_THRESHOLD_KM = 0.3

/** «1ч 25м» / «25 мин» since [sessionStartedAt]; a dash with no session. */
internal fun formatDurationShort(context: Context, sessionStartedAt: Long?): String {
    if (sessionStartedAt == null) return "—"
    val elapsed = System.currentTimeMillis() - sessionStartedAt
    val totalMin = (elapsed / 60_000L).toInt().coerceAtLeast(0)
    val hours = totalMin / 60
    val minutes = totalMin % 60
    return if (hours > 0) {
        context.getString(R.string.widget_duration_hours, hours, minutes)
    } else {
        context.getString(R.string.widget_duration_minutes, minutes)
    }
}

/** Trip km with one decimal; a dash for a missing or invalid value. */
internal fun formatTripKm(context: Context, km: Double?): String {
    if (km == null || !km.isFinite() || km < 0.0) return "—"
    return context.getString(R.string.widget_trip_km_value, km)
}
