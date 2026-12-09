@file:Suppress("TooManyFunctions") // one small composable per part of the window

package com.bydmate.app.ui.tech

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.R
import com.bydmate.app.data.dtc.DtcBlockName
import com.bydmate.app.data.dtc.DtcBlockNames
import com.bydmate.app.data.dtc.DtcDescription
import com.bydmate.app.data.dtc.DtcErasePhase
import com.bydmate.app.data.dtc.DtcErasePlan
import com.bydmate.app.data.dtc.DtcEraseState
import com.bydmate.app.data.dtc.DtcFound
import com.bydmate.app.data.dtc.DtcKind
import com.bydmate.app.data.dtc.DtcParser
import com.bydmate.app.data.dtc.DtcSavedScan
import com.bydmate.app.data.dtc.DtcScanPhase
import com.bydmate.app.data.dtc.DtcScanRepository
import com.bydmate.app.data.dtc.DtcScanState
import com.bydmate.app.data.dtc.DtcScanSummary
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.skin.Card // fork: skin
import com.bydmate.app.ui.skin.RoundedCornerShape // fork: skin
import com.bydmate.app.ui.skin.Text // fork: skin
import com.bydmate.app.ui.theme.AccentBlue
import com.bydmate.app.ui.theme.AccentGreen
import com.bydmate.app.ui.theme.CardBorder
import com.bydmate.app.ui.theme.CardSurface
import com.bydmate.app.ui.theme.CardSurfaceElevated
import com.bydmate.app.ui.theme.NavyMid
import com.bydmate.app.ui.theme.ScaledDialogContent
import com.bydmate.app.ui.theme.SocYellow
import com.bydmate.app.ui.theme.TextMuted
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/* ---------------------------------------------------------------- «Диагностика» (owner, 2026-12-09, BYD Friend 2.0.0) */

/** What the window shows: the scan, the saved result with its descriptions, the erase, the car's gear. */
data class DiagnosticsState(
    val open: Boolean = false,
    val scan: DtcScanState = DtcScanState(),
    val summary: DtcScanSummary? = null,
    val checkedAt: Long? = null,
    val descriptions: Map<DtcFound, DtcDescription> = emptyMap(),
    val blocks: Map<Int, DtcBlockName> = emptyMap(),
    val eraseLocked: Set<Int> = emptySet(),
    val erase: DtcEraseState? = null,
    val erasedAt: Long? = null,
    val gear: Int? = null,
    val serviceRunning: Boolean = false,
) {
    val scanning: Boolean get() = scan.phase == DtcScanPhase.SCANNING
    val erasing: Boolean get() = erase?.phase == DtcErasePhase.ERASING
    val onPark: Boolean get() = gear == TyreWindowState.GEAR_PARK && serviceRunning

    /** Scan and erase need P, a running service and no other job. */
    val canAct: Boolean get() = onPark && !scanning && !erasing

    /** An erase of unknown outcome ran after the saved scan: its list may be out of date until a new scan. */
    val erasedSinceScan: Boolean get() = erasedAt != null && checkedAt != null && erasedAt >= checkedAt

    fun canEraseBlock(addr: Int): Boolean {
        val group = DtcParser.groups(summary?.found.orEmpty()).firstOrNull { addr in it.addrs }?.addrs ?: listOf(addr)
        return group.none { it in eraseLocked } && !erasedSinceScan
    }

    val anyErasable: Boolean get() = summary?.found.orEmpty().any { canEraseBlock(it.addr) }
}

/**
 * The window's model: reads the car only when «Сканировать» is tapped (no polling of its own); an
 * erase is confirmed first and runs only on P at standstill (the repository checks both again).
 */
@HiltViewModel
class DiagnosticsViewModel @Inject constructor(private val repo: DtcScanRepository) : ViewModel() {
    private val _state = MutableStateFlow(DiagnosticsState())
    val state: StateFlow<DiagnosticsState> = _state.asStateFlow()

    @Volatile private var saved: DtcSavedScan? = null

