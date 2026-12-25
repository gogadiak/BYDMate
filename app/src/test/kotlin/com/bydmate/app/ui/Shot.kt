package com.bydmate.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.ui.design.BYDMateTheme
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.home.AppTabsModel
import com.bydmate.app.ui.home.LocalAppTabs
import com.bydmate.app.ui.home.graphite.GraphiteCardsState
import com.bydmate.app.ui.home.graphite.GraphiteFrame
import com.bydmate.app.ui.home.graphite.TopBar
import com.bydmate.app.ui.home.graphite.homeSample
import com.bydmate.app.ui.home.graphite.pmSample
import java.io.File
import java.time.Duration
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog

/** Draws [screen] in the app's theme, with the window it opened over it, into build/screenshots/[name].png (CI prints them). */
internal fun shoot(name: String, language: String = "en", screen: @Composable () -> Unit) {
    RuntimeEnvironment.setQualifiers("+$language")
    LocalePreferences(RuntimeEnvironment.getApplication()).setLanguage(language) // the rules' texts follow the saved language
    ShadowDialog.reset()
    val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    activity.setContent { BYDMateTheme(screen) }
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4))
    val page = activity.window.decorView
    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    page.draw(canvas)
    ShadowDialog.getLatestDialog()?.window?.decorView?.let { canvas.drawOver(it) }
    val dir = File("build/screenshots").apply { mkdirs() }
    File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}

/** A tab under the top [bar], as on the car: [route] is the open one. */
internal fun shootPage(name: String, lang: GrLang, route: String, bar: @Composable () -> Unit = { SampleBar(lang) }, page: @Composable () -> Unit) =
    shoot(name, lang.name.lowercase()) {
        CompositionLocalProvider(LocalAppTabs provides AppTabsModel(route) {}) { GraphiteFrame(bar, page) }
    }

/** The top bar of [state]; [extreme] gives it the widest PM2.5. */
@Composable
internal fun SampleBar(lang: GrLang, state: GraphiteCardsState = homeSample(), extreme: Boolean = false) =
    TopBar(state.data, pmSample(lang, extreme), online = true, v12Low = 11.8.takeIf { state.v12Low })

/** A dialog's window as the car shows it: in the middle, the page behind it dimmed. */
private fun Canvas.drawOver(window: View) {
    drawColor(Color.argb(DIM, 0, 0, 0))
    translate((width - window.width) / 2f, (height - window.height) / 2f)
    window.draw(this)
}

private const val DIM = 153
