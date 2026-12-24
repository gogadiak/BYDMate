package com.bydmate.app.ui.settings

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bydmate.app.ui.theme.CardSurface
import java.io.File
import java.time.Duration
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Draws settings cards one under another into build/screenshots/[name].png (CI prints them). */
internal fun shootSettings(name: String, language: String, cards: @Composable () -> Unit) = shootScreen(name, language) {
    Column(Modifier.size(972.dp, 900.dp).background(CardSurface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { cards() }
}

internal fun shootScreen(name: String, language: String, screen: @Composable () -> Unit) {
    RuntimeEnvironment.setQualifiers("+$language")
    val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    activity.setContent { screen() }
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    val view = activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    val dir = File("build/screenshots").apply { mkdirs() }
    File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
