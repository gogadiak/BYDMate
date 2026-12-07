package com.bydmate.app.ui.tech

import android.content.Context
import android.text.format.DateUtils
import com.bydmate.app.R
import com.bydmate.app.data.tpms.TpmsPhase
import com.bydmate.app.data.tpms.TpmsUiState
import com.bydmate.app.ui.home.graphite.TyrePressureUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/*
 * Lite's frame for upstream's «Датчики колёс» window (owner, 2026-12-07). Upstream opens it from the
 * «Машина» tab and feeds it that screen's whole state; Lite has no such tab, so the window gets only
 * what it reads: the tyre job, the gear and service, the live pressures and temperatures.
 */

/** Why the tyre window cannot write now; each has its own plain line in place of the buttons. */
enum class TyreWriteBlock { READING, WRITING, NO_READ, NOT_L3, NOT_PARK, BUSY }

/** What the tyre window shows. Lite runs no fault-code scan or firmware check, so nothing else holds the daemon. */
data class TyreWindowState(
    val tpms: TpmsUiState = TpmsUiState(),
    val gear: Int? = null,
    val serviceRunning: Boolean = false,
    val tirePressFL: Int? = null,
    val tirePressFR: Int? = null,
    val tirePressRL: Int? = null,
    val tirePressRR: Int? = null,
    val tyreTempFL: Int? = null,
    val tyreTempFR: Int? = null,
    val tyreTempRL: Int? = null,
    val tyreTempRR: Int? = null,
    val pressureUnit: TyrePressureUnit.Unit = TyrePressureUnit.Unit.BAR,
) {
    /** «Проверить доступ» has the write's gates: P, a running service, no tyre job. */
    val canProbeTyres: Boolean
        get() = tpms.phase == TpmsPhase.IDLE && gear == GEAR_PARK && serviceRunning

    /** Null when the window may write: a Leopard 3 shaped read, P, and no tyre job running. */
    val tyreWriteBlock: TyreWriteBlock?
        get() = when {
            tpms.phase == TpmsPhase.READING -> TyreWriteBlock.READING
            tpms.phase == TpmsPhase.WRITING -> TyreWriteBlock.WRITING
            tpms.lastRead == null -> TyreWriteBlock.NO_READ
            !tpms.canWrite -> TyreWriteBlock.NOT_L3
            gear != GEAR_PARK || !serviceRunning -> TyreWriteBlock.NOT_PARK
            else -> null
        }

    companion object {
        const val GEAR_PARK = 1
    }
}

internal const val DASH = "—"

internal const val DISABLED_ALPHA = 0.45f

/** «сегодня 14:05» or «07.12 14:05». */
internal fun dtcWhen(context: Context, at: Long): String =
    if (DateUtils.isToday(at)) {
        context.getString(R.string.tech_dtc_today, SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(at)))
    } else {
        SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(at))
    }

/** The one piece of upstream's TechPanelVisuals the window uses. */
internal object TechPanelVisuals {
    private const val TYRE_DEVIATION = 0.10

    /** A tyre more than 10 % off the mean of the others is marked. */
    fun tyreDeviates(pressures: List<Int?>): List<Boolean> {
        val known = pressures.filterNotNull()
        if (known.size < 2) return List(pressures.size) { false }
        val mean = known.sum().toDouble() / known.size
        return pressures.map { it != null && abs(it - mean) > TYRE_DEVIATION * mean }
    }
}
