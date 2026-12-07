package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px

/* ---------------------------------------------------------------- «Tires» (owner, 2026-11-30) */

/** Below this a tyre reads amber, the app's own warning line (AgentTools). */
internal const val TYRE_WARN_KPA = 210

/** Pressure in the chosen unit: bar with one decimal, psi whole; a dash when silent. */
internal fun tyrePressureText(kpa: Int?, unit: TyrePressureUnit.Unit, lang: GrLang): String {
    if (kpa == null || kpa <= 0) return "—"
    val v = TyrePressureUnit.convert(kpa / 100.0, unit)
    return if (unit == TyrePressureUnit.Unit.PSI) grInt(kotlin.math.round(v).toInt(), lang) else grDec(v, 1, lang)
}

/**
 * Card under Current trip (owner, 2026-12-01: as tall as the trip card): the header with the unit, then the
 * four tyres in a row, pressure large (bold, amber when low), temperature under it.
 */
@Composable
internal fun TiresCard(data: HomeData, unitSetting: String, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val unit = TyrePressureUnit.fromSetting(unitSetting)
    val labels = listOf(
        stringResource(R.string.home_gr_tire_fl), stringResource(R.string.home_gr_tire_fr),
        stringResource(R.string.home_gr_tire_rl), stringResource(R.string.home_gr_tire_rr),
    )
    // A tap opens «Датчики колёс» (owner, 2026-12-07) where the home provides it.
    val openTyres = LocalOpenTyres.current
    CardBody(if (openTyres != null) modifier.openSource(true, openTyres) else modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_wheel, stringResource(R.string.home_gr_tires_title)) {
            Text(
                stringResource(if (unit == TyrePressureUnit.Unit.PSI) R.string.home_gr_tires_unit_psi else R.string.home_gr_tires_unit_bar),
                maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
            )
        }
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(10)), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until 4) {
                if (i > 0) Box(Modifier.width(px(1)).height(px(96)).background(p.divider))
                val kpa = data.tyreKpa.getOrNull(i)
                val low = kpa != null && kpa in 1 until TYRE_WARN_KPA
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(labels[i], maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, 0.4f, p.textSecondary, tnum = false))
                    Text(
                        tyrePressureText(kpa, unit, lang), maxLines = 1, softWrap = false,
                        style = grStyle(GrType.VALUE, GrType.W_VALUE, color = if (low) TYRE_LOW else p.textPrimary).copy(lineHeight = fs(48f)),
                    )
                    Text(grDeg(data.tyreC.getOrNull(i), lang), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
                }
            }
        }
    }
}

private val TYRE_LOW = Color(0xFFF5B83D)

/** What a tap on the «Шины» card does; null (the screenshot test, previews): nothing. */
internal val LocalOpenTyres = staticCompositionLocalOf<(() -> Unit)?> { null }
