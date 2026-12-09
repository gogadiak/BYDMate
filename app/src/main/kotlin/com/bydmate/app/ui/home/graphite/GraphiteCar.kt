package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser

/*
 * The top-down SUV of the «Tyres» tab (owner, 2026-12-09), drawn in a 324 × 500 box. The places of
 * the four readings are kept clear of lines: front y 58…186, rear y 300…424, x 52…272.
 */

/** The drawing's own size. */
internal const val CAR_W = 324f
internal const val CAR_H = 500f

/** Where each reading's top-left (left side) or top-right (right side) sits, in the drawing's units. */
internal const val CAR_READING_X = 56f
internal val CAR_READING_Y = floatArrayOf(62f, 62f, 302f, 302f)

private val TYRE_X = floatArrayOf(6f, 286f, 6f, 286f)
private val TYRE_Y = floatArrayOf(92f, 92f, 322f, 322f)

private const val BODY =
    "M74 20 Q162 12 250 20 Q276 24 282 46 L285 84 Q296 88 297 104 L297 168 Q296 182 286 186 L286 316 Q296 320 297 334 " +
        "L297 404 Q296 418 286 422 L284 452 Q280 474 252 478 L72 478 Q44 474 40 452 L38 422 Q28 418 27 404 L27 334 " +
        "Q28 320 38 316 L38 186 Q28 182 27 168 L27 104 Q28 88 39 84 L42 46 Q48 24 74 20 Z"

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()

private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color(r, g, b, (a * 255).toInt())

/** The car's shapes, parsed once. */
private object CarShapes {
    val body = svg(BODY)
    val mirrorL = svg("M30 200 q-14 2 -18 12 q0 6 8 6 l14 -2 Z")
    val mirrorR = svg("M294 200 q14 2 18 12 q0 6 -8 6 l-14 -2 Z")
    val lightL = svg("M64 27 Q90 22 118 22")
    val lightR = svg("M260 27 Q234 22 206 22")
    val grille = svg("M150 25 l6 -3 l6 3 l6 -3 l6 3")
    val bumper = svg("M56 40 L268 40")
    val hoodCuts = svg("M88 44 L96 54 M236 44 L228 54")
    val creases = svg("M52 48 Q50 120 52 184 M272 48 Q274 120 272 184")
    val flares = svg("M30 112 Q34 136 30 160 M294 112 Q290 136 294 160 M30 342 Q34 366 30 390 M294 342 Q290 366 294 390")
    val doors = svg("M39 236 L39 300 M285 236 L285 300 M39 314 L39 318")
    val handles = svg("M35 262 l5 0 M284 262 l5 0 M35 304 l5 0 M284 304 l5 0")
    val tailLine = svg("M60 428 L264 428")
    val tailStrip = svg("M90 470 L234 470")
    val windshield = svg("M62 196 Q162 184 262 196 L252 244 Q162 234 72 244 Z")
    val glare = svg("M150 190 L120 242 M196 189 L166 239")
    val wipers = svg("M84 200 L148 196 M176 196 L240 200")
    val pillars = svg("M62 196 L46 230 L46 300 M262 196 L278 230 L278 300")
    val rack = svg("M68 256 L256 256 M68 288 L256 288")
    val rails = svg("M48 250 L48 296 M276 250 L276 296 M48 428 L48 444 M276 428 L276 444")
    val sills = svg("M46 300 L46 426 M278 300 L278 426")
    val rearGlass = svg("M74 432 Q162 440 250 432 L246 452 Q162 460 78 452 Z")

    /** A tyre's tread: nine chevrons down a 32 × 86 tyre at the origin. */
    val tread = svg(
        buildString {
            for (i in 0 until 9) {
                val y = 8 + i * 8.6f
                append("M5 $y l7 3.4 l7 -3.4 M19 $y l7 3.4 ")
            }
        },
    )
}

