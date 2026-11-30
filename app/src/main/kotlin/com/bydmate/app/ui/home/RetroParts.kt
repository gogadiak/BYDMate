@file:Suppress("TooManyFunctions") // Canvas drawing of the deck door and hardware parts: many small painters by design

package com.bydmate.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.font.Font
import com.bydmate.app.R
import kotlin.math.roundToInt
import androidx.compose.ui.util.lerp
import kotlin.math.min

/*
 * A photographed cassette (see PhotoCassettes) behind a tinted deck door, shared by the retro
 * stacks.
 */

/**
 * The deck's cassette compartment: a smoked acrylic door in [frame], the photographed
 * [cassette] centred in it at its true proportions, [label] handwritten on its label. The hubs
 * (or, on a layered cassette, the whole reels) turn by [hubAngle] degrees, read at draw time so
 * spinning only redraws that layer; a layered cassette's tape packs follow [progress] (0: left
 * pack full). [caption] is engraved under the tape when the door has room for it.
 */
@Composable
fun CassetteDoor(
    label: String,
    progress: Float,
    hubAngle: () -> Float,
    modifier: Modifier = Modifier,
    cassette: PhotoCassette = CassetteRotation.current,
    frame: Color = Color(0xFF45474C),
    caption: String? = null,
) {
    val tm = rememberTextMeasurer(cacheSize = 8)
    val face = rememberHomeBitmap(cassette.face)
    val hubL = rememberHomeBitmap(cassette.hubLImage)
    val hubR = rememberHomeBitmap(cassette.hubRImage)
    val layers = cassette.layers
    val back = layers?.let { rememberHomeBitmap(it.back) }
    // Still decoding off the main thread: the empty deck door, no cassette yet.
    if (face == null || hubL == null || hubR == null) { EmptyDoor(modifier, frame); return }
    if (layers != null && back == null) { EmptyDoor(modifier, frame); return }
    Box(modifier.semantics { contentDescription = "Кассета: $label" }) {
        Canvas(Modifier.fillMaxSize()) {
            drawDoorBack()
            val (k, o) = cassetteFit()
            if (layers != null && back != null) {
                clipRect(o.x, o.y, o.x + CASSETTE_W * k, o.y + CASSETTE_H * k) {
                    drawFaceImage(back, k, o)
                    val p = progress.coerceIn(0f, 1f)
                    withTransform({ translate(o.x, o.y); scale(k, k, Offset.Zero) }) {
                        drawTapePack(cassette.hubL, lerp(layers.packMaxR, layers.packMinR, p))
                        drawTapePack(cassette.hubR, lerp(layers.packMinR, layers.packMaxR, p))
                    }
                }
            } else {
                drawFaceImage(face, k, o)
                drawHandwriting(tm, label, cassette, k, o)
                if (caption != null) drawCaption(tm, caption)
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val (k, o) = cassetteFit()
            // played side A: the tape runs left to right along the bottom, both reels turn anticlockwise
            val a = -hubAngle()
            clipRect(o.x, o.y, o.x + CASSETTE_W * k, o.y + CASSETTE_H * k) {
                drawHubPatch(hubL, o + cassette.hubL * k, k, a)
                drawHubPatch(hubR, o + cassette.hubR * k, k, a)
            }
        }
        if (layers != null) {
            Canvas(Modifier.fillMaxSize()) {
                val (k, o) = cassetteFit()
                drawFaceImage(face, k, o)
                withTransform({ translate(o.x, o.y); scale(k, k, Offset.Zero) }) { drawWindowPlastic(layers.window) }
                drawHandwriting(tm, label, cassette, k, o)
                if (caption != null) drawCaption(tm, caption)
            }
        }
        Canvas(Modifier.fillMaxSize()) { drawDoorGlass(frame) }
    }
}

@Composable
private fun EmptyDoor(modifier: Modifier, frame: Color) =
    Canvas(modifier.fillMaxSize()) { drawDoorBack(); drawDoorGlass(frame) }

/** A face-sized bitmap (stored at any width) drawn over the cassette's place in the door. */
private fun DrawScope.drawFaceImage(image: ImageBitmap, k: Float, o: Offset) = drawImage(
    image, dstOffset = IntOffset(o.x.roundToInt(), o.y.roundToInt()),
    dstSize = IntSize((CASSETTE_W * k).roundToInt(), (CASSETTE_H * k).roundToInt()),
    filterQuality = FilterQuality.Medium,
)

/** A pack of brown tape wound to radius [r] round [c] (face pixels): winding rings and a soft sheen. */
private fun DrawScope.drawTapePack(c: Offset, r: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to Color(0xFF1C130D), 0.5f to Color(0xFF3B2819), 0.85f to Color(0xFF47311F), 1f to Color(0xFF2A1C12),
            center = c, radius = r,
        ),
        r, c,
    )
    var rr = 116f
    var i = 0
    while (rr < r - 2f) {
        drawCircle(if (i % 3 == 0) Color.Black.copy(alpha = 0.16f) else Color(0xFF6B4A30).copy(alpha = 0.10f), rr, c, style = Stroke(1.4f))
        rr += 5.5f
        i++
    }
    drawCircle(
        Brush.sweepGradient(
            0f to Color.Transparent, 0.08f to Color.White.copy(alpha = 0.07f), 0.18f to Color.Transparent,
            0.58f to Color.Transparent, 0.66f to Color.White.copy(alpha = 0.05f), 0.76f to Color.Transparent, 1f to Color.Transparent,
            center = c,
        ),
        r, c,
    )
    drawCircle(Color.Black.copy(alpha = 0.5f), r, c, style = Stroke(2f))
}

