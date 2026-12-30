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
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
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

/** The contour lines' strength: white at ≈ 9 %, as the brand's map lines on near-black. */
internal const val TOPO_MAX = 24

/**
 * Topography (owner, 2026-12-14, the DIAK background): thin antialiased contour lines of a smooth
 * three-octave height field, 1024² and seamless (the lattices wrap), so a card shows one map, not a pattern.
 */
internal fun topoTile(): TextureTile {
    val n = 1024
    val rnd = Random(14)
    val octaves = listOf(3 to 1f, 6 to 0.4f, 12 to 0.12f).map { (cells, w) -> Triple(cells, w, lattice(cells, rnd)) }
    val h = FloatArray(n * n) { i ->
        octaves.sumOf { (cells, w, lat) -> (w * noise(lat, cells, i % n, i / n, n)).toDouble() }.toFloat() * TOPO_LEVELS
    }
    fun at(x: Int, y: Int) = h[Math.floorMod(y, n) * n + Math.floorMod(x, n)]
    val px = IntArray(n * n) { i ->
        val x = i % n
        val y = i / n
        val v = h[i]
        val gx = (at(x + 1, y) - at(x - 1, y)) / 2f
        val gy = (at(x, y + 1) - at(x, y - 1)) / 2f
        val grad = sqrt(gx * gx + gy * gy).coerceAtLeast(1e-4f)
        val d = abs(v - Math.round(v)) / grad // pixels to the nearest contour
        val a = (1f - d / TOPO_HALF_WIDTH).coerceIn(0f, 1f)
        (((TOPO_MAX * a).toInt()) shl 24) or 0xFFFFFF
    }
    return TextureTile(n, n, px)
}

/** Contours across the height field's range, and the line's half width in pixels. */
private const val TOPO_LEVELS = 5f
private const val TOPO_HALF_WIDTH = 0.9f

// Value-noise helpers, kept at file level (outside GrTextures) so the object stays small (detekt TooManyFunctions).

private fun lattice(cells: Int, rnd: Random) = FloatArray(cells * cells) { rnd.nextFloat() * 2f - 1f }

/** Smooth value noise over a [cells]² lattice that wraps, sampled at pixel ([x], [y]) of an [n]² tile. */
private fun noise(lat: FloatArray, cells: Int, x: Int, y: Int, n: Int): Float {
    val fx = (x + 0.5f) * cells / n
    val fy = (y + 0.5f) * cells / n
    val x0 = floor(fx).toInt()
    val y0 = floor(fy).toInt()
    val tx = smooth(fx - x0)
    val ty = smooth(fy - y0)
    fun at(i: Int, j: Int) = lat[Math.floorMod(j, cells) * cells + Math.floorMod(i, cells)]
    val top = at(x0, y0) + (at(x0 + 1, y0) - at(x0, y0)) * tx
    val bottom = at(x0, y0 + 1) + (at(x0 + 1, y0 + 1) - at(x0, y0 + 1)) * tx
    return top + (bottom - top) * ty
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
