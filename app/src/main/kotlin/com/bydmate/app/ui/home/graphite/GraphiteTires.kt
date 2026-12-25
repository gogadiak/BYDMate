package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CAR_H
import com.bydmate.app.ui.design.CAR_READING_X
import com.bydmate.app.ui.design.CAR_READING_Y
import com.bydmate.app.ui.design.CAR_W
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.drawCar
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData

/* ---------------------------------------------------------------- «Tires» (owner, 2026-11-30) */

/** Below this a tyre reads amber, the app's own warning line (AgentTools). */
internal const val TYRE_WARN_KPA = 210

/** Which tyres are low, by wheel (FL, FR, RL, RR); a silent sensor is not. */
internal fun lowTyres(kpa: List<Int?>): BooleanArray =
    BooleanArray(4) { i -> kpa.getOrNull(i)?.let { it in 1 until TYRE_WARN_KPA } == true }

/** The tyre that warns with the lowest pressure; null while none does. */
internal fun lowestTyre(kpa: List<Int?>): Int? = lowTyres(kpa).let { low -> kpa.indices.filter { low[it] }.minByOrNull { kpa[it] ?: 0 } }

/** FL, FR, RL, RR in the app's language. */
@Composable
internal fun tyreNames(): List<String> = listOf(
    stringResource(R.string.home_gr_tire_fl), stringResource(R.string.home_gr_tire_fr),
    stringResource(R.string.home_gr_tire_rl), stringResource(R.string.home_gr_tire_rr),
)

/**
 * «Tyres» tab (owner, 2026-12-09): the car from above, each tyre's reading inside the body by its
 * wheel — the name, the pressure in bar to two decimals (amber, with the tyre, when low) and the
 * temperature. A tap opens «Датчики колёс» where the home provides it.
 */
@Composable
internal fun TyresPane(data: HomeData) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val labels = tyreNames()
    val low = lowTyres(data.tyreKpa)
    val openTyres = LocalOpenTyres.current
    Column(if (openTyres != null) Modifier.fillMaxSize().grPress(onClick = openTyres) else Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val w = maxWidth.value / px(1).value
            val h = maxHeight.value / px(1).value
            val k = minOf(w / CAR_W, h / CAR_H)
            val ox = (w - CAR_W * k) / 2
            val oy = (h - CAR_H * k) / 2
            Canvas(Modifier.fillMaxSize()) { drawCar(low.map { if (it) TYRE_LOW else null }) }
            for (i in 0 until 4) {
                val left = i % 2 == 0
                val kpa = data.tyreKpa.getOrNull(i)
                val reading = @Composable {
                    Column(horizontalAlignment = if (left) Alignment.Start else Alignment.End) {
                        Text(labels[i], maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
                        Text(
                            tyreBarText(kpa, lang), maxLines = 1, softWrap = false,
                            style = grStyle(GrType.VALUE, GrType.W_VALUE, color = if (low[i]) TYRE_LOW else p.textPrimary),
                        )
                        Text(grDeg(data.tyreC.getOrNull(i), lang), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
                    }
                }
                val scale = if (k < 1f) k else 1f
                val y = oy + CAR_READING_Y[i] * k
                val x = ox + CAR_READING_X * k
                Box(
                    Modifier
                        .align(if (left) Alignment.TopStart else Alignment.TopEnd)
                        .offset(x = px(if (left) x else -x), y = px(y))
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(if (left) 0f else 1f, 0f)
                        },
                ) { reading() }
            }
        }
        Text(
            stringResource(R.string.home_gr_bar), maxLines = 1, softWrap = false,
            style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = px(8)),
        )
    }
}

/** Pressure in bar to two decimals («2.40»), a dash when the sensor is silent. */
internal fun tyreBarText(kpa: Int?, lang: GrLang): String = if (kpa == null || kpa <= 0) "—" else grDec(kpa / 100.0, 2, lang)

/** A low tyre's figure and the tab's dot. */
internal val TYRE_LOW = Color(0xFFF5B83D)

/** What a tap on the «Шины» card does; null (the screenshot test, previews): nothing. */
internal val LocalOpenTyres = staticCompositionLocalOf<(() -> Unit)?> { null }
