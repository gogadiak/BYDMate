package com.bydmate.app.cluster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SteeringKeyOwnerTest {
    private val none = SteeringKeyOwners(
        projectionEnabled = false, projectionKey = DEFAULT_TRIGGER_KEYCODE,
        voiceEnabled = false, voiceKey = DEFAULT_VOICE_KEYCODE, voiceCompanions = emptySet(),
        knobEnabled = false,
    )

    @Test fun `with every feature off each key is free`() {
        for (code in listOf(DEFAULT_TRIGGER_KEYCODE, DEFAULT_VOICE_KEYCODE, VOLUME_KNOB_PRESS_KEYCODE, 383)) {
            assertNull(steeringKeyOwner(code, none))
        }
    }
    @Test fun `projection owns its trigger only while on`() {
        val on = none.copy(projectionEnabled = true)
        assertEquals(SteeringKeyOwner.PROJECTION, steeringKeyOwner(DEFAULT_TRIGGER_KEYCODE, on))
        assertNull(steeringKeyOwner(383, on))
    }
    @Test fun `voice owns its key and the companion codes of its press`() {
        val on = none.copy(voiceEnabled = true, voiceKey = 304, voiceCompanions = setOf(327))
        assertEquals(SteeringKeyOwner.VOICE, steeringKeyOwner(304, on))
        assertEquals(SteeringKeyOwner.VOICE, steeringKeyOwner(327, on))
        assertNull(steeringKeyOwner(320, on))
    }
    @Test fun `voice off frees its key and companions`() {
        val off = none.copy(voiceKey = 304, voiceCompanions = setOf(327))
        assertNull(steeringKeyOwner(304, off))
        assertNull(steeringKeyOwner(327, off))
    }
    @Test fun `knob owns the knob press only while on`() {
        assertEquals(SteeringKeyOwner.KNOB, steeringKeyOwner(VOLUME_KNOB_PRESS_KEYCODE, none.copy(knobEnabled = true)))
        assertNull(steeringKeyOwner(VOLUME_KNOB_PRESS_KEYCODE, none))
    }
    @Test fun `knob owns the DiLink 4 knob press 293 only while on`() {
        assertEquals(SteeringKeyOwner.KNOB, steeringKeyOwner(293, none.copy(knobEnabled = true)))
        assertNull(steeringKeyOwner(293, none))
    }

}
