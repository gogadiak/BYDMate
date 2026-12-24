package com.bydmate.app.ui.settings

import android.app.Application
import com.bydmate.app.hud.HudController.Status
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws Settings › Display › «Навигация на HUD»: working, no link, a car without a HUD, switched off. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h900dp-xhdpi", application = Application::class)
class HudCardScreenshotTest {
    @Test fun russian() = shoot("ru")

    @Test fun english() = shoot("en")

    private fun shoot(language: String) = shootSettings("settings_hud_$language", language) {
        listOf(Status.ON, Status.BIND_FAILED, Status.CLUSTER_ONLY, null).forEach {
            HudCardContent(status = it, cluster = true, speedSign = true, onEnabled = {}, onCluster = {}, onSpeedSign = {})
        }
    }
}
