package com.bydmate.app.ui

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.R
import com.bydmate.app.data.backup.AutoBackupPeriod
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.CellSnapshotEntity
import com.bydmate.app.data.local.entity.RuleEntity
import com.bydmate.app.data.local.entity.TriggerDef
import com.bydmate.app.domain.battery.DailyV12Point
import com.bydmate.app.hud.HudController
import com.bydmate.app.ui.automation.AutomationPage
import com.bydmate.app.ui.automation.AutomationUiState
import com.bydmate.app.ui.automation.PageActions
import com.bydmate.app.ui.automation.RuleViewMode
import com.bydmate.app.ui.battery.BatteryTrends
import com.bydmate.app.ui.battery.CellDay
import com.bydmate.app.ui.battery.CellHistory
import com.bydmate.app.ui.battery.V12History
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrScheme
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.TileRow
import com.bydmate.app.ui.home.graphite.NOW
import com.bydmate.app.ui.settings.APP_WEIGHT
import com.bydmate.app.ui.settings.AppKeyTile
import com.bydmate.app.ui.settings.AppTiles
import com.bydmate.app.ui.settings.AppearanceRows
import com.bydmate.app.ui.settings.AutostartTile
import com.bydmate.app.ui.settings.BACKUP_WEIGHT
import com.bydmate.app.ui.settings.BackupTiles
import com.bydmate.app.ui.settings.CarFigures
import com.bydmate.app.ui.settings.HUD_WEIGHT
import com.bydmate.app.ui.settings.HudTiles
import com.bydmate.app.ui.settings.JournalTile
import com.bydmate.app.ui.settings.ServiceButtons
import com.bydmate.app.ui.settings.SettingsBoard
import com.bydmate.app.ui.settings.SettingsUiState
import com.bydmate.app.ui.settings.TrackTile
import com.bydmate.app.ui.settings.UpdateState
import com.bydmate.app.ui.settings.UpdateTile
import io.mockk.mockk
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Settings and Automation at the car's size under the dashboard's bar: both languages, then every scheme. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class PagesScreenshotTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val now = NOW
    private val day = 86_400_000L

    @After fun ownScheme() = GraphiteLookState.selectScheme(app, GrScheme.SOFT)

    @Test fun settings() = GrLang.entries.forEach { lang -> shootPage("page_settings_${lang.name.lowercase()}", lang, "settings") { Settings() } }

    @Test fun automation() = GrLang.entries.forEach { lang ->
        RuleViewMode.entries.forEach { view ->
            shootPage("page_automation_${view.name.lowercase()}_${lang.name.lowercase()}", lang, "automation") { Automation(view) }
        }
    }

    @Test fun schemes() = GrScheme.entries.forEach {
        GraphiteLookState.selectScheme(app, it)
        shootPage("page_settings_${it.id}", GrLang.EN, "settings") { Settings() }
        shootPage("page_automation_${it.id}", GrLang.EN, "automation") { Automation(RuleViewMode.LIST) }
    }

    /** A car just set up: no readings, no key, no copy, the HUD off. */
    @Test fun settingsEmpty() = shootPage("page_settings_empty_ru", GrLang.RU, "settings") {
        Settings(CellHistory(), V12History(), null, UpdateState.Failed("HTTP 404"), SettingsUiState())
    }

    private fun snapshot(deltaMv: Int) = CellSnapshotEntity(
        timestamp = now, dayKey = "", slot = "REST", soc = 54, cellCount = 184, cellsMvBlob = ByteArray(0), tempsCBlob = ByteArray(0),
        minMv = 3290, maxMv = 3290 + deltaMv, medianMv = 3302, deltaMv = deltaMv, minCellIdx = 88, maxCellIdx = 3, honest = true,
    )

    private val cells = CellHistory(listOf(18, 14, 16, 15, 12, 17, 14).mapIndexed { i, d -> CellDay(now - (6 - i) * day, d) }, snapshot(14))
    private val v12 = V12History((0 until 14).map { DailyV12Point("2026-12-%02d".format(it + 11), 12.7 + (it % 4) * 0.05) })

    @Composable
    private fun Settings(
        cells: CellHistory = this.cells, v12: V12History = this.v12, hud: HudController.Status? = HudController.Status.ON,
        update: UpdateState = UpdateState.Idle, state: SettingsUiState = SettingsUiState(autoBackupPeriod = AutoBackupPeriod.WEEKLY, autoBackupLastTs = now),
    ) = SettingsBoard(
        left = {
            CarFigures("Leopard 5", "31.8", "83") {}
            BatteryTrends(cells, v12, Modifier.weight(1f))
            ServiceButtons({}, {}, {})
        },
        centre = { AppearanceRows("en") {} },
        right = {
            BoardCard(R.drawable.gr_ic_navigation, stringResource(R.string.settings_section_hud), Modifier.weight(HUD_WEIGHT)) {
                HudTiles(hud, cluster = true, speedSign = true, {}, {}, {})
                TileRow { tile ->
                    TrackTile(false, tile) {}
                    AppKeyTile(stringResource(R.string.settings_app_toggle_desc), false, tile) {}
                }
            }
            AppTiles(
                Modifier.weight(APP_WEIGHT),
                listOf({ UpdateTile(update, it) {} }, { AutostartTile("24 Dec 08:12", it) }, { JournalTile(it) {} }, { JournalTile(it) {} }),
            )
            BackupTiles(state, Modifier.weight(BACKUP_WEIGHT), {}, {}, {})
        },
    )

    private fun rule(id: Long, name: String, trigger: TriggerDef, enabled: Boolean = true) = RuleEntity(
        id = id, name = name, enabled = enabled, triggers = TriggerDef.listToJson(listOf(trigger)),
        actions = ActionDef.listToJson(listOf(ActionDef("车窗关闭", "Close all windows"), ActionDef("主驾座椅加热2档", "Driver seat heat 2"))),
    )

    private val rules = listOf(
        rule(1, "Windows at speed", TriggerDef("Speed", "车速", ">", "20", "Speed")),
        rule(2, "Seat heat in the cold", TriggerDef("ExtTemp", "车外温度", "<", "0", "Outside")),
        rule(3, "A long name of a rule that takes more than its share of the row", TriggerDef("Speed", "车速", ">", "110", "Speed")),
        rule(4, "Wipers service", TriggerDef("Speed", "车速", "=", "0", "Speed"), enabled = false),
        rule(5, "Sentry at home", TriggerDef("", "", "", "", "Home", kind = "place_enter", placeId = 1, placeName = "Home"), enabled = false),
    )

    @Composable
    private fun Automation(view: RuleViewMode) = AutomationPage(
        AutomationUiState(rules = rules, viewMode = view), PageActions({}, {}, {}, {}, {}, {}), mockk(relaxed = true), onMove = { _, _ -> },
    )
}
