package com.bydmate.app.data.automation

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.data.vehicle.VehicleApi
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ActionDispatcherNavigateTest {
    private val vehicleApi = mockk<VehicleApi>(relaxed = true)
    private val helper = mockk<HelperClient>(relaxed = true)
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val dispatcher = testDispatcher(vehicleApi, helper, app, appStrings = com.bydmate.app.util.AppStrings(app))

    init {
        // The fallback reasons below are asserted in Russian; another test may leave its language set.
        LocalePreferences(app).setLanguage("ru")
    }

    private fun actionDef(payload: String) =
        ActionDef(command = "", displayName = "navi", kind = "navigate", payload = payload)

    /** Dispatches [payload] and returns the result with the activity it started, if any. */
    private suspend fun open(payload: String): Pair<DispatchResult, Intent?> =
        dispatcher.dispatch(actionDef(payload), null) to shadowOf(app).nextStartedActivity

    @Test fun `with no navigator chosen the Yandex Navigator gets shortcuts, points, routes and searches`() = runTest {
        open("""{"shortcut":"home"}""").let { (res, intent) ->
            assertTrue("home: success", res.success)
            assertEquals("home: action", "ru.yandex.yandexmaps.action.ROUTE_TO_HOME_SHORTCUT", intent!!.action)
            assertEquals("home: package", "ru.yandex.yandexnavi", intent.`package`)
            assertTrue("home: new task", intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        }
        open("""{"shortcut":"work"}""").let { (res, intent) ->
            assertTrue("work: success", res.success)
            assertEquals("work: action", "ru.yandex.yandexmaps.action.ROUTE_TO_WORK_SHORTCUT", intent!!.action)
        }
        open("""{"shortcut":"dacha"}""").let { (res, intent) ->
            assertFalse("unknown shortcut: fails", res.success)
            assertEquals("unknown shortcut: no activity", null, intent)
        }
        open("""{"show":true,"lat":55.75,"lon":37.62,"label":"Кафе"}""").let { (res, intent) ->
            assertTrue("show point: success", res.success)
            assertEquals("show point: action", Intent.ACTION_VIEW, intent!!.action)
            assertTrue("show point: uri", intent.dataString!!.startsWith("yandexnavi://show_point_on_map?lat=55.75&lon=37.62"))
            assertTrue("show point: desc", intent.dataString!!.contains("desc="))
        }
        open("""{"show":true,"lat":55.75,"lon":37.62}""").let { (_, intent) ->
            assertFalse("show point without label: no desc", intent!!.dataString!!.contains("desc="))
        }
        open("""{"lat":57.0,"lon":36.0}""").let { (res, intent) ->
            assertTrue("route: success", res.success)
            assertEquals("route: uri", "yandexnavi://build_route_on_map?lat_to=57.0&lon_to=36.0", intent!!.dataString)
        }
        open("""{"query":"кафе"}""").let { (_, intent) ->
            assertTrue("search: uri", intent!!.dataString!!.startsWith("yandexnavi://map_search?text="))
        }
        val query = "аэропорт Сочи"
        open("""{"query":"$query"}""").let { (res, intent) ->
            assertTrue("search with spaces: success", res.success)
            assertEquals("search with spaces: action", Intent.ACTION_VIEW, intent!!.action)
            assertEquals("search with spaces: uri", "yandexnavi://map_search?text=${Uri.encode(query)}", intent.dataString)
        }
    }

    /** #190: the setting sends the route to 2GIS, package pinned, longitude first. */
    @Test fun `an old stored navigator choice is ignored, routes stay on the Yandex Navigator`() = runTest {
        for (old in listOf(RouteNavigatorUris.DGIS, RouteNavigatorUris.MAPS, RouteNavigatorUris.WAZE)) {
            selectNavigator(old)
            installDgis()
            installYandexMaps()
            assertEquals(old, null, dispatcher.willOpenPinned(org.json.JSONObject("""{"lat":57.0,"lon":36.0}""")))
            assertFalse(old, dispatcher.willOpenMaps(org.json.JSONObject("""{"lat":57.0,"lon":36.0}""")))
        }
    }

    // --- willOpenMaps ---

    @Test fun `willOpenMaps follows an explicit app`() {
        assertTrue("explicit app maps", dispatcher.willOpenMaps(org.json.JSONObject("""{"app":"maps"}""")))
        assertFalse("no app", dispatcher.willOpenMaps(org.json.JSONObject("""{"lat":57.0,"lon":36.0}""")))
    }

    private fun selectNavigator(value: String) {
        app.getSharedPreferences(RouteNavigatorUris.PREFS_NAME, android.content.Context.MODE_PRIVATE)
            .edit().putString(RouteNavigatorUris.KEY_ROUTE_NAVIGATOR, value).commit()
    }

    /** The dispatcher probes for 2GIS with getLaunchIntentForPackage, so the shadow needs a
     *  launcher activity for that package, not just an installed-package entry. */
    private fun installDgis() {
        val pm = shadowOf(app.packageManager)
        pm.addActivityIfNotPresent(
            android.content.ComponentName("ru.dublgis.dgismobile", "ru.dublgis.dgismobile.Main"))
        pm.addIntentFilterForActivity(
            android.content.ComponentName("ru.dublgis.dgismobile", "ru.dublgis.dgismobile.Main"),
            android.content.IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            },
        )
    }

    /** Same as [installDgis], for one of the store variants of Yandex Maps (#200). */
    private fun installYandexMaps() {
        val pm = shadowOf(app.packageManager)
        pm.addActivityIfNotPresent(
            android.content.ComponentName("ru.yandex.yandexmaps", "ru.yandex.yandexmaps.Main"))
        pm.addIntentFilterForActivity(
            android.content.ComponentName("ru.yandex.yandexmaps", "ru.yandex.yandexmaps.Main"),
            android.content.IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            },
        )
    }
}
