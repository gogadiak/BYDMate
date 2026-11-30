package com.bydmate.app.data.automation

import androidx.annotation.StringRes
import com.bydmate.app.R

/**
 * One `navigate` dispatch, able to press «Поехали» for the driver: «Поехали» is a plain text node
 * in the Navigator's a11y tree, so the route-preview screen is both the readback that the route
 * was built and the button to start guidance.
 *
 * Everything the flow touches is behind [Env]; the flow itself is pure control logic.
 */
internal class NavigateFlow(
    private val env: Env,
    private val cfg: Config = Config(),
) {

    interface Env {
        suspend fun sendIntent(): DispatchResult
        /** The accessibility service is bound — without it nothing can be read or pressed. */
        fun a11yConnected(): Boolean
        fun goButtonVisible(): Boolean
        fun clickGo(): Boolean
        suspend fun wait(ms: Long)
        fun log(line: String)
        /** A reason the driver reads, in the app language. */
        fun text(@StringRes id: Int, vararg args: Any): String
    }

    data class Config(
        val buttonTimeoutMs: Long = 20_000L,
        val pollMs: Long = 500L,
        val clickGoneTimeoutMs: Long = 5_000L,
        /** How long a preview that was already on screen gets to give way to the new route. */
        val staleGoneTimeoutMs: Long = 5_000L,
    )

    /**
     * @param go             the driver said «поехали», not «построй маршрут»: press the button.
     * @param autoGoSupported this dispatch ends on a Yandex Navigator route screen (2GIS and the
     *                        search/show modes have no «Поехали» node to wait for).
     */
    suspend fun run(go: Boolean, autoGoSupported: Boolean): DispatchResult {
        val stale = autoGoSupported && env.a11yConnected() && env.goButtonVisible()
        if (stale) env.log("auto-go: preview already on screen before the intent")
        val sent = env.sendIntent()
        if (!sent.success) return sent
        if (go && !autoGoSupported) env.log("auto-go: 2gis не поддерживается")
        val failure = if (autoGoSupported && go) awaitRoute(go, stale) else null
        return if (failure == null) sent else DispatchResult(false, failure)
    }

    /** Waits for the route screen and, when [go], presses it. Returns the reason it did not work. */
    private suspend fun awaitRoute(go: Boolean, stale: Boolean): String? {
        if (!env.a11yConnected()) {
            env.log("auto-go: служба специальных возможностей выключена")
            return env.text(R.string.dispatch_navigate_a11y_off)
        }
        if (stale && !awaitStaleGone()) {
            // The old preview never left: its «Поехали» cannot be told from the new route's.
            return if (go) env.text(R.string.dispatch_navigate_stale_route) else null
        }
        var waited = 0L
        while (waited < cfg.buttonTimeoutMs && !env.goButtonVisible()) {
            env.wait(cfg.pollMs)
            waited += cfg.pollMs
        }
        if (waited >= cfg.buttonTimeoutMs && !env.goButtonVisible()) {
            env.log("auto-go: button not found in ${cfg.buttonTimeoutMs}ms")
            return env.text(R.string.dispatch_navigate_go_not_found, cfg.buttonTimeoutMs / 1000)
        }
        env.log("auto-go: go=$go button seen after ${waited}ms")
        return if (go) pressGo() else null
    }

    /** A preview was on screen before the intent: wait for it to give way. False = it never did. */
    private suspend fun awaitStaleGone(): Boolean {
        var waited = 0L
        while (waited < cfg.staleGoneTimeoutMs && env.goButtonVisible()) {
            env.wait(cfg.pollMs)
            waited += cfg.pollMs
        }
        val gone = !env.goButtonVisible()
        env.log(
            if (gone) "auto-go: stale preview gone after ${waited}ms"
            else "auto-go: stale preview still on screen after ${waited}ms"
        )
        return gone
    }

    /** Presses «Поехали» and reads the press back: the button is gone on the guidance screen. */
    private suspend fun pressGo(): String? {
        val clicked = env.clickGo()
        var waited = 0L
        var gone = false
        while (clicked && waited < cfg.clickGoneTimeoutMs) {
            env.wait(cfg.pollMs)
            waited += cfg.pollMs
            if (!env.goButtonVisible()) {
                gone = true
                break
            }
        }
        env.log(
            "auto-go: click=${if (clicked) "ok" else "fail"} " +
                "gone_after=${if (gone) "${waited}ms" else "-"}"
        )
        return when {
            !clicked -> env.text(R.string.dispatch_navigate_go_click_failed)
            !gone -> env.text(R.string.dispatch_navigate_go_no_guidance)
            else -> null
        }
    }
}
