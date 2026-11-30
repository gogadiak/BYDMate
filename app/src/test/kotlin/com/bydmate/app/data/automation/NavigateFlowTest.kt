package com.bydmate.app.data.automation

import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.util.AppStrings
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric: the reasons come from the app strings, the Russian texts below are the real ones.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class NavigateFlowTest {

    private fun lang(tag: String) = LocalePreferences(ApplicationProvider.getApplicationContext()).setLanguage(tag)

    init {
        lang("ru")
    }

    @After fun restoreLanguage() = lang("ru")

    /**
     * Fake car: the «Поехали» button appears [buttonAfterMs] of waiting after the intent and
     * disappears [goneAfterMs] after the click, both measured on the fake clock the flow drives
     * through [NavigateFlow.Env.wait].
     */
    private class FakeEnv(
        val buttonAfterMs: Long? = 0L,
        val goneAfterMs: Long? = 500L,
        val sendResult: DispatchResult = DispatchResult(true),
        /** A preview from an earlier command is on screen before the intent goes out. */
        val visibleBeforeSend: Boolean = false,
        /** How long that old preview stays after the intent; null = it never leaves. */
        val staleHoldMs: Long? = 0L,
    ) : NavigateFlow.Env {
        var waits = 0
        var a11y = true
        var clickWorks = true

        var elapsed = 0L
        var sent = 0
        var clicks = 0
        var clickedAt: Long? = null
        val log = mutableListOf<String>()

        override suspend fun sendIntent(): DispatchResult {
            sent++
            return sendResult
        }

        override fun a11yConnected(): Boolean = a11y

        override fun goButtonVisible(): Boolean {
            if (sent == 0) return visibleBeforeSend
            if (visibleBeforeSend) {
                val hold = staleHoldMs ?: return true
                if (elapsed < hold) return true
            }
            val appearsAt = buttonAfterMs ?: return false
            if (elapsed < appearsAt) return false
            val clicked = clickedAt ?: return true
            val gone = goneAfterMs ?: return true
            return elapsed < clicked + gone
        }

        override fun clickGo(): Boolean {
            clicks++
            if (clickWorks) clickedAt = elapsed
            return clickWorks
        }

        override suspend fun wait(ms: Long) {
            waits++
            elapsed += ms
        }

        override fun log(line: String) {
            log += line
        }

        private val strings = AppStrings(ApplicationProvider.getApplicationContext())

        override fun text(id: Int, vararg args: Any): String = strings.get(id, *args)
    }

    @Test
    fun `no split and go false - nothing but the intent`() = runTest {
        val env = FakeEnv()

        val result = NavigateFlow(env).run(go = false, autoGoSupported = true)

        assertTrue(result.success)
        assertEquals(1, env.sent)
        assertEquals(0, env.clicks)
    }

    @Test
    fun `2gis with go true - the intent goes out, nothing is pressed`() = runTest {
        val env = FakeEnv()

        val result = NavigateFlow(env).run(go = true, autoGoSupported = false)

        assertTrue(result.success)
        assertEquals(1, env.sent)
        assertEquals(0, env.clicks)
        assertTrue(env.log.contains("auto-go: 2gis не поддерживается"))
    }

    @Test
    fun `no split and go true - waits for the route screen and presses it`() = runTest {
        val env = FakeEnv(buttonAfterMs = 1_500L)

        val result = NavigateFlow(env).run(go = true, autoGoSupported = true)

        assertTrue(result.success)
        assertEquals(1, env.clicks)
    }

    @Test
    fun `accessibility service off - honest verdict, no silent 20 second wait`() = runTest {
        val env = FakeEnv().apply { a11y = false }

        val result = NavigateFlow(env).run(go = true, autoGoSupported = true)

        assertFalse(result.success)
        assertEquals(
            "не удалось проверить маршрут: служба специальных возможностей выключена",
            result.reason,
        )
        assertEquals(0, env.clicks)
    }

    @Test
    fun `a click that leaves the button on screen is not guidance`() = runTest {
        val env = FakeEnv(goneAfterMs = null)

        val result = NavigateFlow(env).run(go = true, autoGoSupported = true)

        assertFalse(result.success)
        assertEquals("нажал Поехали, но ведение не началось", result.reason)
        assertTrue(env.log.any { it == "auto-go: click=ok gone_after=-" })
    }

    @Test
    fun `a click that does not land - honest verdict`() = runTest {
        val env = FakeEnv().apply { clickWorks = false }

        val result = NavigateFlow(env).run(go = true, autoGoSupported = true)

        assertFalse(result.success)
        assertEquals("не получилось нажать Поехали", result.reason)
    }

    @Test
    fun `an old preview on screen - the click waits for it to give way to the new route`() = runTest {
        val env = FakeEnv(visibleBeforeSend = true, staleHoldMs = 1_000L, buttonAfterMs = 2_000L)

        val result = NavigateFlow(env).run(go = true, autoGoSupported = true)

        assertTrue(result.success)
        assertEquals(1, env.clicks)
        assertTrue(env.clickedAt!! >= 2_000L)
        assertTrue(env.log.contains("auto-go: preview already on screen before the intent"))
        assertTrue(env.log.contains("auto-go: stale preview gone after 1000ms"))
    }

    @Test
    fun `every reason follows the app language`() = runTest {
        lang("en")
        suspend fun reason(env: FakeEnv) = NavigateFlow(env).run(go = true, autoGoSupported = true).reason!!

        val reasons = listOf(
            reason(FakeEnv(buttonAfterMs = null)),
            reason(FakeEnv().apply { a11y = false }),
            reason(FakeEnv().apply { clickWorks = false }),
            reason(FakeEnv(goneAfterMs = null)),
            reason(FakeEnv(visibleBeforeSend = true, staleHoldMs = null)),
        )

        reasons.forEach { assertFalse(it, it.any { c -> c in 'Ѐ'..'ӿ' }) }
    }
}
