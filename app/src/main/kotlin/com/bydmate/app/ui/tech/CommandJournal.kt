package com.bydmate.app.ui.tech

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.R
import com.bydmate.app.data.local.dao.TripDao
import com.bydmate.app.data.local.dao.VehicleWriteLogDao
import com.bydmate.app.data.nativestack.FidCatalogManager
import com.bydmate.app.data.vehicle.ChannelTrace
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.data.vehicle.RearSeat
import com.bydmate.app.data.vehicle.RearSeatHeat
import com.bydmate.app.data.vehicle.WriteAllowlist
import com.bydmate.app.hud.HudController
import com.bydmate.app.hud.HudManeuverJournal
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.design.GrIconButton
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrSection
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/*
 * Temporary «Журнал» (BYD Friend 2.0.2, to be removed once the wiper exit and the trip fuel are
 * understood): raw values the car reports now, what the climate buttons, wipers and rear seats
 * sent and read back, the arrows sent to the glass, the last writes and the fuel counters of the last trips. Read only.
 */

/** One «name — value» line of the live block. */
data class JournalValue(val name: String, val value: String)

data class JournalState(
    val open: Boolean = false,
    val live: List<JournalValue> = emptyList(),
    val trace: List<String> = emptyList(),
    val writes: List<String> = emptyList(),
    val trips: List<String> = emptyList(),
    val arrows: List<String> = emptyList(),
)

