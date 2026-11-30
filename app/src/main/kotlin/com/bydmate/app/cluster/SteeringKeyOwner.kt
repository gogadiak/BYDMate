package com.bydmate.app.cluster

import android.content.Context
import com.bydmate.app.data.repository.SettingsRepository

/** A BYDMate feature that takes a steering key before the automation rules see it. */
enum class SteeringKeyOwner { VOICE, KNOB, PROJECTION }

/** What each key-owning feature has switched on and on which key. */
data class SteeringKeyOwners(
    val projectionEnabled: Boolean,
    val projectionKey: Int,
    val voiceEnabled: Boolean,
    val voiceKey: Int,
    val voiceCompanions: Set<Int>,
    val knobEnabled: Boolean,
)

/**
 * Who owns [keyCode], in SteeringWheelKeyService's own order (voice, knob, projection);
 * null = free. The companion codes of the voice button's presses go to it as well.
 */
fun steeringKeyOwner(keyCode: Int, o: SteeringKeyOwners): SteeringKeyOwner? = when {
    o.voiceEnabled && (keyCode == o.voiceKey || keyCode in o.voiceCompanions) -> SteeringKeyOwner.VOICE
    o.knobEnabled && keyCode in VOLUME_KNOB_PRESS_KEYCODES -> SteeringKeyOwner.KNOB
    o.projectionEnabled && keyCode == o.projectionKey -> SteeringKeyOwner.PROJECTION
    else -> null
}

/** Reads the owners from the features' prefs (cluster, "voice"). */
fun readSteeringKeyOwners(context: Context): SteeringKeyOwners {
    val clusterPrefs = context.getSharedPreferences(ClusterProjectionManager.PREFS_NAME, Context.MODE_PRIVATE)
    val voicePrefs = context.getSharedPreferences("voice", Context.MODE_PRIVATE)
    return SteeringKeyOwners(
        projectionEnabled = clusterPrefs.getBoolean(ClusterProjectionManager.KEY_MIRROR_ENABLED, false),
        projectionKey = clusterPrefs.getInt(ClusterProjectionManager.KEY_TRIGGER_KEYCODE, DEFAULT_TRIGGER_KEYCODE),
        voiceEnabled = voicePrefs.getBoolean(SettingsRepository.KEY_VOICE_ENABLED, false),
        voiceKey = voicePrefs.getInt(SettingsRepository.KEY_VOICE_KEYCODE, DEFAULT_VOICE_KEYCODE),
        voiceCompanions = voiceCompanionsFromCsv(voicePrefs.getString(SettingsRepository.KEY_VOICE_COMPANIONS, null)),
        knobEnabled = clusterPrefs.getBoolean(ClusterProjectionManager.KEY_KNOB_PLAY_PAUSE, false),
    )
}
