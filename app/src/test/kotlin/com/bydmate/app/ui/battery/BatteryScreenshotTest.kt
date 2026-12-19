package com.bydmate.app.ui.battery

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bydmate.app.data.local.entity.CellSnapshotEntity
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.domain.battery.CellBlobCodec
import com.bydmate.app.domain.battery.DailyV12Point
import com.bydmate.app.domain.battery.PersistentLaggard
import com.bydmate.app.domain.battery.V12TrendAlert
import com.bydmate.app.ui.theme.CardSurface
import com.bydmate.app.ui.theme.WithAppFontScale
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/** Draws Settings › «Батарея» and the cells window at the car's size into build/screenshots (CI prints them). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class BatteryScreenshotTest {

    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    /** A Leopard 5-sized pack: 126 cells around 3 302 mV, #37 a little low, #88 well off. */
    private val cells = IntArray(126) { 3300 + (it * 7) % 5 }.also { it[36] = 3284; it[87] = 3252 }

    private val latest = CellSnapshotEntity(
        timestamp = now, dayKey = "", slot = "REST", soc = 54, cellCount = cells.size,
        cellsMvBlob = CellBlobCodec.encodeCellsMv(cells), tempsCBlob = ByteArray(0),
        minMv = 3252, maxMv = 3304, medianMv = 3302, deltaMv = 52, minCellIdx = 88, maxCellIdx = 3, honest = true,
    )

    private val history = CellHistory(
        days = listOf(18, 21, 19, 24, 22, 30, 28, 35, 41, 52).mapIndexed { i, d -> CellDay(now - (9 - i) * day, d) },
        latest = latest,
        laggard = PersistentLaggard(cellIndex1Based = 88, timesLow = 4, snapshots = 6, avgDeviationMv = -31),
    )

    private val v12 = V12History(
        days = (0 until 30).map { i ->
            DailyV12Point("2027-01-%02d".format(i + 1), if (i >= 25 && i % 2 == 1) 12.3 else if (i >= 25) 12.6 else 12.6 + (i % 3) * 0.05)
        },
        alert = V12TrendAlert(lowDays = 3, windowDays = 5, latestMinV = 12.3),
        soh = 98.0,
    )

    /** Taller than the car's screen: the section scrolls there, here it is drawn whole. */
    @Config(qualifiers = "w1280dp-h1000dp-xhdpi")
    @Test fun section() = shoot("settings_battery_ru", 972, 1000) { Section(history, v12) }

    @Test fun sectionEmpty() = shoot("settings_battery_empty_ru", 972, 604) { Section(CellHistory(), V12History()) }

    @Test fun windowLive() = shoot("battery_cells_live_ru", 1280, 604) {
        val evaluation = CellAnalyzer.evaluate(cells, soc = 54, speedKmh = 0.0, currentA = -1.2, isCharging = false, batTempMinC = 18)
        BatteryCellsPanel(LiveCells(CellsPhase.LIVE, cells.toList(), listOf(18, 19, 19, 20, 21, 20), evaluation), onClose = {})
    }

    /** The Leopard 5's real pack (owner's photo, 2.1.2): 176 cells, at the app's font scale 1.3 too. */
    @Test fun windowLeopard5() {
        val pack = IntArray(176) { 3409 + (it * 5) % 8 }
        val evaluation = CellAnalyzer.evaluate(pack, soc = 54, speedKmh = 0.0, currentA = -1.2, isCharging = false, batTempMinC = 18)
        val live = LiveCells(CellsPhase.LIVE, pack.toList(), listOf(18, 19, 20), evaluation)
        shoot("battery_cells_176_ru", 1280, 604) { BatteryCellsPanel(live, onClose = {}) }
        shoot("battery_cells_176_scale_ru", 1280, 604) { WithAppFontScale(1.3f) { BatteryCellsPanel(live, onClose = {}) } }
    }

    @Test fun windowCollecting() = shoot("battery_cells_collecting_ru", 1280, 604) {
        BatteryCellsPanel(LiveCells(CellsPhase.COLLECTING, cells.take(87).toList()), onClose = {})
    }

    @Composable
    private fun Section(cells: CellHistory, v12: V12History) {
        Column(Modifier.background(CardSurface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BatterySectionContent(cells, v12, onOpen = {})
        }
    }

    private fun shoot(name: String, widthDp: Int, heightDp: Int, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("+ru")
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { Box(Modifier.size(widthDp.dp, heightDp.dp)) { content() } }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        val view = activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
