package com.bydmate.app.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A repeating texture tile: [argb] row by row, non-premultiplied, white or black at some alpha. */
class TextureTile(val width: Int, val height: Int, val argb: IntArray)

/*
 * The card materials as small seamless tiles of light and dark specks at a few percent alpha,
 * repeated over the card. Pure and deterministic (fixed seeds): the same pixels on every start,
 * so screenshots compare. Built once each, lazily, by GraphiteCard.
 */
internal object GrTextures {
    const val SAND_FINE_MAX = 40
    const val HONEYCOMB_MAX = 44 // cells ≈ 17 %

    private const val WHITE = 0xFFFFFF

    private fun speck(alpha: Int, light: Boolean): Int = (alpha shl 24) or (if (light) WHITE else 0)

    /** Fine grey sand: every pixel a gaussian speck, light or dark, 160 × 160. */
    fun sandFine(): TextureTile {
        val n = 160
        val rnd = Random(7)
        val px = IntArray(n * n) {
            val g = rnd.nextGaussian().toFloat()
            speck((abs(g) * 14f).toInt().coerceIn(0, SAND_FINE_MAX), g >= 0f)
        }
        return TextureTile(n, n, px)
    }

    /**
     * Honeycomb: pointy-top hexagonal cells, darkened inside, with a faint light wall between
     * them, like a radiator grille. A Voronoi of the cell centres, so the walls meet exactly and
     * the 24 × 42 tile is seamless.
     */
    fun honeycomb(): TextureTile {
        val w = 24
        val h = 42
        val centres = buildList {
            for (j in -1..2) for (i in -1..2) {
                add(i * w.toFloat() to j * h.toFloat())
                add(i * w + w / 2f to j * h + h / 2f)
            }
        }
        return TextureTile(w, h, IntArray(w * h) {
            val line = (1.6f - wallDistance(it % w + 0.5f, it / w + 0.5f, centres)).coerceIn(0f, 1f)
            if (line > 0f) speck((HONEYCOMB_WALL * line).toInt(), light = true) else speck(HONEYCOMB_MAX, light = false)
        })
    }

    /** The distance from ([x], [y]) to the wall between its two nearest [centres]: their bisector. */
    private fun wallDistance(x: Float, y: Float, centres: List<Pair<Float, Float>>): Float {
        val byDistance = centres.map { it to (x - it.first).pow(2) + (y - it.second).pow(2) }.sortedBy { it.second }
        val (c1, d1) = byDistance[0]
        val (c2, d2) = byDistance[1]
        val gap = sqrt((c2.first - c1.first).pow(2) + (c2.second - c1.second).pow(2))
        return (d2 - d1) / (2f * gap)
    }

    private const val HONEYCOMB_WALL = 20 // ≈ 8 %
}

/** The map lines' strength: white at ≈ 12 %, a little under the brand's 16 % on a bare ground, as words stand on them here. */
internal const val TOPO_MAX = 30

/** The levels the map climbs across the tile (twice as many down it, so its bands lean as the brand's), how far the hills bend the bands, and a line's width in pixels. */
private const val TOPO_LEVELS = 7
private const val TOPO_BEND = 2.6f
private const val TOPO_LINE = 3.6f

/**
 * Topography: Flow of the owner's brandbook (2026-12-31), bands of contour lines that run round hills and here and there
 * break off. 1024² and seamless: the hills repeat, and the next tile's lines are [TOPO_LEVELS] whole levels on.
 */
internal fun topoTile(): TextureTile {
    val n = 1024
    val rnd = Random(TOPO_SEED)
    val large = hills(n, 137f, rnd)
    val small = hills(n, 69f, rnd)
    val broken = hills(n, 114f, rnd)
    val bend = FloatArray(n * n) { TOPO_BEND * (large[it] + 0.35f * small[it]) }
    fun at(x: Int, y: Int) = bend[(y and n - 1) * n + (x and n - 1)]
    val climb = TOPO_LEVELS / n.toFloat()
    return TextureTile(n, n, IntArray(n * n) { i ->
        val x = i % n
        val y = i / n
        val h = climb * (x + 2 * y) + bend[i]
        val level = Math.round(h)
        val steep = hypot(climb + (at(x + 1, y) - at(x - 1, y)) / 2f, 2 * climb + (at(x, y + 1) - at(x, y - 1)) / 2f)
        val away = abs(h - level) / steep.coerceAtLeast(1e-4f) // pixels to the nearest line
        val whole = (broken[i] + 0.9f * sin(2.4f * Math.floorMod(level, TOPO_LEVELS)) + 1.6f) / 0.5f
        val alpha = TOPO_MAX * (TOPO_LINE / 2 - away + 0.5f).coerceIn(0f, 1f) * smooth(whole.coerceIn(0f, 1f))
        (alpha.roundToInt() shl 24) or 0xFFFFFF
    })
}

