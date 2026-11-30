package com.bydmate.app.ui.home

import android.content.Context
import com.bydmate.app.ui.home.graphite.GraphiteLookState
import com.bydmate.app.ui.home.graphite.GraphiteWarm
import com.bydmate.app.ui.home.graphite.LiveTrip

/** The home screen. One style is left: Graphite («Pro»); the id stays so a stored choice reads it. */
enum class HomeStyle(val id: String) {
    GRAPHITE("graphite"),
}

object HomeStyleState {
    val current: HomeStyle = HomeStyle.GRAPHITE

    fun init(context: Context) {
        CassetteRotation.init(context)
        HomeBitmaps.preload(context, current)
        DayMileage.init(context)
        LiveTrip.init(context)
        GraphiteWarm.init(context)
        GraphiteLookState.init(context)
    }
}
