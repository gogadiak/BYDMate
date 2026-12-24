package com.bydmate.app.ui.settings

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bydmate.app.data.update.AppRelease
import com.bydmate.app.ui.theme.CardSurface
import java.io.File
import java.time.Duration
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws every state of Settings › «Обновление» one under another into build/screenshots (CI prints them). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h900dp-xhdpi", application = Application::class)
class UpdateCardScreenshotTest {
    private val release = AppRelease("2.1.9", "BYDFriend-v2.1.9.apk", "", 17_040_681)
    private val states = listOf(
        UpdateState.Idle, UpdateState.Checking, UpdateState.UpToDate, UpdateState.Found(release), UpdateState.Loading(release, 45),
        UpdateState.Ready(release, File("x")), UpdateState.Ready(release, File("x"), moving = true), UpdateState.Failed("HTTP 404"),
    )

    @Test fun russian() = shoot("settings_update_ru", "+ru")

    @Test fun english() = shoot("settings_update_en", "+en")

    private fun shoot(name: String, language: String) {
        RuntimeEnvironment.setQualifiers(language)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            Column(Modifier.size(972.dp, 900.dp).background(CardSurface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                states.forEach { UpdateCard(it, "2.1.8") {} }
            }
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        val view = activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
