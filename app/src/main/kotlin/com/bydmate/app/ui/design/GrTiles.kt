package com.bydmate.app.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector

/*
 * The app's controls (owner, 2026-12-24: «стиль, фон, цвет, текстура, шрифты одинаковые на всех вкладках»): the
 * dashboard, Automation, Settings and every window are built from these and the card. Sizes are mockup px.
 */

/** The gap between tiles. */
internal const val GR_GAP = 14f

private const val DISABLED_ALPHA = 0.4f

/** A lit tile: [color] at 16 % with a 2 px rim at 35 %. */
internal fun Modifier.grLitTile(color: Color): Modifier {
    val shape = RoundedCornerShape(px(GR_TILE_R))
    return background(color.copy(alpha = 0.16f), shape).border(px(2), color.copy(alpha = 0.35f), shape)
}

/** How much a control shrinks under the finger: by 8 %, a wide one by no more than [PRESS_MAX] mockup px. */
private const val PRESS_SHARE = 0.08f
private const val PRESS_MAX = 24f

/** The app's one tap: what follows in the chain shrinks while pressed and springs back; no ripple. */
@Composable
internal fun Modifier.grPress(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f), label = "press")
    return clickable(source, indication = null, enabled = enabled, onClick = onClick).graphicsLayer {
        val scale = 1f - press * minOf(PRESS_SHARE, px(PRESS_MAX).toPx() / size.width)
        scaleX = scale
        scaleY = scale
    }
}

/** The text of a tile lit in [accent]: a little lighter than its rim, for 4.5:1 on the tile's own fill. */
internal fun litInk(accent: Color): Color = lerp(accent, Color.White, 0.1f)

/** The one button: a grey tile at rest, [accent] when [on]. [content] gets its ink: the accent when lit, else the secondary text. */
@Composable
internal fun GrTile(
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = LocalGr.current.highlight,
    arrangement: Arrangement.Horizontal = Arrangement.Center,
    content: @Composable RowScope.(Color) -> Unit,
) {
    val rest = LocalGr.current.textSecondary
    Row(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .grPress(enabled, onClick)
            .then(if (!on) Modifier.grTile() else if (LocalGlow.current != null) Modifier.glowTile(accent) else Modifier.grLitTile(accent)),
        horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (on) litInk(accent) else rest
        CompositionLocalProvider(LocalContentColor provides ink) { content(ink) }
    }
}

/** A tile with a name alone: one choice of a row, lit when chosen, or an action that needs no icon. */
@Composable
internal fun GrOption(
    text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, accent: Color = LocalGr.current.highlight,
) = GrTile(on, onClick, modifier, enabled, accent) { TileText(text, it, Modifier.padding(horizontal = px(10))) }

/** An action: [icon] in the scheme's highlight and its name; [on] marks the page's main one. */
@Composable
internal fun GrButton(
    icon: ImageVector, text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, on: Boolean = false, accent: Color = LocalGr.current.highlight,
) = GrTile(on, onClick, modifier, enabled, accent) { ink ->
    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(start = px(16)).size(px(34)))
    TileText(text, if (on) ink else LocalGr.current.textPrimary, Modifier.weight(1f, fill = false).padding(start = px(12), end = px(16)))
}

/** An action known by its [icon] alone; [description] is for the reader. */
@Composable
internal fun GrIconButton(
    icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, on: Boolean = false, enabled: Boolean = true,
) = GrTile(on, onClick, modifier, enabled) { Icon(icon, description, tint = it, modifier = Modifier.size(px(36))) }

/** A setting on one tile: [icon], [title] and what it is now ([note]); lit while [on]. */
@Composable
internal fun GrToggle(
    icon: ImageVector, title: String, note: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
) = GrTile(on, onClick, modifier, enabled, arrangement = Arrangement.Start) { ink ->
    val p = LocalGr.current
    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.padding(start = px(20)).size(px(38)))
    Column(Modifier.weight(1f).padding(horizontal = px(14))) {
        FitText(title, grStyle(GrType.TILE, GrType.W_LABEL, color = p.textPrimary, tnum = false), GrType.TILE, TILE_MIN, Modifier.fillMaxWidth(), lineBox = true)
        FitText(note, grStyle(GrType.NOTE, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.NOTE, NOTE_MIN, Modifier.fillMaxWidth(), lineBox = true)
    }
}

/** Radius of every tile on the home (owner, 2026-12-10: one tile style). */
internal const val GR_TILE_R = 24f

/**
 * The one tile (owner, 2026-12-10, «все рамки в едином стиле»), radius 24: glass (his pictures, 2026-12-30), or for a
 * reading's [tint] that colour at 6 % and a 1.5 px rim at 30 %. The card and its material show through on every scheme.
 */
internal fun Modifier.grTile(tint: Color? = null): Modifier {
    if (tint == null) return then(GLASS)
    val shape = RoundedCornerShape(px(GR_TILE_R))
    return background(tint.copy(alpha = 0.06f), shape).border(px(1.5f), tint.copy(alpha = 0.30f), shape)
}

/** The light on the pane, its metal edge and a shadow round it, none of it under the pane. */
private val GLASS = Modifier.drawWithCache {
    val u = px(1).toPx()
    val r = GR_TILE_R * u
    val pane = roundRectPath(Rect(Offset.Zero, size), r)
    val shadow = blurPaint(Color.Black.copy(alpha = 0.35f), 18 * u)
    val light = size.light(0f to 0.14f, 0.55f to 0.055f, 1f to 0.035f)
    val rim = size.rim()
    onDrawBehind {
        clipPath(pane, ClipOp.Difference) { drawNativeRoundRect(Rect(Offset(0f, 8 * u), size), r, shadow) }
        drawPath(pane, light)
        drawRim(rim, r, u)
    }
}

@Composable
private fun TileText(text: String, color: Color, modifier: Modifier) =
    FitText(text, grStyle(GrType.TILE, GrType.W_LABEL, color = color, tnum = false), GrType.TILE, TILE_MIN, modifier, lineBox = true)

private const val TILE_MIN = 20f
private const val NOTE_MIN = 17f
