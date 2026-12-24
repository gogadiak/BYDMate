package com.bydmate.app.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.dtc.DtcBlock
import com.bydmate.app.data.dtc.DtcBlockName
import com.bydmate.app.data.dtc.DtcDescLevel
import com.bydmate.app.data.dtc.DtcDescription
import com.bydmate.app.data.dtc.DtcFound
import com.bydmate.app.data.dtc.DtcKind
import com.bydmate.app.data.dtc.DtcRow
import com.bydmate.app.data.dtc.DtcScanSummary
import com.bydmate.app.data.tpms.TpmsUiState
import com.bydmate.app.data.tpms.TyreSet
import com.bydmate.app.data.tpms.TyreSets
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.helper.dtc.TpmsSlotResult
import com.bydmate.app.helper.dtc.TpmsStatus
import com.bydmate.app.helper.dtc.TpmsWire
import com.bydmate.app.ui.battery.BatteryCellsWindow
import com.bydmate.app.ui.battery.CellsPhase
import com.bydmate.app.ui.battery.LiveCells
import com.bydmate.app.ui.design.GrScheme
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.home.graphite.NOW
import com.bydmate.app.ui.tech.DiagnosticsDialog
import com.bydmate.app.ui.tech.DiagnosticsState
import com.bydmate.app.ui.tech.TyreIdsActions
import com.bydmate.app.ui.tech.TyreIdsDialog
import com.bydmate.app.ui.tech.TyreWindowState
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The windows Settings opens, at the car's size. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class WindowsScreenshotTest {

    private val now = NOW

    @Before fun scheme() = GraphiteLookState.selectScheme(ApplicationProvider.getApplicationContext(), GrScheme.SOFT)

    /** The Leopard 5's pack: 184 cells around 3 302 mV, #37 a little low, #88 well off. */
    private val cells = IntArray(184) { 3300 + (it * 7) % 5 }.also { it[36] = 3284; it[87] = 3252 }

    @Test fun cells() = shoot("window_cells") {
        val evaluation = CellAnalyzer.evaluate(cells, soc = 54, speedKmh = 0.0, currentA = -1.2, isCharging = false, batTempMinC = 18)
        BatteryCellsWindow(LiveCells(CellsPhase.LIVE, cells.toList(), listOf(18, 19, 19, 20, 21, 20), evaluation)) {}
    }

    @Test fun cellsCollecting() = shoot("window_cells_collecting", "ru") {
        BatteryCellsWindow(LiveCells(CellsPhase.COLLECTING, cells.take(87).toList())) {}
    }

    private fun found(addr: Int, block: DtcBlock, code: String, kind: DtcKind) = DtcFound(addr, DtcRow(code, 0x2F, kind), DtcBlockName(block, addr))

    private val network = found(0x7A2, DtcBlock.BODY, "B1AB7-00", DtcKind.NOW)
    private val key = found(0x7A2, DtcBlock.BODY, "U1166-87", DtcKind.OLD)
    private val brakes = found(0x7D0, DtcBlock.BRAKES, "C1A60-13", DtcKind.OLD)
    private val adas = found(0x7C4, DtcBlock.ADAS, "U0415-68", DtcKind.OLD)

    private val faults = DiagnosticsState(
        open = true, checkedAt = now, gear = TyreWindowState.GEAR_PARK, serviceRunning = true,
        summary = DtcScanSummary(answered = 41, total = 60, now = 1, old = 3, pending = 0, found = listOf(network, brakes, adas)),
        descriptions = mapOf(
            network to DtcDescription("Network registration failure", "", DtcDescLevel.EXACT),
            adas to DtcDescription("Invalid data received from the anti-lock brake system control module", "", DtcDescLevel.SIMILAR),
        ),
        blocks = listOf(network, brakes, adas).associate { it.addr to it.block },
    )

    @Test fun faults() = shoot("window_faults") { DiagnosticsDialog(faults, {}, {}, {}) }

    @Test fun faultsNeverScanned() = shoot("window_faults_never", "ru") { DiagnosticsDialog(DiagnosticsState(open = true), {}, {}, {}) }

    /** The tyre block's own answers: an ID per wheel, the rear right sensor not heard, no battery record. */
    private val read = TpmsStatus(
        0, 0, "", null, byteArrayOf(0x59, 0x02, 0x09), null,
        TpmsWire.DIDS.mapIndexed { i, did ->
            val answer = byteArrayOf(0x62, (did shr 8).toByte(), did.toByte(), 0x1A, 0x2B, 0x3C, (0x4D + i).toByte(), if (i == 3) 1 else 0)
            TpmsSlotResult(did, answer.copyOf(14), null, null)
        },
        "",
    )

    private val actions = TyreIdsActions({}, { _, _, _ -> }, { _, _, _, _ -> }, {}, {}, {})

    @Test fun tyres() = shoot("window_tyres") {
        TyreIdsDialog(
            TyreWindowState(
                tpms = TpmsUiState(lastRead = read, lastReadAt = now, sets = TyreSets(winter = TyreSet(listOf("1A2B3C4D", "1A2B3C4E", "1A2B3C4F", "1A2B3C50")))),
                gear = TyreWindowState.GEAR_PARK, serviceRunning = true,
                tirePressFL = 251, tirePressFR = 253, tirePressRL = 249, tirePressRR = 214,
                tyreTempFL = 8, tyreTempFR = 9, tyreTempRL = 8, tyreTempRR = 7,
            ),
            actions, {},
        )
    }
}
