package com.bydmate.app.ui.settings

import android.app.Application
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.data.autoservice.AdbRestoreManager
import com.bydmate.app.data.autoservice.AdbRestoreState
import com.bydmate.app.data.backup.AutoBackupPeriod
import com.bydmate.app.data.local.entity.CellSnapshotEntity
import com.bydmate.app.data.nativestack.VehicleKind
import com.bydmate.app.domain.battery.DailyV12Point
import com.bydmate.app.fork.mycar.MyCarViewModel
import com.bydmate.app.hud.HudController
import com.bydmate.app.ui.battery.BatterySectionContent
import com.bydmate.app.ui.battery.CellDay
import com.bydmate.app.ui.battery.CellHistory
import com.bydmate.app.ui.battery.V12History
import com.bydmate.app.ui.navigation.AppTabsModel
import com.bydmate.app.ui.navigation.LocalAppTabs
import com.bydmate.app.ui.theme.BYDMateTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the four settings tabs at the car's size: each must fit without scrolling. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class SettingsTabsScreenshotTest {
    private val now = 1_798_000_000_000L
    private val cells = CellHistory(
        days = listOf(18, 14, 16, 15, 12, 17, 14, 13, 15, 14).mapIndexed { i, d -> CellDay(now - (9 - i) * 86_400_000L, d) },
        latest = CellSnapshotEntity(
            timestamp = now, dayKey = "", slot = "REST", soc = 54, cellCount = 126, cellsMvBlob = ByteArray(0), tempsCBlob = ByteArray(0),
            minMv = 3290, maxMv = 3304, medianMv = 3302, deltaMv = 14, minCellIdx = 88, maxCellIdx = 3, honest = true,
        ),
    )
    private val v12 = V12History((0 until 30).map { DailyV12Point("2026-12-%02d".format(it + 1), 12.7 + (it % 4) * 0.05) }, null, 98.0)

    private val car = mockk<MyCarViewModel>(relaxed = true) {
        every { carName } returns MutableStateFlow("Leopard 5")
        every { driveKind } returns MutableStateFlow(VehicleKind.HYBRID)
        every { batteryCapacity } returns MutableStateFlow("31.8")
        every { tankCapacity } returns MutableStateFlow("83")
    }
    private val adb = mockk<AdbRestoreManager>(relaxed = true) {
        every { isSupported() } returns true
        every { isEnabled() } returns false
        every { state } returns MutableStateFlow(AdbRestoreState.Disabled)
    }
    private val settings = mockk<SettingsViewModel>(relaxed = true) {
        every { appLanguage } returns MutableStateFlow("en")
        every { fontScale } returns MutableStateFlow(1f)
        every { adbVerdict } returns MutableStateFlow(null)
        every { adbChecking } returns MutableStateFlow(false)
    }

    @Test fun russian() = shootAll("ru")

    @Test fun english() = shootAll("en")

    private fun shootAll(language: String) {
        shoot("settings_1_car_$language", language, SettingsSection.CAR) {
            CarFields(car)
            BatterySectionContent(cells, v12, onOpen = {}) {
                SettingDivider()
                WindowRow(R.string.settings_tyre_sensors_title, R.string.settings_tyre_sensors_desc)
                SettingDivider()
                WindowRow(R.string.settings_diag_title, R.string.settings_diag_desc)
            }
        }
        shoot("settings_2_hud_$language", language, SettingsSection.HUD) {
            HudCardContent(HudController.Status.ON, cluster = true, speedSign = true, onEnabled = {}, onCluster = {}, onSpeedSign = {})
            ClusterCard()
        }
        shoot("settings_3_look_$language", language, SettingsSection.APPEARANCE) { AppearanceSection(settings) }
        shoot("settings_4_app_$language", language, SettingsSection.APP) {
            SettingCard {
                UpdateRowContent(UpdateState.Idle, "2.1.8") {}
                SettingDivider()
                AutostartRow("24 Dec 08:12")
                SettingDivider()
                AdbRestoreRow(settings, adb)
            }
            SettingCard { BackupRows(SettingsUiState(autoBackupPeriod = AutoBackupPeriod.WEEKLY, autoBackupLastTs = now), settings) }
            SettingCard { WindowRow(R.string.settings_journal_title, R.string.settings_journal_desc) }
            BasedOnNotice()
        }
    }

    /** A row that opens a window of its own, without the window's view model. */
    @Composable
    private fun WindowRow(title: Int, description: Int) =
        SettingActionRow(stringResource(title), stringResource(description), stringResource(R.string.settings_open), {})

    private fun shoot(name: String, language: String, tab: SettingsSection, content: @Composable ColumnScope.() -> Unit) =
        shootScreen(name, language) {
            BYDMateTheme {
                CompositionLocalProvider(LocalAppTabs provides AppTabsModel("settings") {}) {
                    SettingsFrame(tab, "2.1.8", onSelect = {}, content)
                }
            }
        }
}
