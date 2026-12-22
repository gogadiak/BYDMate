package com.bydmate.app.ui.automation

import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.TriggerDef
import com.bydmate.app.data.vehicle.CommandTranslator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** «Эко при низком заряде» is back exactly as before its removal in ec94f907 (#253). */
class StarterTemplatesTest {

    @Test fun `eco at low charge is shipped disabled with SOC below 15 and a 300 s cooldown`() {
        val rule = starterTemplates("ru").single { it.name == "Эко при низком заряде" }
        assertFalse(rule.enabled)
        assertEquals("AND", rule.triggerLogic)
        assertEquals(300, rule.cooldownSeconds)
        val trigger = TriggerDef.listFromJson(rule.triggers).single()
        assertEquals("SOC", trigger.param)
        assertEquals("<", trigger.operator)
        assertEquals("15", trigger.value)
        val action = ActionDef.listFromJson(rule.actions).single()
        assertEquals("ECO模式", action.command)
        assertEquals("ECO режим", action.displayName)
        assertTrue(CommandTranslator.resolve(action.command).isNotEmpty())
    }

    @Test fun `winter start and summer cooling wait for the BYDMate start, only the sunshade for gear D`() {
        for (lang in listOf("ru", "en")) {
            val triggers = starterTemplates(lang).flatMap { TriggerDef.listFromJson(it.triggers) }
            assertTrue(lang, triggers.none { it.param == "PowerState" })
        }
        val ru = starterTemplates("ru")
        fun lastTrigger(name: String) = TriggerDef.listFromJson(ru.single { it.name == name }.triggers).last()
        for (name in listOf("Зимний старт", "Летнее охлаждение")) {
            val start = lastTrigger(name)
            assertEquals(name, "service_start", start.kind)
            assertEquals(name, "Запуск BYD Friend", start.displayName)
        }
        assertEquals("ExtTemp", TriggerDef.listFromJson(ru.single { it.name == "Зимний старт" }.triggers).first().param)
        assertEquals("InsideTemp", TriggerDef.listFromJson(ru.single { it.name == "Летнее охлаждение" }.triggers).first().param)
        val gear = lastTrigger("Шторка при движении")
        assertEquals("Gear", gear.param)
        assertEquals("4", gear.value)
        assertEquals("Передача = D", gear.displayName)
        assertTrue(TRIGGER_PARAMS.none { it.param == "PowerState" })
    }

    @Test fun `wipers at power-off ship disabled, raise the wipers on a power-off below 0 C`() {
        for (rules in listOf(starterTemplates("ru"), listOf(powerOffWiperTemplate("ru")))) {
            val rule = rules.single { it.name == "Дворники при выключении" }
            assertFalse(rule.enabled)
            assertEquals("AND", rule.triggerLogic)
            val triggers = TriggerDef.listFromJson(rule.triggers)
            assertEquals(com.bydmate.app.data.automation.PowerOffWiperRule.KIND, triggers[0].kind)
            assertEquals("ExtTemp", triggers[1].param)
            assertEquals("<", triggers[1].operator)
            assertEquals("0", triggers[1].value)
            val action = ActionDef.listFromJson(rule.actions).single()
            assertEquals(com.bydmate.app.data.automation.PowerOffWiperRule.ACTION, action.command)
            assertTrue(CommandTranslator.resolve(action.command).isNotEmpty())
        }
    }

    @Test fun `the rule name follows the language`() {
        assertTrue(starterTemplates("en").any { it.name == "ECO at low SOC" })
        assertTrue(starterTemplates("zh").any { it.name == "低电量ECO" })
        assertTrue(starterTemplates("be").any { it.name == "Эко при низком заряде" })
    }

    // bolatbekb 5.1.1.x: the DRL off after 10 min in P, back on when leaving P; both off until the driver turns them on.
    @Test fun `the two DRL rules ship disabled, off after 10 parked minutes, on when the gear leaves P`() {
        for (lang in listOf("ru", "en")) {
            val (off, on) = drlTemplates(lang)
            assertFalse(off.enabled)
            assertFalse(on.enabled)
            val parked = TriggerDef.listFromJson(off.triggers).single()
            assertEquals("ParkedMin", parked.param)
            assertEquals(">=", parked.operator)
            assertEquals("10", parked.value)
            val gear = TriggerDef.listFromJson(on.triggers).single()
            assertEquals("Gear", gear.param)
            assertEquals("!=", gear.operator)
            assertEquals("1", gear.value)
            // A cooldown on the on-rule could swallow the «left P» edge and keep the DRL off for the drive.
            assertEquals(0, on.cooldownSeconds)
            for ((rule, command) in listOf(off to "关闭日行灯", on to "打开日行灯")) {
                val action = ActionDef.listFromJson(rule.actions).single()
                assertEquals(command, action.command)
                assertTrue(CommandTranslator.resolve(action.command).isNotEmpty())
            }
        }
        assertEquals("ДХО: выключить на стоянке", drlTemplates("ru").first().name)
    }
}
