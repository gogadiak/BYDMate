package com.bydmate.app.ui.automation

import com.bydmate.app.data.automation.PowerOffWiperRule
import com.bydmate.app.data.automation.serviceStartTrigger
import com.bydmate.app.data.local.dao.RuleDao
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.RuleEntity
import com.bydmate.app.data.local.entity.TriggerDef

/** Disabled starter rules a fresh install gets once, named in [lang]. */
@Suppress("LongMethod") // a data table: one entry per template
internal fun starterTemplates(lang: String): List<RuleEntity> {
    fun tName(zh: String, en: String, ru: String): String = when (lang) { "zh" -> zh; "ru", "be" -> ru; else -> en }

    return listOf(
        RuleEntity(
            name = tName("高速关窗", "Close windows on highway", "Закрыть окна на трассе"),
            enabled = false,
            triggerLogic = "AND",
            triggers = TriggerDef.listToJson(listOf(
                TriggerDef("Speed", "车速", ">", "100",
                    tName("车速 > 100 km/h", "Speed > 100 km/h", "Скорость > 100 км/ч"))
            )),
            actions = ActionDef.listToJson(listOf(
                ActionDef("车窗关闭",
                    tName("关闭所有车窗", "Close All Windows", "Закрыть все окна"))
            )),
            cooldownSeconds = 60
        ),
        winterStart(lang),
        RuleEntity(
            name = tName("低电量ECO", "ECO at low SOC", "Эко при низком заряде"),
            enabled = false,
            triggerLogic = "AND",
            triggers = TriggerDef.listToJson(listOf(
                TriggerDef("SOC", "电量百分比", "<", "15", "SOC < 15%")
            )),
            actions = ActionDef.listToJson(listOf(
                ActionDef("ECO模式", tName("ECO 模式", "ECO Mode", "ECO режим"))
            )),
            cooldownSeconds = 300
        ),
        RuleEntity(
            name = tName("夏季制冷", "Summer cooling", "Летнее охлаждение"),
            enabled = false,
            triggerLogic = "AND",
            triggers = TriggerDef.listToJson(listOf(
                TriggerDef("InsideTemp", "车内温度", ">", "30",
                    tName("车内温度 > 30°C", "Cabin Temp > 30°C", "Темп. салона > 30°C")),
                serviceStartTrigger(tName("BYD Friend 启动", "BYD Friend startup", "Запуск BYD Friend"))
            )),
            actions = ActionDef.listToJson(listOf(
                ActionDef("主驾座椅通风1档",
                    tName("主驾座椅通风1档", "Driver Vent 1", "Вентиляция водителя 1")),
                ActionDef("自动空调",
                    tName("自动空调", "Auto AC", "Авто AC"))
            )),
            cooldownSeconds = 600
        ),
        RuleEntity(
            name = tName("行驶开遮阳帘", "Sunshade while driving", "Шторка при движении"),
            enabled = false,
            triggerLogic = "AND",
            triggers = TriggerDef.listToJson(listOf(
                TriggerDef("Gear", "档位", "==", "4",
                    tName("档位 = D", "Gear = D", "Передача = D"))
            )),
            actions = ActionDef.listToJson(listOf(
                ActionDef("遮阳帘打开",
                    tName("遮阳帘打开", "Sunshade Open", "Открыть шторку"))
            )),
            cooldownSeconds = 600
        ),
        RuleEntity(
            name = tName("充电时空调", "Climate while charging", "Климат при зарядке"),
            enabled = false,
            triggerLogic = "AND",
            triggers = TriggerDef.listToJson(listOf(
                TriggerDef("ChargingStatus", "充电状态", "==", "2",
                    tName("充电状态 = 充电中", "Charging Status = Charging", "Зарядка = Начата")),
                TriggerDef("ExtTemp", "车外温度", "<", "5",
                    tName("车外温度 < 5°C", "Outside Temp < 5°C", "Темп. снаружи < 5°C"))
            )),
            actions = ActionDef.listToJson(listOf(
                ActionDef("自动空调",
                    tName("自动空调", "Auto AC", "Авто AC")),
                ActionDef("主驾座椅加热1档",
                    tName("主驾座椅加热1档", "Driver Heat 1", "Подогрев водителя 1"))
            )),
            cooldownSeconds = 600
        ),
        powerOffWiperTemplate(lang),
    )
}

private fun tName(lang: String, zh: String, en: String, ru: String): String = when (lang) { "zh" -> zh; "ru", "be" -> ru; else -> en }

/**
 * «Зимний старт» (owner, 2026-12-07): below +5 °C outside at the car's start — all four seats heat
 * on level 1, the mirrors heat and the steering wheel heats. The threshold is the trigger's value, set
 * in the editor.
 */
internal fun winterStart(lang: String): RuleEntity = RuleEntity(
    name = tName(lang, "冬季启动", "Winter start", "Зимний старт"),
    enabled = false,
    triggerLogic = "AND",
    triggers = TriggerDef.listToJson(listOf(
        TriggerDef("ExtTemp", "车外温度", "<", "5",
            tName(lang, "车外温度 < 5°C", "Outside Temp < 5°C", "Темп. снаружи < 5°C")),
        serviceStartTrigger(tName(lang, "BYD Friend 启动", "BYD Friend startup", "Запуск BYD Friend")),
    )),
    actions = ActionDef.listToJson(winterActions(lang)),
    cooldownSeconds = 600,
)

