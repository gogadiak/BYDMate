package com.bydmate.app.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.PlaceEntity
import com.bydmate.app.data.local.entity.RuleLogEntity
import com.bydmate.app.data.local.entity.TriggerDef
import com.bydmate.app.ui.automation.ActionPickerDialog
import com.bydmate.app.ui.automation.EditingRule
import com.bydmate.app.ui.automation.EditorDialog
import com.bydmate.app.ui.automation.ImportPickDialog
import com.bydmate.app.ui.automation.JournalDialog
import com.bydmate.app.ui.automation.RuleDeletedDialog
import com.bydmate.app.ui.automation.ShareNoteDialog
import com.bydmate.app.ui.components.LearnButtonDialog
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrScheme
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.home.graphite.NOW
import com.bydmate.app.ui.places.PlaceEditDialog
import com.bydmate.app.ui.tech.CommandJournalViewModel
import com.bydmate.app.ui.tech.CommandJournalWindow
import com.bydmate.app.ui.tech.JournalState
import com.bydmate.app.ui.tech.JournalValue
import com.bydmate.app.ui.welcome.WelcomeStep
import com.bydmate.app.ui.welcome.WelcomeUiState
import com.bydmate.app.ui.welcome.WelcomeViewModel
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The rule editor and the other windows of Automation and Settings, and the first start, in the DIAK scheme. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class AutomationWindowsScreenshotTest {
    private val now = NOW

    @Before fun scheme() = GraphiteLookState.selectScheme(ApplicationProvider.getApplicationContext(), GrScheme.DIAK)

    private val rule = EditingRule(
        name = "Seat heat in the cold", isNew = false,
        triggers = listOf(
            TriggerDef("ExtTemp", "车外温度", "<", "0", "Outside"),
            TriggerDef("Speed", "车速", ">", "", "Speed"),
            TriggerDef("", "", "", "", "Home", kind = "place_enter", placeId = 1, placeName = "Home"),
        ),
        actions = listOf(ActionDef("主驾座椅加热2档", "Driver seat heat 2"), ActionDef("车窗关闭", "Close all windows"), ActionDef("空调风速3", "Fan 3")),
    )

    private fun editor(name: String, lang: String, rule: EditingRule, message: String? = null) = shoot(name, lang) {
        EditorDialog(rule, listOf(PlaceEntity(1, "Home", 43.2, 76.9)), null, message, {}, {}, {}, true, {}, false, {}, {})
    }

    @Test fun editor() = editor("rule_editor_en", "en", rule)

    @Test fun editorRu() = editor("rule_editor_ru", "ru", rule, message = "Правило сохранено")

    @Test fun editorNew() = editor("rule_editor_new", "en", EditingRule())

    @Test fun actions() = shoot("rule_actions") { ActionPickerDialog({}, {}) }

    private fun log(id: Long, name: String, ok: Boolean) =
        RuleLogEntity(id, id, name, now - id * 3_600_000, "{\"Speed\":\"42\"}", "[{\"name\":\"Close all windows\",\"ok\":$ok}]", ok)

    @Test fun journal() = shoot("rule_journal") { JournalDialog(listOf(log(1, "Windows at speed", true), log(2, "Seat heat in the cold", false)), null) {} }

    @Test fun questions() {
        shoot("rule_share") { ShareNoteDialog({}, {}) }
        shoot("rule_deleted") { RuleDeletedDialog({}, {}, {}) }
        shoot("rule_import") { ImportPickDialog(listOf(File("bydmate_rule_Windows.json"), File("bydmate_rule_Seats.json")), "The file cannot be read", {}, {}) }
        shoot("learn_key") { LearnButtonDialog(onDismiss = {}, onForget = {}) }
    }

    @Test fun place() = shoot("place_edit") { PlaceEditDialog(PlaceEntity(1, "Home", 43.2112, 76.9794, 60), {}, { _, _, _, _, _ -> }) }

    @Test fun commandJournal() {
        val lines = List(12) { "24.12 08:%02d:11  Fan 3 -> 4, read back 4".format(it) }
        val state = JournalState(true, List(6) { JournalValue("Reading $it", "$it") }, lines, lines, lines, lines)
        val model = mockk<CommandJournalViewModel>(relaxed = true) { every { this@mockk.state } returns MutableStateFlow(state) }
        shoot("command_journal", "ru") { CommandJournalWindow(model) }
    }

    @Test fun welcome() = GrLang.entries.forEach { lang ->
        (1..WelcomeViewModel.TOTAL_STEPS).forEach { step ->
            val state = WelcomeUiState(step = step, language = lang.name.lowercase())
            shootPage("welcome_${step}_${lang.name.lowercase()}", lang, "welcome") { WelcomeStep(state, mockk(relaxed = true)) }
        }
    }
}
