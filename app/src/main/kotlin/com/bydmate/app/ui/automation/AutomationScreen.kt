package com.bydmate.app.ui.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.bydmate.app.R
import com.bydmate.app.data.local.entity.RuleEntity
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrIconButton
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrQuestion
import com.bydmate.app.ui.design.px
import kotlinx.coroutines.delay

@Composable
fun AutomationScreen(viewModel: AutomationViewModel = hiltViewModel()) {
    val state = viewModel.ui()
    var showPlaces by rememberSaveable { mutableStateOf(false) }
    // A note (rule limit, test run refused) hides itself after a few seconds.
    state.message?.let { msg ->
        LaunchedEffect(msg) {
            delay(MESSAGE_SHOW_MS)
            viewModel.dismissMessage()
        }
    }
    AutomationPage(
        state,
        remember(viewModel) {
            PageActions(
                filter = viewModel::setFilter, view = viewModel::setViewMode, places = { showPlaces = true },
                journal = viewModel::showJournal, import = viewModel::openImport, create = viewModel::openNewRule,
            )
        },
        remember(viewModel) {
            object : RuleActions {
                override fun edit(rule: RuleEntity) = viewModel.openEditRule(rule)
                override fun duplicate(rule: RuleEntity) = viewModel.duplicateRule(rule)
                override fun share(rule: RuleEntity) = viewModel.shareRule(rule)
                override fun delete(rule: RuleEntity) = viewModel.requestDelete(rule.id)
                override fun toggle(rule: RuleEntity) = viewModel.toggleEnabled(rule)
                override fun journal(rule: RuleEntity) = viewModel.showRuleJournal(rule.id)
            }
        },
        onMove = viewModel::moveRule,
    )

    // Editor dialog
    if (state.showEditor) CompositionLocalProvider(
        LocalRearSeats provides state.rearSeats,
        LocalSteeringHeatLevels provides state.steeringHeatLevels,
    ) {
        EditorDialog(
            editing = state.editing,
            places = state.places,
            editorError = state.editorError,
            message = state.message,
            onUpdate = { viewModel.updateEditing(it) },
            onSave = { viewModel.saveRule() },
            onShare = { viewModel.shareEditing() },
            shareEnabled = !state.shareInProgress,
            onTestRun = { viewModel.testRun() },
            testRunning = state.testRunning,
            onTestAction = { viewModel.executeNow(it) },
            onDismiss = { viewModel.closeEditor() }
        )
    }

    if (showPlaces) {
        PlacesDialog(onDismiss = { showPlaces = false })
    }

    state.importFiles?.let { files ->
        ImportPickDialog(
            files = files,
            error = state.importError,
            onPick = { viewModel.pickImportFile(it) },
            onDismiss = { viewModel.closeImport() },
        )
    }

    state.importDraft?.let { draft ->
        // A new draft starts with fresh dialog state: no sub-dialog left open on an old index.
        key(draft.token) {
            ImportPreviewDialog(
                draft = draft,
                places = state.places,
                onPickPlace = { index, place -> viewModel.resolveImportPlace(draft.token, index, place) },
                onPickContact = { index, phone, name, autoDial ->
                    viewModel.resolveImportContact(draft.token, index, phone, name, autoDial)
                },
                onEnableNowChange = { viewModel.setImportEnableNow(it) },
                onConfirm = { viewModel.confirmImport() },
                onDismiss = { viewModel.closeImport() },
            )
        }
    }

    // After «Поделиться» (card or editor), before the file is written: drawn last so it sits
    // above the editor. «Продолжить» writes the file and opens the share sheet.
    if (state.pendingShare != null) {
        ShareNoteDialog(
            onContinue = { viewModel.confirmShare() },
            onDismiss = { viewModel.cancelShare() },
        )
    }

    // «Сохранить» on a rule deleted meanwhile: above the editor, save as new or close it.
    if (state.showEditor && state.editorRuleDeleted) {
        RuleDeletedDialog(
            onSaveAsNew = { viewModel.saveDeletedRuleAsNew() },
            onClose = { viewModel.closeEditor() },
            onDismiss = { viewModel.dismissRuleDeleted() },
        )
    }

    // Journal dialog
    if (state.showJournal) {
        val journalRule = state.journalRuleId?.let { id -> state.rules.firstOrNull { it.id == id } }
        JournalDialog(
            logs = if (state.journalRuleId != null) state.ruleLogs else state.logs,
            ruleName = journalRule?.name ?: state.journalRuleId?.let { "" },
            onDismiss = { viewModel.hideJournal() }
        )
    }

    if (state.showDeleteConfirm != null) {
        GrQuestion(
            R.drawable.gr_ic_bolt, stringResource(R.string.automation_delete_confirm_title), Icons.Outlined.Delete,
            stringResource(R.string.automation_delete_button), viewModel::confirmDelete, viewModel::cancelDelete, danger = true,
        ) { GrBody(stringResource(R.string.automation_delete_confirm_text)) }
    }
}

