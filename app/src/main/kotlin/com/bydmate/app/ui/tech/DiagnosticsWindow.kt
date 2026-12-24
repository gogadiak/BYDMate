package com.bydmate.app.ui.tech

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.data.dtc.DtcBlockGroup
import com.bydmate.app.data.dtc.DtcDescLevel
import com.bydmate.app.data.dtc.DtcDescription
import com.bydmate.app.data.dtc.DtcKind
import com.bydmate.app.data.dtc.DtcParser
import com.bydmate.app.data.dtc.DtcRow
import com.bydmate.app.data.dtc.DtcScanError
import com.bydmate.app.data.dtc.DtcScanSummary
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBlock
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrQuestion
import com.bydmate.app.ui.design.GrSection
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.px

/** The window wherever it is hosted; shown while [DiagnosticsState.open]. */
@Composable
fun DiagnosticsWindow(viewModel: DiagnosticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.open) DiagnosticsDialog(state, viewModel::scan, viewModel::erase, viewModel::close)
}

/** What the car's modules remember: present faults on the left, old ones on the right, the buttons under them. */
@Composable
internal fun DiagnosticsDialog(state: DiagnosticsState, onScan: () -> Unit, onErase: (Int?) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    // null: no confirmation open; ALL_BLOCKS: every block; else the block's address.
    var confirm by remember { mutableStateOf<Int?>(null) }
    GrWindow(R.drawable.gr_ic_shield, stringResource(R.string.diag_title), onDismiss, aside = { GrNote(subtitle(context, state), maxLines = 1) }) {
        Column(Modifier.weight(1f, fill = false).fillMaxWidth()) { Body(state, onAskErase = { confirm = it }) }
        Footer(state, onScan, onEraseAll = { confirm = ALL_BLOCKS })
    }
    confirm?.let { target ->
        EraseQuestion(
            blockName = state.blocks[target]?.let { dtcBlockFull(context, it) },
            enabled = state.canAct,
            onConfirm = {
                onErase(target.takeIf { it != ALL_BLOCKS })
                confirm = null
            },
            onDismiss = { confirm = null },
        )
    }
}

private const val ALL_BLOCKS = -1

private fun subtitle(context: Context, s: DiagnosticsState): String = when {
    s.scanning -> context.getString(R.string.diag_scanning_sub)
    s.checkedAt != null && s.summary != null ->
        context.getString(R.string.diag_checked, dtcWhen(context, s.checkedAt), answeredText(context, s.summary.answered))
    else -> context.getString(R.string.diag_never)
}

@Composable
private fun Body(state: DiagnosticsState, onAskErase: (Int) -> Unit) {
    val erase = state.erase.takeIf { state.erasing }
    when {
        erase != null -> Progress(stringResource(R.string.tech_dtc_erasing, erase.done, erase.total), erase.done, erase.total)
        state.scanning -> Progress(stringResource(R.string.tech_dtc_progress, state.scan.done, state.scan.total), state.scan.done, state.scan.total)
        state.summary == null -> GrBlock(Modifier.padding(bottom = px(GR_GAP))) {
            GrBody(stringResource(R.string.diag_never_title))
            GrNote(stringResource(R.string.diag_never_text))
        }
        else -> Results(state, state.summary, onAskErase)
    }
}

@Composable
private fun Progress(text: String, done: Int, total: Int) {
    val p = LocalGr.current
    GrBody(text, color = p.textSecondary)
    LinearProgressIndicator(
        progress = { if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f },
        color = p.electric, trackColor = p.track, modifier = Modifier.fillMaxWidth().padding(vertical = px(20)),
    )
}

@Composable
private fun Results(state: DiagnosticsState, summary: DtcScanSummary, onAskErase: (Int) -> Unit) {
    val (now, old) = DtcParser.groups(summary.found).partition { g -> g.rows.any { it.kind == DtcKind.NOW } }
    Row(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(px(28))) {
        Column(Modifier.weight(1f)) {
            GrSection(stringResource(R.string.diag_now), note = stringResource(R.string.diag_now_sub))
            Blocks(now, state, R.string.diag_none_now, onAskErase)
        }
        Column(Modifier.weight(1f)) {
            GrSection(stringResource(R.string.diag_old), note = stringResource(R.string.diag_old_sub))
            Blocks(old, state, R.string.diag_none_old, onAskErase)
        }
    }
}

