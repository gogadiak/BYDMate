package com.bydmate.app.ui.battery

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.data.local.dao.BatterySnapshotDao
import com.bydmate.app.data.local.dao.CellSnapshotDao
import com.bydmate.app.data.remote.DiParsData
import com.bydmate.app.data.repository.CellLiveState
import com.bydmate.app.data.repository.CellSnapshotCoordinator
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.domain.battery.PackEvaluation
import com.bydmate.app.service.TrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class CellsPhase { COLLECTING, LIVE, UNAVAILABLE }

/** The cells window: the live stream, and once it is the whole pack, its verdict. */
data class LiveCells(
    val phase: CellsPhase = CellsPhase.COLLECTING,
    val cellsMv: List<Int> = emptyList(),
    val tempsC: List<Int> = emptyList(),
    val evaluation: PackEvaluation? = null,
)

/** What the section shows: the stored readings, and the live cells while the window is open (else null). */
data class BatteryUi(val cells: CellHistory, val v12: V12History, val live: LiveCells?)

/**
 * The batteries on Settings › «Машина»: the stored honest cell snapshots, the daily 12 V rows, and the live cells window. The
 * stream runs only while the window is open ([CellSnapshotCoordinator] owns it). The screen gets one value,
 * [ui], and two actions; the flows stay inside.
 */
@HiltViewModel
class BatteryViewModel @Inject constructor(
    private val coordinator: CellSnapshotCoordinator,
    cellDao: CellSnapshotDao,
    batteryDao: BatterySnapshotDao,
) : ViewModel() {

    private val cells: StateFlow<CellHistory> = cellDao.observeRecentHonest(HISTORY)
        .map(::cellHistory)
        .catch { emit(CellHistory()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), CellHistory())

    private val v12: StateFlow<V12History> = batteryDao.getAll()
        .map { v12History(it) }
        .catch { emit(V12History()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), V12History())

    private val open = MutableStateFlow(false)

    private val live: StateFlow<LiveCells> = combine(coordinator.live, TrackingService.lastData, cells) { state, data, history ->
        liveCells(state, data, history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), LiveCells())

    /** The live cells are collected only while the window is open: the poll tick would redraw the section every second. */
    @Composable
    fun ui(): BatteryUi {
        val history = cells.collectAsStateWithLifecycle().value
        val daily = v12.collectAsStateWithLifecycle().value
        val shown = if (open.collectAsStateWithLifecycle().value) live.collectAsStateWithLifecycle().value else null
        return BatteryUi(history, daily, shown)
    }

    fun openWindow() {
        open.value = true
        coordinator.openWindow()
    }

    fun closeWindow() {
        if (!open.value) return
        open.value = false
        coordinator.closeWindow()
    }

    override fun onCleared() = closeWindow()

    private companion object {
        const val HISTORY = 14
        const val STOP_MS = 5_000L
    }
}

/** The live stream judged against the live conditions; the stored history names a persistent laggard. */
internal fun liveCells(state: CellLiveState, data: DiParsData?, history: CellHistory): LiveCells {
    val snapshot = when (state) {
        is CellLiveState.Live -> state.snapshot
        is CellLiveState.Collecting -> state.snapshot
        CellLiveState.Unavailable -> return LiveCells(CellsPhase.UNAVAILABLE)
        CellLiveState.Idle -> null
    }
    val cells = snapshot?.cellsMv ?: IntArray(0)
    val temps = snapshot?.tempsC?.toList().orEmpty()
    if (state !is CellLiveState.Live) return LiveCells(CellsPhase.COLLECTING, cells.toList(), temps)
    val evaluation = CellAnalyzer.evaluate(
        cellsMv = cells,
        soc = data?.soc,
        speedKmh = data?.speed?.toDouble(),
        currentA = data?.hvCurrent,
        isCharging = data?.let(CellSnapshotCoordinator::isCharging) ?: false,
        batTempMinC = data?.minBatTemp,
        // History of another pack size says nothing about these cells.
        laggards = listOfNotNull(history.laggard?.takeIf { history.latest?.cellCount == cells.size }),
    )
    return LiveCells(CellsPhase.LIVE, cells.toList(), temps, evaluation)
}
