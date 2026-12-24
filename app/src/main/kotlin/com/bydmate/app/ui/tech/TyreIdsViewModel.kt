package com.bydmate.app.ui.tech

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.data.tpms.TpmsRepository
import com.bydmate.app.data.tpms.TpmsUiState
import com.bydmate.app.data.tpms.TyreSetName
import com.bydmate.app.service.TrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * The «Датчики колёс» window (Settings › Сервис и данные, or a tap on the «Шины» card): its open flag
 * and [window], the repository's state with the live gear, pressures and temperatures.
 */
@HiltViewModel
class TyreIdsViewModel @Inject constructor(
    private val tpmsRepository: TpmsRepository,
    settings: SettingsRepository,
) : ViewModel() {

    val tpms: StateFlow<TpmsUiState> = tpmsRepository.state

    private val window: StateFlow<TyreWindowState> = combine(
        tpmsRepository.state,
        TrackingService.lastData,
        TrackingService.isRunning,
    ) { tpms, d, running ->
        TyreWindowState(
            tpms = tpms, gear = d?.gear, serviceRunning = running,
            tirePressFL = d?.tirePressFL, tirePressFR = d?.tirePressFR,
            tirePressRL = d?.tirePressRL, tirePressRR = d?.tirePressRR,
            tyreTempFL = d?.tyreTempFL, tyreTempFR = d?.tyreTempFR,
            tyreTempRL = d?.tyreTempRL, tyreTempRR = d?.tyreTempRR,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), TyreWindowState())

    private val _open = MutableStateFlow(false)

    /** What the window shows; null while it is closed, so nothing is collected then. */
    @Composable
    fun ui(): TyreWindowState? = if (_open.collectAsStateWithLifecycle().value) window.collectAsStateWithLifecycle().value else null

    /**
     * A tap on the car with the tyre pressures: opens the window, and on P the repository reads the
     * IDs. While a fault-code scan or erase holds the daemon nothing is read; the last read shows.
     */
    fun openDialog(gear: Int?, serviceRunning: Boolean, dtcBusy: Boolean) {
        Log.i(TAG, "ui car tap gear=$gear service=$serviceRunning dtc_busy=$dtcBusy")
        _open.update { true }
        if (!dtcBusy) tpmsRepository.onWindowOpened()
    }

    fun closeDialog() {
        Log.i(TAG, "ui window closed")
        _open.update { false }
        tpmsRepository.onWindowClosed()
    }

    /** The open window saw a new sample or a job end: after an incomplete write the repository reads once on P. */
    fun onParkAgain() = tpmsRepository.onParkAgain()

    fun takeFromCar(name: TyreSetName) = tpmsRepository.takeFromCar(name)

    fun editSet(name: TyreSetName, wheel: Int, raw: String?) = tpmsRepository.editSet(name, wheel, raw)

    fun write(target: List<String?>, written: TyreSetName?, wheel: Int?, shown: List<Int?>) = tpmsRepository.write(target, written, wheel, shown)

    fun undo(shown: List<Int?>) = tpmsRepository.undoLastWrite(shown)

    fun probe() = tpmsRepository.probe()

    /** One line per step of the window the repository does not see (screens, confirmations, drags). */
    fun logStep(step: String) {
        Log.i(TAG, "ui $step")
    }

    /** Opens the window from Lite's two doors; on P the repository reads the IDs. */
    fun open() {
        val w = window.value
        openDialog(w.gear, w.serviceRunning, dtcBusy = false)
    }

    private companion object {
        const val TAG = "Tpms"
        const val STOP_MS = 5_000L
    }
}