private val LOW_FILL = Color(0xFFF5A524)
private val LOW_EDGE = Color(0xFFFFC56B)
private val LOW_TREAD = Color(0xFF8A4B00)
private val TYRE_FILL = Color(0xFF1C2532)
private val TYRE_EDGE = Color(0xFF4A5C78)
private val TYRE_TREAD = Color(0xFF3B4B63)
private val EDGE = Color(0xFF4A5C78)
private val BODY_EDGE = Color(0xFF43536C)
private val DARK_FILL = Color(0xFF141C29)
private val METAL = Color(0xFF5B6E8C)
private val RACK = Color(0xFF3C4C65)
private val TAIL = Color(0xFFC2410C)
private val LINE = rgba(150, 175, 210, 1f)

/** Draws the car scaled to fit this scope (centred, aspect kept); [low] marks a tyre amber with a glow. */
internal fun DrawScope.drawCar(low: BooleanArray) {
    val k = minOf(size.width / CAR_W, size.height / CAR_H)
    val ox = (size.width - CAR_W * k) / 2
    val oy = (size.height - CAR_H * k) / 2
    androidx.compose.ui.graphics.drawscope.translate(ox, oy) {
        scale(k, k, pivot = Offset.Zero) {
            for (i in 0 until 4) drawTyre(TYRE_X[i], TYRE_Y[i], low.getOrElse(i) { false })
            val s = CarShapes
            drawPath(s.mirrorL, DARK_FILL)
            drawPath(s.mirrorL, EDGE, style = Stroke(1.4f))
            drawPath(s.mirrorR, DARK_FILL)
            drawPath(s.mirrorR, EDGE, style = Stroke(1.4f))
            drawPath(s.body, Brush.horizontalGradient(0f to Color(0xFF0B111B), 0.5f to Color(0xFF121A27), 1f to Color(0xFF0B111B), startX = 27f, endX = 297f))
            drawPath(s.body, BODY_EDGE, style = Stroke(1.8f))
            scale(0.965f, 0.965f, pivot = Offset(162f, 249f)) { drawPath(s.body, rgba(160, 190, 235, 0.07f), style = Stroke(6f)) }
            for (light in listOf(s.lightL, s.lightR)) {
                drawBlurred(light, Color(0xFFBFD8FF).copy(alpha = 0.85f), 3.2f, 4.4f)
                drawPath(light, Color(0xFFE8F2FF), style = Stroke(1.4f, cap = StrokeCap.Round))
            }
            drawPath(s.grille, Color(0xFF8FA3C0), style = Stroke(1.3f, join = StrokeJoin.Round))
            drawPath(s.bumper, LINE.copy(alpha = 0.14f), style = Stroke(1.2f))
            drawPath(s.hoodCuts, LINE.copy(alpha = 0.18f), style = Stroke(1.2f, cap = StrokeCap.Round))
            drawPath(s.creases, LINE.copy(alpha = 0.14f), style = Stroke(1.3f))
            drawOval(rgba(140, 170, 220, 0.035f), Offset(162f - 120f, 118f - 70f), Size(240f, 140f))
            drawPath(s.flares, rgba(170, 200, 240, 0.16f), style = Stroke(1.4f))
            drawPath(s.doors, LINE.copy(alpha = 0.14f), style = Stroke(1.2f))
            drawPath(s.handles, METAL, style = Stroke(2.4f, cap = StrokeCap.Round))
            drawPath(s.tailLine, LINE.copy(alpha = 0.14f), style = Stroke(1.2f))
            drawPath(s.tailStrip, TAIL.copy(alpha = 0.6f), style = Stroke(1.6f, cap = StrokeCap.Round))
            drawRoundRect(rgba(160, 190, 240, 0.05f), Offset(88f, 258f), Size(148f, 28f), CornerRadius(5f))
            drawRoundRect(LINE.copy(alpha = 0.16f), Offset(88f, 258f), Size(148f, 28f), CornerRadius(5f), style = Stroke(1f))
            val glass = Brush.linearGradient(
                0f to Color(0xFF1B2638), 0.55f to Color(0xFF121B29), 1f to Color(0xFF0E1520),
                start = Offset(62f, 184f), end = Offset(262f, 244f),
            )
            drawPath(s.windshield, glass)
            drawPath(s.windshield, EDGE, style = Stroke(1.5f))
            drawPath(s.glare, rgba(190, 215, 255, 0.07f), style = Stroke(10f))
            drawPath(s.wipers, METAL, style = Stroke(2f, cap = StrokeCap.Round))
            drawPath(s.pillars, LINE.copy(alpha = 0.16f), style = Stroke(1.3f))
            drawRoundRect(Color(0xFF0E1520), Offset(76f, 252f), Size(172f, 40f), CornerRadius(7f))
            drawRoundRect(LINE.copy(alpha = 0.18f), Offset(76f, 252f), Size(172f, 40f), CornerRadius(7f), style = Stroke(1.2f))
            drawPath(s.rack, RACK, style = Stroke(4f, cap = StrokeCap.Round))
            drawPath(s.rails, RACK, style = Stroke(3f, cap = StrokeCap.Round))
            drawPath(s.sills, LINE.copy(alpha = 0.12f), style = Stroke(1.2f))
            drawPath(
                s.rearGlass,
                Brush.linearGradient(
                    0f to Color(0xFF1B2638), 0.55f to Color(0xFF121B29), 1f to Color(0xFF0E1520),
                    start = Offset(74f, 432f), end = Offset(250f, 460f),
                ),
            )
            drawPath(s.rearGlass, EDGE, style = Stroke(1.4f))
            for (x in listOf(44f, 254f)) {
                drawRoundRect(TAIL.copy(alpha = 0.9f), Offset(x, 456f), Size(26f, 10f), CornerRadius(3f))
                drawRoundRect(Color(0xFFFB923C), Offset(x, 456f), Size(26f, 10f), CornerRadius(3f), style = Stroke(1f))
            }
            drawOval(DARK_FILL, Offset(162f - 46f, 482f - 15f), Size(92f, 30f))
            drawOval(EDGE, Offset(162f - 46f, 482f - 15f), Size(92f, 30f), style = Stroke(1.6f))
            drawOval(Color(0xFF33425A), Offset(162f - 30f, 482f - 8f), Size(60f, 16f), style = Stroke(1.4f))
        }
    }
}

