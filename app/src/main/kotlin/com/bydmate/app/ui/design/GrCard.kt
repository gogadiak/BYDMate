package com.bydmate.app.ui.design

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle

/** The card radius of the mockup (SPEC §5), in mockup px: 17 dp. */
internal const val GR_CARD_RADIUS = 34f

/**
 * The card surface (SPEC §5; glass after the owner's pictures of 2026-12-30): a CardTop→CardBottom gradient under the
 * material's texture ([LocalGrMaterial]) and the light on it, a 2 px metal edge over the content (so it stays on top of a
 * photo), clipped to [radius], with a `0 24 48 −12` CardOuterGlow shadow. A [photo] card is covered by its picture: no texture, no light, a calmer edge.
 *
 * Remembered per key: a fresh drawWithCache lambda on every call would make an unequal modifier, so each recomposition
 * (the live cards recompose about once a second) would rebuild paints, paths and brushes.
 */
@Composable
fun Modifier.grCard(p: GrPalette, radius: Float = GR_CARD_RADIUS, photo: Boolean = false): Modifier {
    val material = LocalGrMaterial.current.takeIf { !photo }
    return this then remember(p, radius, material) {
        cardShadow(p, radius).clip(RoundedCornerShape(px(radius))).then(cardSurface(p, radius, material))
    }
}

private fun cardShadow(p: GrPalette, radius: Float): Modifier = Modifier.drawWithCache {
    val u = px(1).toPx()
    val spread = 12 * u
    val shadow = blurPaint(p.cardOuterGlow, 48 * u)
    val rect = Rect(Offset.Zero, size).deflate(spread).translate(0f, 24 * u)
    val r = (px(radius).toPx() - spread).coerceAtLeast(0f)
    onDrawBehind { drawNativeRoundRect(rect, r, shadow) }
}

/** [material] null: under a photo. */
private fun cardSurface(p: GrPalette, radius: Float, material: GrMaterial?): Modifier = Modifier.drawWithCache {
    val u = px(1).toPx()
    val r = px(radius).toPx()
    val fill = Brush.verticalGradient(listOf(p.cardTop, p.cardBottom))
    val texture = material?.let { materialBrush(it) }
    val light = if (material != null) size.light(0f to 0.075f, 0.38f to 0.018f, 0.6f to 0f) else null
    val rim = size.rim(if (material != null) 1f else 0.5f)
    onDrawWithContent {
        drawRect(fill)
        texture?.let { drawRect(it) }
        light?.let { drawRect(it) }
        drawContent()
        drawRim(rim, r, u)
    }
}

/* ---------------------------------------------------------------- blur helpers */

/** A native paint whose shape, or its outline [stroke] wide, is blurred like a CSS shadow / glow with blur [cssBlur] (device px). */
internal fun blurPaint(color: Color, cssBlur: Float, stroke: Float? = null): android.graphics.Paint =
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        // CSS blur B is a Gaussian with sigma B/2; BlurMaskFilter radius r has sigma 0.57735·r + 0.5.
        val radius = ((cssBlur / 2f - 0.5f) / 0.57735f).coerceAtLeast(0.5f)
        maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
        if (stroke != null) {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = stroke
        }
    }

internal fun DrawScope.drawNativeRoundRect(r: Rect, radius: Float, paint: android.graphics.Paint) {
    drawIntoCanvas { it.nativeCanvas.drawRoundRect(r.left, r.top, r.right, r.bottom, radius, radius, paint) }
}

internal fun roundRectPath(rect: Rect, radius: Float): Path =
    Path().apply { addRoundRect(RoundRect(rect, CornerRadius(radius.coerceAtLeast(0f)))) }

/** CSS `inset 0 1px 0 color`: the 1 px band along the top that the box shifted down uncovers. */
internal fun topHighlightPath(size: Size, radius: Float, u: Float): Path {
    val box = roundRectPath(Rect(Offset.Zero, size), radius)
    val shifted = roundRectPath(Rect(Offset(0f, u), size), radius)
    return Path().apply { op(box, shifted, PathOperation.Difference) }
}

/** A rounded [fill] with a 1 px [edge] along its top. Not clipped, so a glow inside may spill. Used by chips and the lit menu key. */
@Composable
internal fun Modifier.grPill(fill: Color, edge: Color, radius: Float): Modifier = this then remember(fill, edge, radius) {
    Modifier.drawWithCache {
        val r = px(radius).toPx()
        val highlight = topHighlightPath(size, r, px(1).toPx())
        onDrawBehind {
            drawRoundRect(fill, cornerRadius = CornerRadius(r))
            drawPath(highlight, edge)
        }
    }
}

/* ---------------------------------------------------------------- the lit look (owner's pictures, 2026-12-29) */

/** Where the figures, tiles and bars give light: the weight of that dashboard's big figures; null on the others. */
internal val LocalGlow = staticCompositionLocalOf<Int?> { null }

/** This text with a soft light of [color] around it, where the dashboard glows. */
@Composable
internal fun TextStyle.lit(color: Color): TextStyle =
    if (LocalGlow.current != null) copy(shadow = Shadow(color.copy(alpha = 0.6f), Offset.Zero, with(LocalDensity.current) { px(26).toPx() })) else this

/** [grTile], where the dashboard glows with a bright rim that lights both its sides. */
@Composable
internal fun Modifier.glowTile(color: Color, radius: Float = GR_TILE_R): Modifier = this then if (LocalGlow.current == null) Modifier.grTile(color) else remember(color, radius) {
    Modifier.drawWithCache {
        val u = px(1).toPx()
        val r = CornerRadius(px(radius).toPx())
        val halo = blurPaint(color.copy(alpha = 0.6f), 28 * u, stroke = 7 * u)
        val fill = Brush.verticalGradient(listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0.14f)))
        onDrawBehind {
            drawRoundRect(fill, cornerRadius = r)
            drawNativeRoundRect(Rect(Offset.Zero, size), r.x, halo)
            drawRoundRect(color.copy(alpha = 0.9f), cornerRadius = r, style = Stroke(2 * u))
        }
    }
}
