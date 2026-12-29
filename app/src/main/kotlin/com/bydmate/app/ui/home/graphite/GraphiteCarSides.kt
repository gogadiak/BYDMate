package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px

/** Power on the left, the engine on the right (on the charger the time to full), the coolant and the drive mode. */
@Composable
internal fun Sides(s: GraphiteCardsState, power: PowerNow, rpm: Int) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    val charging = d.chargingStatus == 2
    Reading(power.title, power.text, stringResource(R.string.home_gr_kw), power.color, Modifier.at(34, 424, 280)) {
        PowerScale(power.kw ?: 0, if (charging) CHARGE_KW else DRIVE_KW, step = if (charging) 50 else 100, power.color, it)
    }
    Column(Modifier.at(1004, 424, 262)) {
        if (charging) {
            val (value, unit) = fullIn(s.fullInMinutes())
            Reading(stringResource(R.string.home_gr_full_title), value, unit, p.textPrimary, Modifier) {}
        } else {
            val on = rpm > 0
            Reading(
                stringResource(R.string.home_gr_engine_title), if (on) grInt(rpm, lang) else stringResource(R.string.home_gr_engine_off),
                if (on) "RPM" else "", if (on) p.fuel else p.textSecondary, Modifier,
            ) { RpmScale(rpm, it) }
        }
        Row(Modifier.fillMaxWidth().padding(top = px(22)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(stringResource(R.string.home_gr_coolant))
            val c = s.power.coolantC
            Text(grDeg(c, lang), maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.warnColor(ThermoScale.COOLANT, c) ?: p.textPrimary))
        }
    }
    val mode = d.driveMode ?: return
    Column(Modifier.at(34, 904, 262)) {
        Label(stringResource(R.string.home_gr_drive))
        Text(mode, maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, p.modeColor(mode), tnum = false))
    }
}

@Composable
private fun Label(text: String) =
    Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = LocalGr.current.textSecondary, tnum = false))

/** A figure under its [title], its [scale] under it. */
@Composable
private fun Reading(title: String, value: String, unit: String, tint: Color, modifier: Modifier, scale: @Composable (Modifier) -> Unit) = Column(modifier) {
    Label(title)
    Row(Modifier.padding(top = px(6), bottom = px(14))) {
        Text(value, Modifier.cssLine(GrType.ACCENT).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, tint))
        Spacer(Modifier.width(px(10)))
        Text(unit, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = tint, tnum = false))
    }
    scale(Modifier.fillMaxWidth())
}

@Composable
internal fun Fan(climate: ClimateState, act: ClimateActions, modifier: Modifier) = Column(modifier) {
    Label(stringResource(R.string.home_gr_cl_fan))
    Row(Modifier.fillMaxWidth().padding(top = px(8)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        val figure = grStyle(GrType.VALUE, GrType.W_VALUE, color = LocalGr.current.textPrimary)
        GrTile(false, { act.fan(false) }, Modifier.size(px(98)).solid()) { Text("−", style = figure) }
        Text(climate.fan?.takeIf { climate.climateOn != false }?.toString() ?: "—", style = figure)
        GrTile(false, { act.fan(true) }, Modifier.size(px(98)).solid()) { Text("+", style = figure) }
    }
}
