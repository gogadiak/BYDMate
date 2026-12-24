package com.bydmate.app.ui.battery

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import com.bydmate.app.data.local.dao.BatterySnapshotDao
import com.bydmate.app.data.local.dao.CellSnapshotDao
import com.bydmate.app.data.repository.CellLiveState
import com.bydmate.app.data.repository.CellSnapshotCoordinator
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The BMS stream runs only while the cells window is on screen (audit of 2.1.4). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class BatteryWindowLifecycleTest {

    @Test
    fun `leaving the app with the window open stops the stream`() {
        val coordinator = mockk<CellSnapshotCoordinator>(relaxed = true) {
            every { live } returns MutableStateFlow(CellLiveState.Idle)
        }
        val vm = BatteryViewModel(
            coordinator,
            mockk<CellSnapshotDao> { every { observeRecentHonest(any()) } returns flowOf(emptyList()) },
            mockk<BatterySnapshotDao> { every { getAll() } returns flowOf(emptyList()) },
        )
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity.get().setContent { BatteriesCard(Modifier, vm) }
        idle()
        vm.openWindow()
        idle()
        verify(exactly = 0) { coordinator.closeWindow() }

        activity.pause().stop()
        idle()

        verify(exactly = 1) { coordinator.closeWindow() }
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
}