private const val TOPO_SEED = 37L

/** A random relief that repeats every [n] pixels (a power of two): whole waves every way, those shorter than some [size] pixels faint. Its deviation is one. */
private fun hills(n: Int, size: Float, rnd: Random): FloatArray {
    val wave = FloatArray(n) { sin(2 * PI * it / n).toFloat() }
    fun sine(i: Int) = wave[i and n - 1]
    fun cosine(i: Int) = sine(i + n / 4)
    val reach = ceil(n / (2 * size)).toInt()
    val relief = FloatArray(n * n)
    var power = 0f
    for (across in -reach..reach) {
        val c = FloatArray(n)
        val s = FloatArray(n)
        for (down in 0..reach) {
            val high = if (across == 0 && down == 0) 0f else exp(-2 * (PI * size / n).pow(2) * (across * across + down * down)).toFloat()
            val a = high * rnd.nextGaussian().toFloat()
            val b = high * rnd.nextGaussian().toFloat()
            power += (a * a + b * b) / 2
            for (y in 0 until n) {
                c[y] += a * cosine(down * y) + b * sine(down * y)
                s[y] += b * cosine(down * y) - a * sine(down * y)
            }
        }
        for (i in relief.indices) relief[i] += c[i / n] * cosine(across * i) + s[i / n] * sine(across * i)
    }
    val deviation = sqrt(power)
    return FloatArray(n * n) { relief[it] / deviation }
}

private fun smooth(t: Float) = t * t * (3f - 2f * t)

/** The texture tile of [material], repeated; null for none. */
internal fun materialBrush(material: GrMaterial): Brush? {
    val image = when (material) {
        GrMaterial.NONE -> return null
        GrMaterial.SAND_FINE -> TextureImages.sandFine
        GrMaterial.HONEYCOMB -> TextureImages.honeycomb
        GrMaterial.TOPO -> TextureImages.topo
    }
    return ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
}

/** The material tiles as bitmaps, each built on first use and kept. */
private object TextureImages {
    val sandFine by lazy { GrTextures.sandFine().toImage() }
    val honeycomb by lazy { GrTextures.honeycomb().toImage() }
    val topo by lazy { topoTile().toImage() }

    private fun TextureTile.toImage(): ImageBitmap =
        android.graphics.Bitmap.createBitmap(argb, width, height, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

/* ---------------------------------------------------------------- glass (owner's pictures, 2026-12-30) */

/** White light on a surface from above and a little from the left: its [strengths] along the way. */
internal fun Size.light(vararg strengths: Pair<Float, Float>): Brush {
    val way = Offset(0.42f, 0.91f)
    val reach = way * ((width * way.x + height * way.y) / 2)
    return white(center - reach, center + reach, strengths.asList())
}

/** The metal edge: bright at the top left, calm in the middle, a little light at the bottom right; [strength] 1 at its full. */
internal fun Size.rim(strength: Float = 1f): Brush =
    white(Offset.Zero, Offset(width, height), listOf(0f to 0.4f * strength, 0.45f to 0.12f * strength, 1f to 0.25f * strength))

private fun white(from: Offset, to: Offset, strengths: List<Pair<Float, Float>>): Brush =
    ShaderBrush(LinearGradientShader(from, to, strengths.map { (_, alpha) -> Color.White.copy(alpha = alpha) }, strengths.map { it.first }))

/** A 2 px [rim] just inside a box of [radius]; [u] is a mockup px. */
internal fun DrawScope.drawRim(rim: Brush, radius: Float, u: Float) =
    drawRoundRect(rim, Offset(u, u), Size(size.width - 2 * u, size.height - 2 * u), CornerRadius(radius - u), style = Stroke(2 * u))