/** One tyre at ([x], [y]), 32 × 86: fill, edge, tread and an inner rim; a low one amber with a glow. */
private fun DrawScope.drawTyre(x: Float, y: Float, low: Boolean) {
    val box = Rect(x, y, x + 32f, y + 86f)
    if (low) {
        val glow = blurPaint(LOW_FILL.copy(alpha = 0.55f), 12f) // SVG stdDeviation 6; the blur scales with the drawing
        drawIntoCanvas { it.nativeCanvas.drawRoundRect(box.left, box.top, box.right, box.bottom, 11f, 11f, glow) }
    }
    drawRoundRect(if (low) LOW_FILL else TYRE_FILL, box.topLeft, box.size, CornerRadius(11f))
    drawRoundRect(if (low) LOW_EDGE else TYRE_EDGE, box.topLeft, box.size, CornerRadius(11f), style = Stroke(1.6f))
    androidx.compose.ui.graphics.drawscope.translate(x, y) {
        drawPath(CarShapes.tread, (if (low) LOW_TREAD else TYRE_TREAD).copy(alpha = 0.9f), style = Stroke(1.6f, cap = StrokeCap.Round))
    }
    drawRoundRect(
        if (low) rgba(255, 235, 200, 0.5f) else rgba(170, 200, 240, 0.10f),
        Offset(x + 3f, y + 3f), Size(26f, 80f), CornerRadius(9f), style = Stroke(1f),
    )
}

/** A soft stroke under a line (the headlights' glow). */
private fun DrawScope.drawBlurred(path: Path, color: Color, width: Float, blur: Float) {
    val paint = blurPaint(color, blur).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = width
        strokeCap = android.graphics.Paint.Cap.ROUND
        this.color = color.toArgb()
    }
    drawIntoCanvas { it.nativeCanvas.drawPath(path.asAndroidPath(), paint) }
}
