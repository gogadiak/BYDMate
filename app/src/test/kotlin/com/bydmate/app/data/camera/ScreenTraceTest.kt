package com.bydmate.app.data.camera

import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.diagnostics.TraceRecorder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The screen part of the trace: what took the screen and which hints were ignored. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ScreenTraceTest {

    @get:Rule val trace = TraceRecorder()

    private lateinit var monitor: CameraStateMonitor

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName(CAMERA, CAMERA_ACTIVITY))
        monitor = CameraStateMonitor(context)
    }

    // --- Field log 28.09: the camera app's parking radar overlay read as the camera ---

    @Test fun `an overlay window of the camera app is recorded as ignored once per run`() {
        repeat(3) { monitor.onForegroundHint(CAMERA, RADAR_OVERLAY) }

        // One line, no repeat counter: the overlay firing on every gesture used to fill the ring.
        assertEquals(listOf("screen hint-ignored pkg=$CAMERA class=$RADAR_OVERLAY #1"), trace.events())
        assertFalse(monitor.active.value)
    }

    @Test fun `the camera taking the screen is recorded, later hints that are no screen are ignored`() {
        monitor.onForegroundHint(CAMERA, CAMERA_ACTIVITY)
        assertTrue(monitor.active.value)

        monitor.onForegroundHint(NAVIGATOR, null) // not an activity: ignored, the camera stays
        monitor.onForegroundHint("com.android.systemui", "android.widget.FrameLayout") // never a screen

        assertEquals(
            listOf(
                "screen foreground pkg=$CAMERA class=$CAMERA_ACTIVITY src=a11y display=unknown #1",
                "screen hint-ignored pkg=$NAVIGATOR #2",
            ),
            trace.events(),
        )
        assertTrue(monitor.active.value)
    }

    private companion object {
        const val CAMERA = "com.byd.avc"
        const val CAMERA_ACTIVITY = "com.byd.avc.AvmActivity"
        const val RADAR_OVERLAY = "com.byd.avc.ui.RadarOverlayWindow"
        const val NAVIGATOR = "ru.yandex.yandexnavi"
    }
}
