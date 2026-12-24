package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.MockupFrame
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import kotlinx.coroutines.delay

/**
 * The Graphite pages' mockup height: the car's 1208 px content area less what a 64 dp bottom bar took (no bar any more,
 * the page has the room). A taller window stretches the page.
 */
internal const val GRAPHITE_DESIGN_H = 1080

private const val ONLINE_TICK_MS = 5_000L

/** The app's screen (owner, 2026-12-24): the [bar] stays as it is on every tab, only the [page] under it changes. */
@Composable
internal fun GraphiteFrame(bar: @Composable () -> Unit, page: @Composable () -> Unit) {
    val p = LocalGr.current
    // The bands (only where the window is taller than the car's) take the scheme's background.
    MockupFrame(GRAPHITE_DESIGN_H, p.bg) {
        Column(Modifier.fillMaxSize().grBackground(p).padding(horizontal = px(32), vertical = px(22)), Arrangement.spacedBy(px(20))) {
            bar()
            Box(Modifier.fillMaxWidth().weight(1f)) { page() }
        }
    }
}

/** The top bar as the car says, the same on every tab. */
@Composable
internal fun LiveTopBar(data: State<HomeData>, vm: GraphiteViewModel) {
    val pm25 by vm.pm25.collectAsStateWithLifecycle()
    val lang = LocalGrLang.current
    TopBar(data.value, remember(pm25, lang) { pm25Sides(pm25, lang) }, rememberOnline())
}

/**
 * Bg, plus the BgGlow radial where the variant has one: CSS `radial-gradient(1600px 900px at
 * 50% 40%, BgGlow, Bg 70%)`, i.e. an ellipse with radii 1600 × 900 reaching Bg at 70 %.
 * Also the screen background of the «Graphite» app skin (ui/skin/GraphiteSkinParts.kt).
 */
@Composable
internal fun Modifier.grBackground(p: GrPalette): Modifier = this then remember(p) { backgroundModifier(p) }

private fun backgroundModifier(p: GrPalette): Modifier = Modifier.drawWithCache {
    val u = px(1).toPx()
    val c = Offset(size.width * 0.5f, size.height * 0.4f)
    val rx = 1600 * u
    val glow = if (p.bgGlow == p.bg) null else Brush.radialGradient(0f to p.bgGlow, 0.7f to p.bg, 1f to p.bg, center = c, radius = rx)
    onDrawBehind {
        drawRect(p.bg)
        // the ellipse is wider than the frame: clip so it never paints the letterbox
        if (glow != null) clipRect { scale(1f, 900f / 1600f, pivot = c) { drawCircle(glow, radius = rx, center = c) } }
    }
}

/**
 * The car link: the transport is up and a snapshot came in recently (TrackingService keeps the
 * last one after a loss). Re-checked every few seconds while started.
 */
@Composable
private fun rememberOnline(): Boolean {
    val connected by TrackingService.vehicleDataConnected.collectAsStateWithLifecycle()
    var fresh by remember { mutableStateOf(isOnline(true, TrackingService.lastDataAtMs, System.currentTimeMillis())) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                fresh = isOnline(true, TrackingService.lastDataAtMs, System.currentTimeMillis())
                delay(ONLINE_TICK_MS)
            }
        }
    }
    return connected && fresh
}
