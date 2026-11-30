package com.bydmate.app.data.automation

import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.TriggerDef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RuleDraftValidatorTest {

    // --- validateActions ---

    private class StepCase(val label: String, val step: ActionDef, val expected: ActionValidationError?)

    private fun step(kind: String, payload: String?, command: String = "") =
        ActionDef(command = command, displayName = "x", kind = kind, payload = payload)

    private fun delay(payload: String?) = step("delay", payload)

    private val stepCases by lazy {
        listOf(
            StepCase("delay 300000", delay("300000"), null),
            StepCase("delay 86400000 (24 h)", delay("86400000"), null),
            StepCase("delay 0", delay("0"), null),
            StepCase("delay 86400001", delay("86400001"), ActionValidationError.DelayInvalid(1)),
            StepCase("delay empty", delay(""), ActionValidationError.DelayInvalid(1)),
            StepCase("delay null", delay(null), ActionValidationError.DelayInvalid(1)),
            StepCase("delay -5", delay("-5"), ActionValidationError.DelayInvalid(1)),
            StepCase("delay abc", delay("abc"), ActionValidationError.DelayInvalid(1)),
            StepCase("param blank command", step("param", null), ActionValidationError.CommandMissing(1)),
            StepCase("param with command", step("param", null, "车窗关闭"), null),
            StepCase("notification_silent blank title", step("notification_silent", """{"title":"","text":""}"""),
                ActionValidationError.NotifTitleEmpty(1)),
            StepCase("merged notification kind with blank title", step("notification", """{"title":"","text":"body"}"""),
                ActionValidationError.NotifTitleEmpty(1)),
            StepCase("app_launch blank package", step("app_launch", """{"packageName":"","appLabel":""}"""),
                ActionValidationError.AppNotSelected(1)),
            StepCase("app_close blank package", step("app_close", """{"packageName":"","appLabel":""}"""),
                ActionValidationError.AppNotSelected(1)),
            StepCase("media_key play", step("media_key", "play"), null),
            StepCase("media_key pause", step("media_key", "pause"), null),
            StepCase("media_key play_pause", step("media_key", "play_pause"), null),
            StepCase("media_key toggle", step("media_key", "toggle"), ActionValidationError.MediaKeyInvalid(1)),
            StepCase("call phone too short", step("call", """{"phone":"123"}"""), ActionValidationError.PhoneInvalid(1)),
            StepCase("call valid phone", step("call", """{"phone":"+79161234567"}"""), null),
            StepCase("navigate both zero", step("navigate", """{"lat":0,"lon":0}"""), ActionValidationError.NavDestMissing(1)),
            StepCase("navigate valid coords", step("navigate", """{"lat":55.7,"lon":37.6}"""), null),
            StepCase("url empty", step("url", """{"url":""}"""), ActionValidationError.UrlEmpty(1)),
            StepCase("url no scheme", step("url", """{"url":"example.com"}"""), ActionValidationError.UrlNoScheme(1)),
            StepCase("url with scheme", step("url", """{"url":"https://example.com"}"""), null),
            StepCase("yandex_music blank mode", step("yandex_music", """{"mode":""}"""),
                ActionValidationError.YandexMusicModeMissing(1)),
            // Signed "-N" is a relative volume step (ActionDispatcher.resolveVolumeOp), not an
            // absolute negative level, so it is valid — was previously (incorrectly) rejected.
            StepCase("media_volume signed negative is a relative step", step("media_volume", "-1", "media_volume"), null),
            StepCase("media_volume level", step("media_volume", "5", "media_volume"), null),
            StepCase("media_volume mute", step("media_volume", "mute", "media_volume"), null),
            StepCase("media_volume unmute", step("media_volume", "unmute", "media_volume"), null),
            StepCase("media_volume garbage", step("media_volume", "loud", "media_volume"),
                ActionValidationError.MediaVolumeMissing(1)),
            StepCase("sentry 2", step("sentry", "2", "sentry"), ActionValidationError.SentryInvalid(1)),
            StepCase("sentry 1", step("sentry", "1", "sentry"), null),
            StepCase("screen 0", step("screen", "0", "screen"), null),
            StepCase("screen 1", step("screen", "1", "screen"), null),
            StepCase("screen 2", step("screen", "2", "screen"), ActionValidationError.ScreenInvalid(1)),
            StepCase("screen null", step("screen", null, "screen"), ActionValidationError.ScreenInvalid(1)),
            StepCase("hotspot 2", step("hotspot", "2", "hotspot"), ActionValidationError.HotspotInvalid(1)),
            StepCase("hotspot on (1)", step("hotspot", "1", "hotspot"), null),
            StepCase("hotspot off (0)", step("hotspot", "0", "hotspot"), null),
            StepCase("hotspot garbage", step("hotspot", "on", "hotspot"), ActionValidationError.HotspotInvalid(1)),
        )
    }

    @Test fun `each kind of step with its payload is valid or names its error`() {
        for (c in stepCases) {
            assertEquals("case: ${c.label}", c.expected, RuleDraftValidator.validateActions(listOf(c.step)))
        }
    }

    @Test fun `an empty step list is valid and an error names its 1-based step`() {
        assertNull("no steps", RuleDraftValidator.validateActions(emptyList()))
        assertEquals("bad delay second", ActionValidationError.DelayInvalid(2),
            RuleDraftValidator.validateActions(listOf(step("param", null, "车窗关闭"), delay("86400001"))))
        assertEquals("bad command second", ActionValidationError.CommandMissing(2), RuleDraftValidator.validateActions(listOf(
            ActionDef(command = "车窗关闭", displayName = "ok", kind = "param"),
            ActionDef(command = "", displayName = "bad", kind = "param"),
        )))
    }

    // --- validateTriggers ---

    @Test fun plain_triggers_are_valid() {
        val triggers = listOf(TriggerDef(param = "SOC", chineseName = "电量百分比", operator = "<", value = "20", displayName = "x"))
        assertNull(RuleDraftValidator.validateTriggers(triggers))
    }

    @Test fun bt_connected_with_empty_value_is_invalid_and_with_address_is_valid() {
        val empty = listOf(TriggerDef(param = "BtDevice", chineseName = "", operator = "==", value = "", displayName = "Car", kind = "bt_connected"))
        assertNotNull(RuleDraftValidator.validateTriggers(empty))

        val valid = listOf(TriggerDef(param = "BtDevice", chineseName = "", operator = "==", value = "AA:BB:CC:DD:EE:FF", displayName = "Car", kind = "bt_connected"))
        assertNull(RuleDraftValidator.validateTriggers(valid))
    }
}