@Composable
private fun Blocks(groups: List<DtcBlockGroup>, state: DiagnosticsState, none: Int, onAskErase: (Int) -> Unit) {
    val p = LocalGr.current
    val gap = Modifier.padding(bottom = px(GR_GAP))
    if (groups.isEmpty()) GrBlock(gap) { GrBody(stringResource(none), color = p.textSecondary) }
    groups.forEach { g ->
        val present = g.rows.any { it.kind == DtcKind.NOW }
        GrBlock(gap, p.fuel.takeIf { present }) {
            BlockHeader(g, state, onAskErase)
            g.rows.forEach { row ->
                CodeRow(row, state.summary?.found?.firstOrNull { it.addr in g.addrs && it.row == row }?.let { state.descriptions[it] })
                // This code is a missing smart key (a remote start), not a fault.
                if (row.code == KEY_CODE) GrNote(stringResource(R.string.tech_dtc_key_hint), color = p.cold)
            }
        }
    }
}

private const val KEY_CODE = "U1166-87"

/** The block's name and address, how many codes, and its own «Стереть». */
@Composable
private fun BlockHeader(g: DtcBlockGroup, state: DiagnosticsState, onAskErase: (Int) -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = px(BUTTON_SMALL)), horizontalArrangement = Arrangement.spacedBy(px(16)), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        GrBody(dtcBlockFull(LocalContext.current, g.block), maxLines = 1)
        GrNote("${addrsText(g.addrs)} · ${pluralStringResource(R.plurals.diag_codes, g.rows.size, g.rows.size)}", maxLines = 1)
    }
    val first = g.addrs.first()
    if (state.canEraseBlock(first)) {
        GrButton(
            Icons.Outlined.Delete, stringResource(R.string.tech_dtc_erase_confirm), { onAskErase(first) },
            Modifier.width(px(200)).height(px(BUTTON_SMALL)), enabled = state.canAct, accent = LocalGr.current.heat,
        )
    }
}

@Composable
private fun CodeRow(row: DtcRow, description: DtcDescription?) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(px(20))) {
    val p = LocalGr.current
    val zh = dtcZh(LocalContext.current)
    GrBody(row.code, Modifier.width(px(170)), maxLines = 1)
    Column(Modifier.weight(1f)) {
        GrBody(description?.let { if (zh) it.zh else it.en } ?: stringResource(R.string.diag_no_description), color = if (description != null) p.textPrimary else p.textSecondary)
        // From the manual of this model, or of similar BYD models.
        description?.let { GrNote(stringResource(if (it.level == DtcDescLevel.EXACT) R.string.diag_src_model else R.string.diag_src_similar)) }
    }
    GrNote(stringResource(dtcKindText(row.kind)), color = if (row.kind == DtcKind.NOW) p.fuel else p.caption, maxLines = 1)
}

@Composable
private fun Footer(state: DiagnosticsState, onScan: () -> Unit, onEraseAll: () -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(px(GR_GAP)), Alignment.CenterVertically) {
        val p = LocalGr.current
        val button = Modifier.width(px(300)).height(px(GR_BUTTON_H))
        GrButton(Icons.Outlined.Refresh, stringResource(if (state.scanning) R.string.tech_dtc_scanning else R.string.diag_scan), onScan, button, state.canAct, on = true)
        GrButton(Icons.Outlined.Delete, stringResource(R.string.tech_dtc_erase_all), onEraseAll, button, state.canAct && state.anyErasable, accent = p.heat)
        Column(Modifier.weight(1f).padding(start = px(14))) {
            val off = !(state.onPark || state.scanning || state.erasing)
            GrNote(stringResource(if (off) R.string.diag_not_p else R.string.diag_only_p), color = if (off) p.fuel else p.caption)
            dtcErrorText(state.scan.error)?.takeIf { state.scan.error != DtcScanError.NOT_PARK }?.let { GrNote(stringResource(it), color = p.fuel) }
            state.erase?.let(::dtcEraseOutcome)?.let { GrNote(stringResource(it), color = p.textPrimary) }
            val unread = state.summary?.unreadBlocks ?: 0
            if (unread > 0) GrNote(pluralStringResource(R.plurals.tech_dtc_unread, unread, unread), color = p.fuel)
            GrNote(stringResource(R.string.tech_dtc_note))
        }
    }

/** «Стереть ошибки?» for one block or ([blockName] null) for all: what it does, the risk, «Отмена» and «Стереть». */
@Composable
private fun EraseQuestion(blockName: String?, enabled: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) = GrQuestion(
    R.drawable.gr_ic_shield,
    if (blockName == null) stringResource(R.string.tech_dtc_erase_title_all) else stringResource(R.string.diag_erase_title_block, blockName),
    Icons.Outlined.Delete, stringResource(R.string.tech_dtc_erase_confirm), onConfirm, onDismiss, enabled, danger = true,
) {
    GrBody(stringResource(if (blockName == null) R.string.tech_dtc_erase_text_all else R.string.tech_dtc_erase_text_block))
    GrBody(stringResource(R.string.tech_dtc_erase_warning), Modifier.padding(top = px(20)), LocalGr.current.fuel)
}

private const val BUTTON_SMALL = 72

internal fun addrsText(addrs: List<Int>): String = addrs.joinToString(", ") { "0x%X".format(it) }