private fun RuleFilter.label(): Int = when (this) {
    RuleFilter.ALL -> R.string.automation_filter_all
    RuleFilter.ENABLED -> R.string.automation_filter_active
    RuleFilter.DISABLED -> R.string.automation_filter_disabled
}

/** What the page's header does. */
internal class PageActions(
    val filter: (RuleFilter) -> Unit,
    val view: (RuleViewMode) -> Unit,
    val places: () -> Unit,
    val journal: () -> Unit,
    val import: () -> Unit,
    val create: () -> Unit,
)

/**
 * The page: its header and the rules, in rows or as cards. A long press lifts a rule, dragging moves it, letting go
 * saves the new order ([onMove]).
 */
@Composable
internal fun AutomationPage(state: AutomationUiState, page: PageActions, actions: RuleActions, onMove: (Long, Long) -> Unit) =
    Box(Modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(px(20))) {
            Header(state, page)
            val rules = remember(state.rules, state.filter) {
                state.rules.filter { state.filter == RuleFilter.ALL || it.enabled == (state.filter == RuleFilter.ENABLED) }
            }
            if (state.viewMode == RuleViewMode.LIST) RuleRows(state, rules, actions, onMove) else RuleCards(state, rules, actions, onMove)
        }
        // Over the editor the note is drawn inside the editor's own window instead.
        if (!state.showEditor) state.message?.let { MessagePill(it, Modifier.align(Alignment.BottomCenter)) }
    }

/** The filters on the left; the places, the journal, a rule's file or a new rule, and rows or cards on the right. */
@Composable
private fun Header(state: AutomationUiState, page: PageActions) = Row(Modifier.fillMaxWidth().height(px(88)), Arrangement.spacedBy(px(GR_GAP))) {
    RuleFilter.entries.forEach { filter ->
        GrOption(stringResource(filter.label()), state.filter == filter, { page.filter(filter) }, Modifier.width(px(200)).fillMaxHeight())
    }
    Spacer(Modifier.weight(1f))
    val button = Modifier.width(px(230)).fillMaxHeight()
    GrButton(Icons.Outlined.Place, stringResource(R.string.settings_section_places_title), page.places, button)
    GrButton(Icons.AutoMirrored.Outlined.ReceiptLong, stringResource(R.string.automation_journal_button), page.journal, button)
    GrButton(Icons.Outlined.FileOpen, stringResource(R.string.automation_import_button), page.import, button)
    GrButton(Icons.Outlined.Add, stringResource(R.string.automation_create_button), page.create, button, on = true)
    RuleViewMode.entries.forEach { mode ->
        val list = mode == RuleViewMode.LIST
        GrIconButton(
            if (list) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
            stringResource(if (list) R.string.automation_view_list else R.string.automation_view_grid),
            { page.view(mode) }, Modifier.width(px(100)).fillMaxHeight(), on = state.viewMode == mode,
        )
    }
}

@Composable
private fun RuleRows(state: AutomationUiState, rules: List<RuleEntity>, actions: RuleActions, onMove: (Long, Long) -> Unit) {
    val list = rememberLazyListState()
    val drag = rememberRuleDrag(remember(list) { ListRuleCells(list) }, rules, onMove)
    LazyColumn(Modifier.fillMaxSize().ruleDrag(drag), list, verticalArrangement = Arrangement.spacedBy(px(20))) {
        items(drag.shown(rules), key = { it.id }) {
            RuleListRow(it, state.lastLogs[it.id], actions, !state.shareInProgress, Modifier.liftedWhen(drag, it.id))
        }
    }
}

@Composable
private fun RuleCards(state: AutomationUiState, rules: List<RuleEntity>, actions: RuleActions, onMove: (Long, Long) -> Unit) {
    val grid = rememberLazyGridState()
    val drag = rememberRuleDrag(remember(grid) { GridRuleCells(grid) }, rules, onMove)
    val gap = Arrangement.spacedBy(px(20))
    LazyVerticalGrid(GridCells.Fixed(CARDS_A_ROW), Modifier.fillMaxSize().ruleDrag(drag), grid, verticalArrangement = gap, horizontalArrangement = gap) {
        items(drag.shown(rules), key = { it.id }) {
            RuleGridCard(it, state.lastLogs[it.id], actions, !state.shareInProgress, Modifier.liftedWhen(drag, it.id))
        }
    }
}

private const val CARDS_A_ROW = 3
