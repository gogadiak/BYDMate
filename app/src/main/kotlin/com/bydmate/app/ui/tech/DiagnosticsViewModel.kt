package com.bydmate.app.ui.tech

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bydmate.app.data.dtc.DtcBlockName
import com.bydmate.app.data.dtc.DtcBlockNames
import com.bydmate.app.data.dtc.DtcDescription
import com.bydmate.app.data.dtc.DtcErasePhase
import com.bydmate.app.data.dtc.DtcErasePlan
import com.bydmate.app.data.dtc.DtcEraseState
import com.bydmate.app.data.dtc.DtcFound
import com.bydmate.app.data.dtc.DtcParser
import com.bydmate.app.data.dtc.DtcSavedScan
import com.bydmate.app.data.dtc.DtcScanPhase
import com.bydmate.app.data.dtc.DtcScanRepository
import com.bydmate.app.data.dtc.DtcScanState
import com.bydmate.app.data.dtc.DtcScanSummary
import com.bydmate.app.service.TrackingService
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