    init {
        viewModelScope.launch { repo.state.collect { s -> _state.update { it.copy(scan = s) } } }
        viewModelScope.launch { repo.eraseUpdates().collect { (e, at) -> _state.update { it.copy(erase = e, erasedAt = at) } } }
        viewModelScope.launch {
            repo.last.collect { last ->
                saved = last
                val summary = last?.let { DtcParser.summarize(it.results) }
                val blocks = last?.results.orEmpty().associate { it.addr to DtcBlockNames.identify(it.addr, it.idUds) }
                _state.update {
                    it.copy(
                        summary = summary, checkedAt = last?.at, descriptions = emptyMap(), blocks = blocks,
                        eraseLocked = last?.eraseLocked.orEmpty(),
                    )
                }
                if (summary == null) return@collect
                // The description tables load once, off the main thread; the codes show without text until then.
                val d = runCatching { repo.describe(summary) }.getOrDefault(emptyMap())
                _state.update { if (it.summary === summary) it.copy(descriptions = d) else it }
            }
        }
        viewModelScope.launch { TrackingService.lastData.collect { d -> _state.update { it.copy(gear = d?.gear) } } }
        viewModelScope.launch { TrackingService.isRunning.collect { r -> _state.update { it.copy(serviceRunning = r) } } }
    }

    fun open() = _state.update { it.copy(open = true) }
    fun close() = _state.update { it.copy(open = false) }
    fun scan() = repo.start()

    /** A confirmed «Стереть все» ([addr] null) or «Стереть ›» on a block (its whole group). */
    fun erase(addr: Int?) {
        val now = System.currentTimeMillis()
        val addrs = if (addr == null) DtcErasePlan.eligible(saved, now) else DtcErasePlan.eligibleBlock(saved, addr, now)
        repo.startErase(addrs ?: IntArray(0))
    }
}

/** The window wherever it is hosted; shown while [DiagnosticsState.open]. */
@Composable
fun DiagnosticsWindow(viewModel: DiagnosticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.open) return
    DiagnosticsDialog(state, viewModel::scan, viewModel::erase, viewModel::close)
}

/** The tyre window's frame: 1152 dp wide on the car, title row 48, two columns, the buttons at the bottom. */
@Composable
internal fun DiagnosticsDialog(state: DiagnosticsState, onScan: () -> Unit, onErase: (Int?) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    // null: no confirmation open; -1: all blocks; else the block's address.
    var confirm by remember { mutableStateOf<Int?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ScaledDialogContent {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.systemBarsPadding().widthIn(max = 1200.dp).fillMaxWidth().padding(24.dp),
            ) {
                Column(Modifier.padding(start = 22.dp, end = 12.dp, top = 8.dp, bottom = 16.dp)) {
                    Row(Modifier.fillMaxWidth().height(48.dp).padding(bottom = 0.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.diag_title), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            subtitle(context, state), color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 14.dp).weight(1f),
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.diag_close), tint = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.weight(1f, fill = false).heightIn(max = BODY_MAX)) { Body(state, onAskErase = { confirm = it }) }
                    Footer(state, onScan, onEraseAll = { confirm = -1 })
                }
            }
        }
    }
    confirm?.let { target ->
        EraseConfirmDialog(
            all = target < 0,
            blockName = if (target < 0) null else state.blocks[target]?.let { dtcBlockFull(context, it) },
            enabled = state.canAct,
            onConfirm = {
                onErase(target.takeIf { it >= 0 })
                confirm = null
            },
            onDismiss = { confirm = null },
        )
    }
}

/** The body's height limit: the window then fits the car's 604 dp screen with its frame and buttons. */
private val BODY_MAX = 420.dp

private fun subtitle(context: android.content.Context, s: DiagnosticsState): String = when {
    s.scanning -> context.getString(R.string.diag_scanning_sub)
    s.checkedAt != null && s.summary != null ->
        context.getString(R.string.diag_checked, dtcWhen(context, s.checkedAt), answeredText(context, s.summary.answered))
    else -> context.getString(R.string.diag_never)
}