/** The cassette's clear window (face pixels): a faint smoky tint and one soft reflection. */
private fun DrawScope.drawWindowPlastic(w: RoundRect) {
    val path = Path().apply { addRoundRect(w) }
    clipPath(path) {
        drawRect(Color(0xFF0A0C10).copy(alpha = 0.14f), Offset(w.left, w.top), Size(w.width, w.height))
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent, 0.35f to Color.White.copy(alpha = 0.10f), 0.5f to Color.White.copy(alpha = 0.03f), 1f to Color.Transparent,
                start = Offset(w.left, w.top), end = Offset(w.left + w.width * 0.45f, w.bottom),
            ),
            Offset(w.left, w.top), Size(w.width, w.height),
        )
        drawLine(Color.White.copy(alpha = 0.12f), Offset(w.left, w.top + 1.5f), Offset(w.right, w.top + 1.5f), 1.5f)
    }
}

/** Where the cassette sits in the door: centred, a margin all round, true aspect ratio. */
private fun DrawScope.cassetteFit(): Pair<Float, Offset> {
    val margin = min(size.width, size.height) * 0.06f
    val k = min((size.width - 2 * margin) / CASSETTE_W, (size.height - 2 * margin) / CASSETTE_H)
    val top = if (size.height - CASSETTE_H * k > 2 * margin + 20.dp.toPx()) margin * 1.2f else (size.height - CASSETTE_H * k) / 2
    return k to Offset((size.width - CASSETTE_W * k) / 2, top)
}

private fun DrawScope.drawDoorBack() {
    val r = CornerRadius(10.dp.toPx())
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF111214), Color(0xFF070708))), cornerRadius = r)
}

/** A hub patch scaled by [k], its centre on [c], turned by [angle] degrees. */
private fun DrawScope.drawHubPatch(patch: ImageBitmap, c: Offset, k: Float, angle: Float) {
    val w = (patch.width * k).roundToInt()
    val h = (patch.height * k).roundToInt()
    rotate(angle, c) {
        drawImage(
            patch, dstOffset = IntOffset((c.x - w / 2f).roundToInt(), (c.y - h / 2f).roundToInt()),
            dstSize = IntSize(w, h), filterQuality = FilterQuality.Medium,
        )
    }
}

/**
 * [text] written by hand into the cassette's label box: Caveat in the cassette's ink, as large
 * as the box allows (one line, shrunk to fit, ellipsized at the floor size), its baseline
 * tilted a little.
 */
private fun DrawScope.drawHandwriting(tm: TextMeasurer, text: String, cassette: PhotoCassette, k: Float, o: Offset) {
    val box = cassette.label
    val maxW = box.width * k
    fun layout(units: Float) = tm.measure(
        text,
        TextStyle(color = cassette.ink, fontSize = (units * k).toSp(), fontFamily = Handwriting),
        overflow = TextOverflow.Ellipsis, softWrap = false, maxLines = 1,
        constraints = Constraints(maxWidth = maxW.roundToInt()),
    )
    val full = box.height * 0.95f
    var units = full
    var l = layout(units)
    while (l.hasVisualOverflow && units > full * 0.55f) {
        units *= 0.92f
        l = layout(units)
    }
    val left = o.x + box.left * k + (maxW - l.size.width) / 2
    val top = o.y + box.top * k + (box.height * k - l.size.height) / 2
    rotate(-1.2f, Offset(left, top + l.size.height / 2f)) {
        drawText(l, topLeft = Offset(left, top))
    }
}

/** Caveat (SIL OFL, assets/licenses/caveat-OFL.txt): a handwriting face with Cyrillic. */
private val Handwriting = FontFamily(Font(R.font.caveat, FontWeight.Medium))

private fun DrawScope.drawCaption(tm: TextMeasurer, caption: String) {
    val (k, o) = cassetteFit()
    val layout = tm.measure(
        caption,
        TextStyle(color = Color(0xFF7E8187), fontSize = 10.dp.toSp(), letterSpacing = 1.dp.toSp(), fontFamily = FontFamily.SansSerif),
    )
    val y = o.y + CASSETTE_H * k + (size.height - o.y - CASSETTE_H * k - layout.size.height) / 2
    drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2, y))
}

/** The acrylic: a smoky tint over everything, one soft diagonal reflection, the door frame. */
private fun DrawScope.drawDoorGlass(frame: Color) {
    val r = CornerRadius(10.dp.toPx())
    drawRoundRect(Color(0xFF0A0C10).copy(alpha = 0.30f), cornerRadius = r)
    val glare = Path().apply {
        moveTo(size.width * 0.06f, 0f); lineTo(size.width * 0.42f, 0f)
        lineTo(size.width * 0.20f, size.height); lineTo(0f, size.height); lineTo(0f, size.height * 0.55f); close()
    }
    clipPath(Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, r)) }) {
        drawPath(
            glare,
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.10f), 0.5f to Color.White.copy(alpha = 0.03f), 1f to Color.Transparent,
                start = Offset.Zero, end = Offset(size.width * 0.4f, size.height),
            ),
        )
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent), 0f, size.height * 0.25f),
        )
    }
    val px = 1.dp.toPx()
    drawRoundRect(frame, Offset(px, px), Size(size.width - 2 * px, size.height - 2 * px), r, Stroke(2 * px))
    drawRoundRect(Color.Black.copy(alpha = 0.7f), Offset(3 * px, 3 * px), Size(size.width - 6 * px, size.height - 6 * px), CornerRadius(8.dp.toPx()), Stroke(2 * px))
}

/* ---------------------------------------------------------------- engraved key legends */

/* ---------------------------------------------------------------- fascia and key materials */

