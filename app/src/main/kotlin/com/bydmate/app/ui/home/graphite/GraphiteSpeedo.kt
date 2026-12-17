package com.bydmate.app.ui.home.graphite

import android.location.Location

/* ---------------------------------------------------------------- Speedometer (owner, 2026-12-17) */

/** The arc is full at this speed (the Leopard 5's top speed). */
internal const val SPEEDO_MAX_KMH = 180

/** The GPS speed in km/h; null without a speed or a fresh fix. */
internal fun gpsKmh(loc: Location?, fresh: Boolean): Int? = null

/** How far the arc is filled for [kmh], 0..1. */
internal fun speedoFraction(kmh: Int?): Float = -1f