@Composable
private fun Body(state: DiagnosticsState, onAskErase: (Int) -> Unit) {
    val summary = state.summary
    when {
        state.erasing && state.erase != null -> Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 18.dp, end = 10.dp)) {
            val e = state.erase
            Text(stringResource(R.string.tech_dtc_erasing, e.done, e.total), color = TextSecondary, fontSize = 13.sp)
            if (e.total > 0) {
                LinearProgressIndicator(
                    progress = { (e.done.toFloat() / e.total).coerceIn(0f, 1f) },
                    color = SocYellow, trackColor = CardBorder, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
        }
        state.scanning -> Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 18.dp, end = 10.dp)) {
            Text(
                stringResource(R.string.tech_dtc_progress, state.scan.done, state.scan.total),
                color = TextSecondary, fontSize = 13.sp,
            )
            if (state.scan.total > 0) {
                LinearProgressIndicator(
                    progress = { (state.scan.done.toFloat() / state.scan.total).coerceIn(0f, 1f) },
                    color = AccentGreen, trackColor = CardBorder,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
        }
        summary == null -> NeverScanned()
        else -> Results(state, summary, onAskErase)
    }
}

@Composable
private fun NeverScanned() {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp, end = 10.dp)
            .clip(RoundedCornerShape(17.dp)).background(NavyMid).border(1.dp, CardBorder, RoundedCornerShape(17.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.MedicalServices, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(36.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(stringResource(R.string.diag_never_title), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.diag_never_text), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

/** «Есть сейчас» on the left, «Старые» on the right; each a block box with its codes. */
@Composable
private fun Results(state: DiagnosticsState, summary: DtcScanSummary, onAskErase: (Int) -> Unit) {
    val groups = DtcParser.groups(summary.found)
    val now = groups.filter { g -> g.rows.any { it.kind == DtcKind.NOW } }
    val old = groups.filter { g -> g.rows.none { it.kind == DtcKind.NOW } }
    Row(Modifier.fillMaxWidth().padding(end = 10.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
        Column(Modifier.weight(1f)) {
            Header(stringResource(R.string.diag_now), stringResource(R.string.diag_now_sub))
            if (now.isEmpty()) EmptyBox(stringResource(R.string.diag_none_now))
            now.forEach { BlockBox(it, state, nowBox = true, onAskErase) }
        }
        Column(Modifier.weight(1f)) {
            Header(stringResource(R.string.diag_old), stringResource(R.string.diag_old_sub))
            if (old.isEmpty()) EmptyBox(stringResource(R.string.diag_none_old))
            old.forEach { BlockBox(it, state, nowBox = false, onAskErase) }
        }
    }
}

@Composable
private fun Header(title: String, sub: String) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, maxLines = 1)
        Text(sub, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun EmptyBox(text: String) {
    Box(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(17.dp)).background(NavyMid)
            .border(1.dp, CardBorder, RoundedCornerShape(17.dp)).padding(horizontal = 14.dp, vertical = 14.dp),
    ) { Text(text, color = TextSecondary, fontSize = 14.sp) }
}

/** One block: address, name, how many codes, «Стереть ›»; then each code with its description and whether it is now. */
@Composable
private fun BlockBox(g: com.bydmate.app.data.dtc.DtcBlockGroup, state: DiagnosticsState, nowBox: Boolean, onAskErase: (Int) -> Unit) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(17.dp)
    Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(shape).background(NavyMid)
            .border(1.dp, if (nowBox) SocYellow else CardBorder, shape).padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(addrsText(g.addrs), color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                dtcBlockFull(context, g.block), color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            Text(
                context.resources.getQuantityString(R.plurals.diag_codes, g.rows.size, g.rows.size),
                color = TextMuted, fontSize = 13.sp, maxLines = 1,
            )
            val first = g.addrs.first()
            if (state.canEraseBlock(first)) {
                val source = remember { MutableInteractionSource() }
                Box(
                    Modifier.padding(start = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(11.dp))
                        .clickable(enabled = state.canAct, interactionSource = source, indication = null) { onAskErase(first) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.diag_erase_block), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        color = if (state.canAct) TextSecondary else TextSecondary.copy(alpha = DISABLED_ALPHA),
                    )
                }
            }
        }
        g.rows.forEach { row ->
            val found = state.summary?.found?.firstOrNull { it.addr in g.addrs && it.row == row }
            CodeRow(row.code, row.kind, found?.let { state.descriptions[it] })
            if (row.code == KEY_CODE) KeyHint()
        }
    }
}

/** The code that is a missing smart key (a remote start), not a fault: a hint under it. */
private const val KEY_CODE = "U1166-87"

