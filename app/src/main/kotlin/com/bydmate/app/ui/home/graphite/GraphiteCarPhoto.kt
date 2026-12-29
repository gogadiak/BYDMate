package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import com.bydmate.app.R
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- the car from above and its tyres (owner's picture, 2026-12-29) */

/** The picture's size, mockup px. */
internal const val CAR_PHOTO_W = 659
internal const val CAR_PHOTO_H = 1026

/** Where the picture shows the tyres (FL, FR, RL, RR) and the mirrors. */
private val TYRES = listOf(Rect(4f, 172f, 50f, 350f), Rect(603f, 172f, 650f, 350f), Rect(4f, 643f, 50f, 826f), Rect(603f, 643f, 650f, 826f))
private val MIRRORS = listOf(Rect(16f, 378f, 66f, 440f), Rect(588f, 378f, 638f, 440f))

/** The car; a [low] tyre and, while they [heat], the mirrors glow orange: the same picture once more, tinted. */
@Composable
internal fun CarFromAbove(low: BooleanArray, heat: Boolean, modifier: Modifier) {
    val car = ImageBitmap.imageResource(R.drawable.gr_car_top)
    val hot = LocalGr.current.fuel
    val lit = TYRES.filterIndexed { i, _ -> low[i] } + if (heat) MIRRORS else emptyList()
    Spacer(
        modifier.drawWithCache {
            val u = size.width / CAR_PHOTO_W
            val all = IntSize(size.width.roundToInt(), size.height.roundToInt())
            val tint = ColorFilter.colorMatrix(glowMatrix(hot))
            val halo = blurPaint(hot.copy(alpha = 0.6f), 40f * u)
            onDrawBehind {
                for (r in lit) drawIntoCanvas { it.nativeCanvas.drawRoundRect(r.left * u, r.top * u, r.right * u, r.bottom * u, 12 * u, 12 * u, halo) }
                drawImage(car, dstSize = all)
                for (r in lit) clipRect(r.left * u, r.top * u, r.right * u, r.bottom * u) { drawImage(car, dstSize = all, colorFilter = tint) }
            }
        },
    )
}

/** The picture's light in shades of [color]. */
private fun glowMatrix(color: Color): ColorMatrix = ColorMatrix(
    floatArrayOf(color.red, color.green, color.blue).flatMap { c -> listOf(0.51f * c, 1f * c, 0.19f * c, 0f, 38f * c) }.toFloatArray() + floatArrayOf(0f, 0f, 0f, 1f, 0f),
)

/** Tyre [i] by its wheel: the pressure and the temperature, on the outer side; a [low] one on an orange plate at the wheel. A tap opens «Tyre sensors». */
@Composable
internal fun Tyre(d: HomeData, i: Int, low: Boolean) {
    val p = LocalGr.current
    val left = i % 2 == 0
    val open = LocalOpenTyres.current
    val tap = if (open != null) Modifier.grPress(onClick = open) else Modifier
    val top = if (i < 2) 254 else 728
    if (!low) {
        TyreFigures(d, i, p.textPrimary, Modifier.at(if (left) 34 else 996, top, 270).then(tap))
        return
    }
    val ink = lerp(p.fuel, Color.White, 0.45f)
    val glass = listOf(p.fuel.copy(alpha = 0.45f), lerp(p.cardBottom, p.fuel, 0.2f))
    val shape = if (left) RoundedCornerShape(topStart = px(GR_TILE_R), bottomStart = px(GR_TILE_R)) else RoundedCornerShape(topEnd = px(GR_TILE_R), bottomEnd = px(GR_TILE_R))
    Row(
        Modifier.at(if (left) 34 else 974, top - 16, 292, 124).then(tap)
            .background(Brush.horizontalGradient(if (left) glass.reversed() else glass), shape).border(px(3), p.fuel, shape).padding(horizontal = px(24)),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        val warning = @Composable { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = ink, modifier = Modifier.size(px(48))) }
        if (left) warning()
        TyreFigures(d, i, ink, Modifier)
        if (!left) warning()
    }
}

@Composable
private fun TyreFigures(d: HomeData, i: Int, color: Color, modifier: Modifier) {
    val lang = LocalGrLang.current
    val small = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = LocalGr.current.caption)
    Column(modifier, horizontalAlignment = if (i % 2 == 0) Alignment.End else Alignment.Start) {
        Row {
            Text(tyreBarText(d.tyreKpa.getOrNull(i), lang), Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = color))
            Text(stringResource(R.string.home_gr_bar), Modifier.padding(start = px(10)).alignByBaseline(), maxLines = 1, softWrap = false, style = small)
        }
        Text(grDeg(d.tyreC.getOrNull(i), lang), maxLines = 1, softWrap = false, style = small)
    }
}
