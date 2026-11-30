package com.bydmate.app.media

import android.media.session.PlaybackState

/** Which media session a play/pause goes to (the automation «Медиа» step). */
object MediaTarget {
    data class SessionSnapshot(val packageName: String, val playbackState: Int?)

    /**
     * Picks which session gets the key, returning its index in [sessions] (null when empty).
     * The list order is the system's own priority order from getActiveSessions.
     * Preference: a session that is PLAYING (pausing it is what the driver expects) → a session
     * with any state other than NONE (recently played, resume it) → the highest-priority session.
     */
    fun pickTarget(sessions: List<SessionSnapshot>): Int? {
        if (sessions.isEmpty()) return null
        val playing = sessions.indexOfFirst { it.playbackState == PlaybackState.STATE_PLAYING }
        if (playing >= 0) return playing
        val stateful = sessions.indexOfFirst { (it.playbackState ?: PlaybackState.STATE_NONE) != PlaybackState.STATE_NONE }
        if (stateful >= 0) return stateful
        return 0
    }
}