@Composable
private fun CodeRow(code: String, kind: DtcKind, description: DtcDescription?) {
    val zh = dtcZh(LocalContext.current)
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Text(code, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.width(104.dp))
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(
                description?.let { if (zh) it.zh else it.en } ?: stringResource(R.string.diag_no_description),
                color = if (description != null) TextPrimary else TextSecondary, fontSize = 14.sp, lineHeight = 19.sp,
            )
            description?.let { Text(dtcLevelText(it), color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp) }
        }
        Text(stringResource(dtcKindText(kind)), color = dtcKindColor(kind), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Where the description comes from: the manual of this model, or of similar BYD models. */
@Composable
private fun dtcLevelText(d: DtcDescription): String = stringResource(
    if (d.level == com.bydmate.app.data.dtc.DtcDescLevel.EXACT) R.string.diag_src_model else R.string.diag_src_similar,
)

@Composable
private fun KeyHint() {
    Row(Modifier.padding(top = 6.dp).fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(11.dp)).background(HINT)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(AccentBlue))
        Text(
            stringResource(R.string.tech_dtc_key_hint), color = HINT_TEXT, fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        )
    }
}

private val HINT = Color(0xFF15263A)
private val HINT_TEXT = Color(0xFFA9C8EE)

@Composable
private fun Footer(state: DiagnosticsState, onScan: () -> Unit, onEraseAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FooterButton(
            text = stringResource(if (state.scanning) R.string.tech_dtc_scanning else R.string.diag_scan),
            icon = { Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(20.dp)) },
            color = AccentGreen, enabled = state.canAct, width = 280, onClick = onScan,
        )
        Spacer(Modifier.width(10.dp))
        FooterButton(
            text = stringResource(R.string.tech_dtc_erase_all),
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(20.dp)) },
            color = SocYellow, enabled = state.canAct && state.anyErasable, width = 220, onClick = onEraseAll,
        )
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            if (state.onPark || state.scanning || state.erasing) {
                Text(stringResource(R.string.diag_only_p), color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            } else {
                Text(stringResource(R.string.diag_not_p), color = SocYellow, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            val err = dtcErrorText(state.scan.error)?.takeIf { state.scan.error != com.bydmate.app.data.dtc.DtcScanError.NOT_PARK }
            if (err != null) Text(stringResource(err), color = SocYellow, fontSize = 12.sp, lineHeight = 17.sp)
            Text(stringResource(R.string.tech_dtc_note), color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

/** A 52 dp outlined button in [color] (text, icon, rim) on the raised surface; dimmed when disabled. */
@Composable
private fun FooterButton(text: String, icon: @Composable () -> Unit, color: Color, enabled: Boolean, width: Int, onClick: () -> Unit) {
    val c = if (enabled) color else color.copy(alpha = DISABLED_ALPHA)
    val shape = RoundedCornerShape(17.dp)
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.width(width.dp).heightIn(min = 52.dp).clip(shape).background(CardSurfaceElevated).border(1.dp, c, shape)
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides c) { icon() }
        Spacer(Modifier.width(8.dp))
        Text(text, color = c, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** «Стереть ошибки во всех блоках?» / one block: what it does, the yellow risk line, «Отмена» and «Стереть». */
@Composable
private fun EraseConfirmDialog(all: Boolean, blockName: String?, enabled: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                if (all || blockName == null) stringResource(R.string.tech_dtc_erase_title_all)
                else stringResource(R.string.diag_erase_title_block, blockName),
                color = TextPrimary,
            )
        },
        text = {
            Column {
                Text(
                    stringResource(if (all) R.string.tech_dtc_erase_text_all else R.string.tech_dtc_erase_text_block),
                    color = TextSecondary, fontSize = 14.sp, lineHeight = 19.sp,
                )
                Text(stringResource(R.string.tech_dtc_erase_warning), color = SocYellow, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = {
            FooterButton(
                stringResource(R.string.tech_dtc_erase_confirm),
                { Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(20.dp)) },
                SocYellow, enabled, 160, onConfirm,
            )
        },
        dismissButton = {
            FooterButton(
                stringResource(R.string.settings_cancel_button),
                { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(20.dp)) },
                TextPrimary, true, 160, onDismiss,
            )
        },
    )
}

internal fun addrsText(addrs: List<Int>): String = addrs.joinToString(", ") { "0x%X".format(it) }