@HiltViewModel
class CommandJournalViewModel @Inject constructor(
    private val writeLog: VehicleWriteLogDao,
    private val trips: TripDao,
    private val helper: HelperClient,
    private val hud: HudController,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _state = MutableStateFlow(JournalState())
    val state: StateFlow<JournalState> = _state.asStateFlow()

    fun open() {
        _state.update { it.copy(open = true) }
        refresh()
    }

    fun close() = _state.update { it.copy(open = false) }

    fun refresh() {
        viewModelScope.launch {
            val time = SimpleDateFormat("dd.MM HH:mm:ss", Locale.ROOT)
            _state.update {
                it.copy(
                    live = live(),
                    trace = ChannelTrace.snapshot().map { l -> "${time.format(Date(l.ts))}  ${l.text}" },
                    writes = guarded { writeLog.getLatest(WRITES) }.orEmpty().map { w ->
                        "${time.format(Date(w.ts))}  ${w.actionName} = ${w.requested}  " + writeResult(w.status, w.readback, w.error)
                    },
                    trips = guarded { trips.getRecent(TRIPS).first() }.orEmpty().map { t ->
                        "${time.format(Date(t.startTs))}  ${num(t.distanceKm)} км  на бензине ${num(t.hevKm)} км  " +
                            "счётчик топлива ${num(t.fuelTotalStart)} → ${num(t.fuelTotalEnd)}  литры ${num(t.fuelLiters)}"
                    },
                    // The newest first: where each arrow of the glass was read and what was sent (owner, 2026-12-23).
                    arrows = listOf(hudLine(), "маршрут: ${NavGuidanceHub.routeSummary()}") + HudManeuverJournal(context.getSharedPreferences(HudController.PREFS_NAME, Context.MODE_PRIVATE)).lines().asReversed(),
                )
            }
        }
    }

    /** The output as a whole: a glass that froze is told from frames that stopped. */
    private fun hudLine(): String {
        val d = hud.counters() ?: return "HUD выключен"
        val ago = if (d.lastFrameTs == 0L) "—" else "${(System.currentTimeMillis() - d.lastFrameTs) / MS_PER_S} с назад"
        return "приборка ${if (hud.isClusterEnabled()) "вкл" else "выкл"}, ${hud.status.value}, кадров ${d.framesSent}, последний $ago, rc=${d.lastRc}, ошибок ${d.nonZeroRcCount}"
    }

    private suspend fun live(): List<JournalValue> {
        val d = TrackingService.lastData.value
        val catalog = guarded { FidCatalogManager.readCachedCatalog(context) }
        val defrostName = catalog?.fidOf("Ac.AC_DEFROST_REAR_STATE")
        val out = mutableListOf(
            JournalValue("Счётчик топлива (всего), л", num(d?.fuelTotalL)),
            JournalValue("Бак, %", d?.fuelPercent?.toString() ?: "—"),
            JournalValue("Пробег на бензине, км", d?.mileageHevKm?.toString() ?: "—"),
            JournalValue(
                "Обогрев стекла (${if (defrostName != null) "из каталога" else "fid BYD"})",
                raw(AC_DEV, defrostName ?: DEFROST_FID),
            ),
            JournalValue(
                "Дворники: есть / состояние",
                "${raw(WriteAllowlist.WIPER_DEV, WriteAllowlist.WIPER_SERVICE_HAS_FID)} / " +
                    raw(WriteAllowlist.WIPER_DEV, WriteAllowlist.WIPER_SERVICE_STATE_FID),
            ),
        )
        for (seat in RearSeat.entries) {
            val side = if (seat == RearSeat.LEFT) "левое" else "правое"
            val addr = RearSeatHeat.addresses(catalog, seat)
            out += JournalValue(
                "Заднее $side: состояние",
                if (addr == null) "нет в каталоге"
                else raw(RearSeatHeat.READ_DEV, addr.stateFid),
            )
        }
        out += ventLines(catalog)
        val winner = guarded {
            context.getSharedPreferences("seat_channel", Context.MODE_PRIVATE).all.entries.joinToString { "${it.key}=${it.value}" }
        }
        out += JournalValue("Канал передних сидений", winner?.ifEmpty { "—" } ?: "—")
        return out
    }

    /** Seat ventilation (2.1.3): the state fids the vent buttons read, front and rear. */
    private suspend fun ventLines(catalog: com.bydmate.app.data.nativestack.FidCatalog?): List<JournalValue> {
        val front = listOf(
            "Обдув водителя" to com.bydmate.app.data.vehicle.FrontSeatState.stateFid(catalog, com.bydmate.app.data.vehicle.SeatGroup.DRIVER_VENT),
            "Обдув пассажира" to com.bydmate.app.data.vehicle.FrontSeatState.stateFid(catalog, com.bydmate.app.data.vehicle.SeatGroup.PASSENGER_VENT),
        )
        val rear = RearSeat.entries.map {
            "Обдув заднего ${if (it == RearSeat.LEFT) "левого" else "правого"}" to
                RearSeatHeat.addresses(catalog, it, com.bydmate.app.data.vehicle.RearSeatFunction.VENT)?.stateFid
        }
        return (front + rear).map { (name, fid) ->
            JournalValue("$name: fid / значение", fid?.let { "$it / ${raw(com.bydmate.app.data.vehicle.FrontSeatState.READ_DEV, it)}" } ?: "нет в каталоге")
        }
    }

    /**
     * The audit row's end. The write path logs every write twice: a pending row (status −2, «attempt») right before
     * it is sent, then its result — the pending row is no error (owner's photos, 2.1.3, read it as one).
     */
    private fun writeResult(status: Int, readback: Int?, error: String?): String =
        if (status == PENDING) "отправлено"
        else "прочитано ${readback ?: "—"}  " + (if (status == 0) "OK" else "ошибка") + (error?.let { "  $it" } ?: "")

    private suspend fun raw(dev: Int, fid: Int): String = guarded { helper.read(dev, fid) }?.toString() ?: "—"

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // a diagnostics read that fails shows «—»
    private suspend fun <T> guarded(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun num(v: Double?): String = v?.let { String.format(Locale.ROOT, "%.1f", it) } ?: "—"

    private companion object {
        const val AC_DEV = 1000
        const val DEFROST_FID = 1128267825
        const val WRITES = 30
        const val TRIPS = 5
        const val PENDING = -2
        const val MS_PER_S = 1_000L
    }
}

@Composable
fun CommandJournalWindow(viewModel: CommandJournalViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.open) return
    GrWindow(
        R.drawable.gr_ic_clock, "Журнал", viewModel::close,
        aside = {
            GrNote("сфотографируйте и пришлите", maxLines = 1)
            GrIconButton(Icons.Outlined.Refresh, "Обновить", viewModel::refresh, Modifier.size(px(100), px(72)))
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(4))) {
            GrSection("Сейчас")
            state.live.forEach { v ->
                Row {
                    GrNote(v.name, Modifier.width(px(760)))
                    GrNote(v.value, color = LocalGr.current.textPrimary)
                }
            }
            Lines("Кнопки, дворники, задние сиденья", state.trace)
            Lines("Стрелки на стекле (HUD)", state.arrows)
            Lines("Последние поездки", state.trips)
            Lines("Команды машине", state.writes)
        }
    }
}

@Composable
private fun Lines(title: String, lines: List<String>) {
    GrSection(title, Modifier.padding(top = px(20)))
    lines.ifEmpty { listOf("пусто") }.forEach { GrNote(it, color = LocalGr.current.textSecondary) }
}
