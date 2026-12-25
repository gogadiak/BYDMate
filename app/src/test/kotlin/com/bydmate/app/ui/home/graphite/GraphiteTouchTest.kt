package com.bydmate.app.ui.home.graphite

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.AppTabsModel
import com.bydmate.app.ui.home.LocalAppTabs
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A finger beside a control lower than 96 px still hits it: Compose widens a touch to 48 dp, as long as nothing else is there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "en-w1280dp-h604dp-xhdpi", application = Application::class)
class GraphiteTouchTest {
    @get:Rule val compose = createComposeRule()
    private val hit = mutableListOf<String>()

    @Test fun topTab() {
        compose.setContent {
            CompositionLocalProvider(LocalAppTabs provides AppTabsModel("dashboard") { hit += it }) {
                Box(Modifier.padding(px(28))) { TopBarEnd(homeSample().data, online = true) }
            }
        }
        compose.onNodeWithText("Settings").performTouchInput { click(Offset(centerX, -20f)) }
        compose.onNodeWithText("Automation").performTouchInput { click(Offset(centerX, height + 20f)) }
        assertEquals(listOf("settings", "automation"), hit)
    }

    /** The Climate card's own size; the wiper key is the last one. Between «−» and the wipers the nearer one answers. */
    @Test fun climate() {
        compose.setContent {
            Box(Modifier.padding(px(40)).width(px(324)).height(px(530))) {
                ClimateButtons(ClimateState(fan = 3, climateOn = true), {}, {}, {}, { hit += if (it) "+" else "−" }, { hit += "wiper" })
            }
        }
        compose.onAllNodes(hasClickAction()).onLast().performTouchInput { click(Offset(centerX, height + 12f)) }
        compose.onNodeWithText("+").performTouchInput { click(Offset(centerX, -12f)) }
        compose.onNodeWithText("−").performTouchInput { click(Offset(centerX, height + 6f)) }
        assertEquals(listOf("wiper", "+", "−"), hit)
    }

    /** The top bar's warning opens what it is about: a tyre its tab, the 12 V battery Settings; the lowest tyre is named. */
    @Test fun alarm() {
        val tyres = mutableStateOf(listOf<Int?>(240, 199, 251, 192))
        compose.setContent {
            CompositionLocalProvider(LocalAppTabs provides AppTabsModel("settings") { hit += it }, LocalGrLang provides GrLang.EN) {
                TopBarStart(homeSample().data.copy(tyreKpa = tyres.value), v12Low = 11.8)
            }
        }
        compose.onNodeWithText("RR 1.92 · 12 V 11.8").performTouchInput { click() }
        assertEquals(1, GraphiteLookState.tripTab)
        tyres.value = listOf(240, 242, 251, 249)
        compose.onNodeWithText("12 V min 11.8").performTouchInput { click() }
        assertEquals(listOf("dashboard", "settings"), hit)
        GraphiteLookState.selectTripTab(ApplicationProvider.getApplicationContext(), 0)
    }

    @Test fun period() {
        compose.setContent { Box(Modifier.padding(px(40))) { PeriodTabs(ChartPeriod.DAY) { hit += it.name } } }
        compose.onNodeWithText("Week").performTouchInput { click(Offset(centerX, -20f)) }
        compose.onNodeWithText("Month").performTouchInput { click(Offset(centerX, height + 20f)) }
        assertEquals(listOf("WEEK", "MONTH"), hit)
    }
}