private fun winterActions(lang: String): List<ActionDef> = listOf(
    ActionDef("主驾座椅加热1档", tName(lang, "主驾座椅加热1档", "Driver Heat 1", "Подогрев водителя 1")),
    ActionDef("副驾座椅加热1档", tName(lang, "副驾座椅加热1档", "Passenger Heat 1", "Подогрев пассажира 1")),
    ActionDef("后左座椅加热1档", tName(lang, "后左座椅加热1档", "Rear Left Heat 1", "Подогрев заднего левого 1")),
    ActionDef("后右座椅加热1档", tName(lang, "后右座椅加热1档", "Rear Right Heat 1", "Подогрев заднего правого 1")),
    ActionDef("后视镜加热", tName(lang, "后视镜加热开", "Mirror Heat On", "Подогрев зеркал вкл")),
    ActionDef("方向盘加热", tName(lang, "方向盘加热开", "Steering Wheel Heat On", "Подогрев руля вкл")),
)

/** The commands of the «Зимний старт» shipped before 1.0.6: driver seat heat 2, mirror heat. */
private val LEGACY_WINTER_COMMANDS = listOf("主驾座椅加热2档", "后视镜加热")

/**
 * A «Зимний старт» still as it was shipped (its two old actions, below 0 °C at the start) becomes the
 * new one; its name, on/off state and id stay. A rule the owner edited is left alone. Idempotent: run
 * on every start, so a config restored with the old rule is upgraded too.
 */
internal suspend fun upgradeWinterStart(ruleDao: RuleDao, lang: String) {
    val fresh = winterStart(lang)
    for (rule in ruleDao.getAllList()) {
        if (isLegacyWinterStart(rule)) ruleDao.update(rule.copy(triggers = fresh.triggers, actions = fresh.actions))
    }
}

private fun isLegacyWinterStart(rule: RuleEntity): Boolean {
    val actions = ActionDef.listFromJson(rule.actions)
    if (actions.map { it.command } != LEGACY_WINTER_COMMANDS || actions.any { it.kind != "param" }) return false
    val triggers = TriggerDef.listFromJson(rule.triggers)
    return triggers.size == 2 &&
        triggers.any { it.param == "ExtTemp" && it.operator == "<" && it.value == "0" } &&
        triggers.any { it.param == "ServiceStart" }
}

/** Disabled power-off wiper rule (upstream 4.8): also added once to installs made before it. */
internal fun powerOffWiperTemplate(lang: String): RuleEntity = RuleEntity(
    name = tName(lang, "熄火抬起雨刮", "Wipers up at power-off", "Дворники при выключении"),
    enabled = false,
    triggerLogic = "AND",
    triggers = TriggerDef.listToJson(listOf(
        TriggerDef(
            param = "PowerOff",
            chineseName = "熄火",
            operator = "==",
            value = "true",
            displayName = tName(lang, "车辆熄火", "Car switches off", "Машина выключается"),
            kind = PowerOffWiperRule.KIND,
        ),
        TriggerDef(
            "ExtTemp", "车外温度", "<", "0",
            tName(lang, "车外温度 < 0°C", "Outside Temp < 0°C", "Темп. снаружи < 0°C"),
        ),
    )),
    actions = ActionDef.listToJson(listOf(
        ActionDef(
            PowerOffWiperRule.ACTION,
            tName(lang, "雨刮：维修位置", "Wipers: service position", "Дворники: сервисное положение"),
        )
    )),
    cooldownSeconds = 60,
)

/**
 * Two disabled rules for the daytime running lights (bolatbekb 5.1.1.x): off after 10 minutes in P, back on when the
 * gear leaves P. The pair goes together: the off-rule alone would leave the DRL off for the drive, so its condition
 * text says so. The on-rule has no cooldown: the engine skips an edge inside a cooldown, and a missed «left P» would
 * keep the DRL off for the whole trip; an extra «on» is harmless.
 */
internal fun drlTemplates(lang: String): List<RuleEntity> = listOf(
    RuleEntity(
        name = tName(lang, "驻车时关闭日行灯", "DRL: off when parked", "ДХО: выключить на стоянке"),
        enabled = false,
        triggerLogic = "AND",
        triggers = TriggerDef.listToJson(listOf(
            TriggerDef(
                "ParkedMin", "驻车时长", ">=", "$DRL_PARKED_MIN",
                tName(
                    lang, "驻车 (P) ≥ $DRL_PARKED_MIN 分钟",
                    "Parked (P) ≥ $DRL_PARKED_MIN min · enable together with «DRL: on when not parked»",
                    "Стоим (P) ≥ $DRL_PARKED_MIN мин · включайте в паре с «ДХО: включить вне стоянки»",
                ),
            ),
        )),
        actions = ActionDef.listToJson(listOf(ActionDef("关闭日行灯", tName(lang, "关闭日行灯", "Turn DRL off", "Выключить ДХО")))),
        cooldownSeconds = DRL_OFF_COOLDOWN_S,
    ),
    RuleEntity(
        name = tName(lang, "离开驻车时打开日行灯", "DRL: on when not parked", "ДХО: включить вне стоянки"),
        enabled = false,
        triggerLogic = "AND",
        triggers = TriggerDef.listToJson(listOf(
            TriggerDef("Gear", "档位", "!=", "1", tName(lang, "档位 ≠ P", "Gear ≠ P", "Передача ≠ P")),
        )),
        actions = ActionDef.listToJson(listOf(ActionDef("打开日行灯", tName(lang, "打开日行灯", "Turn DRL on", "Включить ДХО")))),
        cooldownSeconds = 0,
    ),
)

private const val DRL_PARKED_MIN = 10
private const val DRL_OFF_COOLDOWN_S = 600
