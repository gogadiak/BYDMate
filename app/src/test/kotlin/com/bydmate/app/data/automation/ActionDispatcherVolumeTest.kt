package com.bydmate.app.data.automation

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.data.vehicle.VehicleApi
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

// Plain JUnit + mockk, mirrors ActionDispatcherSentryTest: setMediaVolume touches only
// AudioManager (via context).
class ActionDispatcherVolumeTest {
    private val vehicleApi = mockk<VehicleApi>(relaxed = true)
    private val helper = mockk<HelperClient>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)
    private val notificationManager = mockk<NotificationManager>(relaxed = true)
    private val audioManager = mockk<AudioManager>(relaxed = true)
    private val dispatcher: ActionDispatcher

    init {
        every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns notificationManager
        every { context.getSystemService(Context.AUDIO_SERVICE) } returns audioManager
        every { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) } returns 39
        dispatcher = testDispatcher(vehicleApi, helper, context)
    }

    private fun volume(payload: String) =
        ActionDef(command = "media_volume", displayName = "Громкость", kind = "media_volume", payload = payload)

    @Test fun `explicit set writes the music stream`() = runBlocking {
        every { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) } returns 1
        assertTrue(dispatcher.dispatch(volume("5"), null).success)
        verify(exactly = 1) { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0) }
    }

    @Test fun `relative step resolves from the current stream volume`() = runBlocking {
        every { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) } returns 10
        assertTrue(dispatcher.dispatch(volume("+3"), null).success)
        verify(exactly = 1) { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 13, 0) }
    }

    @Test fun `a step past the maximum is clamped`() = runBlocking {
        every { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) } returns 38
        assertTrue(dispatcher.dispatch(volume("+5"), null).success)
        verify(exactly = 1) { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 39, 0) }
    }
}
