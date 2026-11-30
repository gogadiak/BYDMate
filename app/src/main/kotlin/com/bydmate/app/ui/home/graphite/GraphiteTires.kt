package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px
import com.bydmate.app.ui.tech.TyrePressureUnit

/* ---------------------------------------------------------------- «Tires» (owner, 2026-11-30) */

/** Below this a tyre reads amber, the app's own warning line (AgentTools). */
internal const val TYRE_WARN_KPA = 210

/** Pressure in the chosen unit: bar with one decimal, psi whole; a dash when silent. */
internal fun tyrePressureText(kpa: Int?, unit: TyrePressureUnit.Unit, lang: GrLang): String {
    if (kpa == null || kpa <= 0) return "—"
    val v = TyrePressureUnit.convert(kpa / 100.0, unit)
    return if (unit == TyrePressureUnit.Unit.PSI) grInt(kotlin.math.round(v).toInt(), lang) else grDec(v, 1, lang)
}

/** Small card under Current trip: the four tyres in a row, pressure large, temperature under it. */
@Composable
internal fun TiresCard(data: HomeData, unitSetting: String, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val unit = TyrePressureUnit.fromSetting(unitSetting)
    val labels = listOf(
        stringResource(R.string.home_gr_tire_fl), stringResource(R.string.home_gr_tire_fr),
        stringResource(R.string.home_gr_tire_rl), stringResource(R.string.home_gr_tire_rr),
    )
    Row(
        modifier.grCard(p).padding(start = px(34), top = px(14), end = px(26), bottom = px(14)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GrIcon(R.drawable.gr_ic_wheel, 24f, p.textTertiary)
                Spacer(Modifier.width(px(12)))
                Text(
                    stringResource(R.string.home_gr_tires_title), maxLines = 1, softWrap = false,
                    style = grStyle(22f, 450, 0.1f, p.textSecondary, tnum = false),
                )
            }
            Text(
                stringResource(if (unit == TyrePressureUnit.Unit.PSI) R.string.home_gr_tires_unit_psi else R.string.home_gr_tires_unit_bar),
                maxLines = 1, softWrap = false, style = grStyle(16f, 400, color = p.textTertiary, tnum = false),
                modifier = Modifier.padding(top = px(6)),
            )
        }
        Spacer(Modifier.width(px(24)))
        for (i in 0 until 4) {
            Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
            val kpa = data.tyreKpa.getOrNull(i)
            val low = kpa != null && kpa in 1 until TYRE_WARN_KPA
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(labels[i], maxLines = 1, softWrap = false, style = grStyle(16f, 450, 0.4f, p.textSecondary, tnum = false))
                Text(
                    tyrePressureText(kpa, unit, lang), maxLines = 1, softWrap = false,
                    style = grStyle(40f, 500, color = if (low) TYRE_LOW else p.textPrimary).copy(lineHeight = fs(44f)),
                )
                Text(grDeg(data.tyreC.getOrNull(i), lang), maxLines = 1, softWrap = false, style = grStyle(16f, 400, color = p.textTertiary))
            }
        }
    }
}

private val TYRE_LOW = Color(0xFFF5B83D)
