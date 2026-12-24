package com.bydmate.app.ui.settings

import android.app.Application
import com.bydmate.app.data.update.AppRelease
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws every state of Settings › «Обновление». */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h900dp-xhdpi", application = Application::class)
class UpdateCardScreenshotTest {
    private val release = AppRelease("2.1.9", "BYDFriend-v2.1.9.apk", "", 17_040_681)
    private val states = listOf(
        UpdateState.Idle, UpdateState.Checking, UpdateState.UpToDate, UpdateState.Found(release), UpdateState.Loading(release, 45),
        UpdateState.Ready(release, File("x")), UpdateState.Ready(release, File("x"), moving = true), UpdateState.Failed("HTTP 404"),
    )

    @Test fun russian() = shoot("ru")

    @Test fun english() = shoot("en")

    private fun shoot(language: String) =
        shootSettings("settings_update_$language", language) { SettingCard { states.forEach { UpdateRowContent(it, "2.1.8") {} } } }
}
