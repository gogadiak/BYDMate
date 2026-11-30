package com.bydmate.app

/** Counts resumed activities and reports the app's foreground/background edges. */
internal class ForegroundActivityCounter {
    var resumedCount = 0
        private set

    /** @return true when this resume moved the app into the foreground. */
    fun onResumed(): Boolean {
        resumedCount++
        return resumedCount == 1
    }

    /** @return true when this pause moved the app into the background; never goes negative. */
    fun onPaused(): Boolean {
        resumedCount--
        if (resumedCount > 0) return false
        resumedCount = 0
        return true
    }
}
