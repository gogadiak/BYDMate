@file:Suppress("TooManyFunctions") // the shared kit of the mockup homes: small parts, one place

package com.bydmate.app.ui.home.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min

/*
 * Shared by the mockup homes (C-Drive, Graphite): each is laid out on a 2560-wide mockup grid
 * (twice the car's 1280 dp): C-Drive 1208 tall, Graphite 1080 tall and fluid up to 1312. Everything
 * is placed on the mockup's pixel grid, converted by [K].
 */

/** Mockup pixel to dp. */
internal const val K = 0.5f

internal fun px(v: Int): Dp = (v * K).dp
internal fun px(v: Float): Dp = (v * K).dp
internal fun fs(v: Float): TextUnit = (v * K).sp

/** Placed at mockup pixel ([x], [y]) with mockup size [w] x [h]. */
internal fun Modifier.at(x: Int, y: Int, w: Int, h: Int): Modifier = offset(px(x), px(y)).size(px(w), px(h))

private val DesignW = px(2560)

/**
 * The frame of a 2560 x [designH] mockup home (1208, the car's whole content area, by default):
 * [content] is laid out on the mockup's grid (1280 dp wide) and scaled uniformly to fit,
 * letterboxed in [letterbox].
 */
@Composable
internal fun MockupFrame(
    designH: Int = 1208,
    letterbox: Color = MockupInk.Letterbox,
    fillHeight: Boolean = false, // fork: fluid height, designH..designH + 232 design px, scaled by width
    content: @Composable BoxScope.() -> Unit,
) {
    if (fillHeight) { // fork: the fluid frame; the default path below is untouched
        FluidMockupFrame(designH.toFloat(), letterbox, content)
        return
    }
    val designHDp = px(designH)
    BoxWithConstraints(Modifier.fillMaxSize().background(letterbox), contentAlignment = Alignment.Center) {
        val sw = if (constraints.hasBoundedWidth) maxWidth / DesignW else 1f
        val sh = if (constraints.hasBoundedHeight) maxHeight / designHDp else sw
        val scale = min(sw, sh)
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density * scale, 1f)) {
            Box(Modifier.size(DesignW, designHDp), content = content)
        }
    }
}

// fork: fluid frame. The mockup grows from 2560 x baseH up to 2560 x (baseH + 232) design px with the height.

private const val DESIGN_W_PX = 2560f
private const val DESIGN_MAX_EXTRA_PX = 232f

/** The fluid frame: [scale] by width, [heightPx] design px of content, [extraPx] = heightPx - the base height. */
internal data class FluidFrame(val scale: Float, val heightPx: Float, val extraPx: Float)

/**
 * The frame for an area of [maxWidthDp] x [maxHeightDp] over a [baseHPx]-px home: too short keeps
 * today's min scale; the height grows up to [baseHPx] + [maxExtraPx].
 */
internal fun fluidFrame(
    maxWidthDp: Float,
    maxHeightDp: Float,
    baseHPx: Float,
    maxExtraPx: Float = DESIGN_MAX_EXTRA_PX,
): FluidFrame {
    // a 0 x 0 (or negative) area: scale 0, no extra, as the fixed frame does (never NaN)
    if (maxWidthDp <= 0f || maxHeightDp <= 0f) return FluidFrame(0f, baseHPx, 0f)
    val sw = maxWidthDp / (DESIGN_W_PX * K)
    val sh = maxHeightDp / (baseHPx * K)
    if (sh < sw) return FluidFrame(sh, baseHPx, 0f)
    val h = (maxHeightDp / sw / K).coerceIn(baseHPx, baseHPx + maxExtraPx)
    return FluidFrame(sw, h, h - baseHPx)
}

/** The extra design px of height the fluid frame gives (0 in the fixed frame). */
internal val LocalMockupExtra = staticCompositionLocalOf { 0f }

/** Frames the area must keep one size, after the bars arrived, before the home is drawn. */
private const val SETTLE_FRAMES = 2

/** The home is drawn anyway after this long, even if the bar sizes never match. */
private const val INSETS_WAIT_MAX_MS = 600L

/**
 * True while Compose has not yet got the system-bar sizes the window already reports ([viewTop],
 * [viewBottom]; null while the view has none). With edge-to-edge the first frame sees no bars, the
 * bars arrive a frame later and the area under the home shrinks, so the fluid home would jump.
 * No bars at all (0 and 0) or unknown view insets never wait. All values are px.
 */
internal fun insetsPending(composeTop: Int, composeBottom: Int, viewTop: Int?, viewBottom: Int?): Boolean {
    if (viewTop == null || viewBottom == null) return false
    if (viewTop == 0 && viewBottom == 0) return false
    return composeTop != viewTop || composeBottom != viewBottom
}

@Composable
private fun FluidMockupFrame(baseHPx: Float, letterbox: Color, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(letterbox), contentAlignment = Alignment.Center) {
        val w = if (constraints.hasBoundedWidth) maxWidth.value else DESIGN_W_PX * K
        val h = if (constraints.hasBoundedHeight) maxHeight.value else baseHPx * K
        val frame = fluidFrame(w, h, baseHPx)
        val base = LocalDensity.current
        val bars = WindowInsets.systemBars
        val root = ViewCompat.getRootWindowInsets(LocalView.current)?.getInsets(WindowInsetsCompat.Type.systemBars())
        val pending = insetsPending(bars.getTop(base), bars.getBottom(base), root?.top, root?.bottom)
        // the first frame without the bars draws only the letterbox; once they came, the area
        // settles (the menu grows by the bottom bar a frame later) and only then the home appears
        var shown by remember { mutableStateOf(!pending) }
        LaunchedEffect(w, h, pending) {
            if (shown) return@LaunchedEffect
            if (pending) delay(INSETS_WAIT_MAX_MS) else repeat(SETTLE_FRAMES) { withFrameNanos { } }
            shown = true
        }
        if (!shown) return@BoxWithConstraints
        CompositionLocalProvider(
            LocalDensity provides Density(base.density * frame.scale, 1f),
            LocalMockupExtra provides frame.extraPx,
        ) {
            Box(Modifier.size(DesignW, px(frame.heightPx)), content = content)
        }
    }
}

/** The default inks of the shared parts: letterbox, display cyan and white, the lit-key green. */
internal object MockupInk {
    val Letterbox = Color(0xFF0B0B0C)
    val Cyan = Color(0xFF3CDDF2)
    val White = Color(0xFFECECEA)
}

/** "22°C", "−3°C" (a true minus sign) or "—". */
internal fun Int?.celsius(): String = when {
    this == null -> "—"
    this < 0 -> "−${-this}°C"
    else -> "$this°C"
}

