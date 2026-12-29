package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.HeaderIcon
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import kotlin.math.abs
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- «Engine» (owner, 2026-11-30) */

/** Top of the rpm scale. */
internal const val ENGINE_SCALE_RPM = 6_000

/** Scale labels every 1 000 rpm. */
private val ENGINE_TICKS = (0..ENGINE_SCALE_RPM step 1_000).toList()

/** Fill of the rpm scale, 0..1; 0 for an unknown or stopped engine. */
internal fun rpmScaleFraction(rpm: Int?): Float = ((rpm ?: 0).coerceIn(0, ENGINE_SCALE_RPM)).toFloat() / ENGINE_SCALE_RPM

/** The battery's power scale, kW: what a brisk drive gives back and takes; more only fills it. */
internal val DRIVE_KW = -100..200

/** The charger's scale, kW: the car's fastest charge. */
internal val CHARGE_KW = 0..100

/**
 * Small card under the gallery: «Engine» with its state, the rpm large in orange and a green → red rpm scale (colour tied
 * to the rpm, not to the fill length); while the engine rests, the battery's power instead (owner, 2026-12-25), on the
 * charger the charger's (2026-12-26). On the right the coolant °C, on the charger the time to a full battery: [fullIn] minutes.
 */
@Composable
internal fun EngineCard(data: HomeData, power: GrPowertrain, fullIn: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val rpm = rememberQuantizedRpm(data.engineRpm?.let { abs(it) })
    val running = rpm != null && rpm > 0
    val charging = data.chargingStatus == 2
    val battery = data.batteryPowerKw ?: data.powerKw
    val kw = battery?.roundToInt()?.takeIf { !running }
    Row(
        modifier.grCard(p).padding(start = px(34), top = px(16), end = px(34), bottom = px(16)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (charging) {
            Reading(
                R.drawable.gr_ic_plug, p.electric, stringResource(R.string.home_gr_charging_title), null,
                battery?.let { grDec(abs(it), 1, lang) } ?: "—", stringResource(R.string.home_gr_kw), p.electric,
            ) { PowerScale(battery?.let { abs(it).roundToInt() } ?: 0, CHARGE_KW, step = 50, p.electric, it) }
        } else if (kw == null) {
            val state = stringResource(if (running) R.string.home_gr_engine_running else R.string.home_gr_engine_off)
            Reading(
                R.drawable.gr_ic_engine, p.fuel, stringResource(R.string.home_gr_engine_title), state,
                rpm?.let { grInt(it, lang) } ?: "—", "RPM", if (running) p.fuel else p.textTertiary,
            ) { RpmScale(rpm, it) }
        } else {
            val color = if (kw < 0) p.cold else p.electric
            val state = stringResource(if (kw < 0) R.string.home_gr_power_recovery else R.string.home_gr_power_usage)
            Reading(
                R.drawable.gr_ic_bolt, p.electric, stringResource(R.string.home_gr_power_title), state.takeIf { kw != 0 },
                grInt(kw, lang), stringResource(R.string.home_gr_kw), if (kw == 0) p.textTertiary else color,
            ) { PowerScale(kw, DRIVE_KW, step = 100, color, it) }
        }
        Spacer(Modifier.width(px(30)))
        Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
        Spacer(Modifier.width(px(30)))
        if (charging) {
            Aside(R.drawable.gr_ic_clock, stringResource(R.string.home_gr_full_title)) { FullInTile(fullIn) }
        } else {
            Aside(R.drawable.gr_ic_droplet, stringResource(R.string.home_gr_coolant)) {
                TempTile(ThermoScale.COOLANT, power.coolantC, Modifier.padding(top = px(4)).height(px(GrType.ACCENT)), side = 20f)
            }
        }
    }
}

/** The card's right part (owner, 2026-12-10): the value in a 64 px [tile], as the temperature card's, the [name] centred over it. */
@Composable
private fun Aside(icon: Int, name: String, tile: @Composable () -> Unit) {
    val p = LocalGr.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GrIcon(icon, 26f, p.electric)
            Spacer(Modifier.width(px(9)))
            Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, 0.1f, p.textSecondary, tnum = false))
        }
        tile()
    }
}

/** «11 min», from an hour on «3:40 h»; a dash while the charger gives no power. */
@Composable
internal fun fullIn(minutes: Int?): Pair<String, String> {
    val w = LocalGrLang.current.words
    return when {
        minutes == null -> "—" to ""
        minutes < 60 -> "$minutes" to w.minute
        else -> "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}" to w.hour
    }
}

@Composable
private fun FullInTile(minutes: Int?) {
    val p = LocalGr.current
    val (value, unit) = fullIn(minutes)
    Row(
        Modifier.padding(top = px(4)).height(px(GrType.ACCENT)).grTile(p.textSecondary, grey = true).padding(horizontal = px(20)),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(value, maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, p.textPrimary), modifier = Modifier.cssLine(GrType.ACCENT))
        Text(
            unit, maxLines = 1, softWrap = false,
            style = grStyle(GrType.CHIP, 600, color = p.textSecondary, tnum = false), modifier = Modifier.padding(start = px(8), bottom = px(8)),
        )
    }
}

/**
 * The card's left part: the title with its [state], then the figure in a fixed slot and its [scale] in the rest of the row,
 * so the scale's width depends neither on the title nor on the figure (owner, 2026-12-02).
 */
@Composable
private fun RowScope.Reading(
    icon: Int, iconTint: Color, title: String, state: String?, value: String, unit: String, tint: Color, scale: @Composable (Modifier) -> Unit,
) {
    val p = LocalGr.current
    Column(Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeaderIcon(icon, iconTint)
            Spacer(Modifier.width(px(12)))
            Text(title, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, 0.1f, p.textSecondary, tnum = false))
            Spacer(Modifier.width(px(14)))
            if (state != null) StateChip(state, tint)
        }
        Row(Modifier.padding(top = px(4)), verticalAlignment = Alignment.Bottom) {
            Row(Modifier.width(px(RPM_SLOT)), verticalAlignment = Alignment.Bottom) {
                Text(
                    value, maxLines = 1, softWrap = false,
                    style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, tint), modifier = Modifier.cssLine(GrType.ACCENT),
                )
                Spacer(Modifier.width(px(10)))
                Text(
                    unit, maxLines = 1, softWrap = false,
                    style = grStyle(GrType.CHIP, 600, 0.5f, tint, tnum = false), modifier = Modifier.padding(bottom = px(8)),
                )
            }
            scale(Modifier.weight(1f).padding(bottom = px(6)))
        }
    }
}

/** A temperature as the engine's coolant shows it: [GrType.ACCENT] in [color], «°C» small and grey after it; or a dash. */
@Composable
internal fun TempValue(t: Int?, color: Color, unit: String = "°C") {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Row {
        Text(
            t?.let { grInt(it, lang) } ?: "—", maxLines = 1, softWrap = false,
            style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, color),
            modifier = Modifier.cssLine(GrType.ACCENT),
        )
        if (t != null) {
            Text(
                unit, maxLines = 1, softWrap = false,
                style = grStyle(GrType.SMALL, GrType.W_CAPTION, color = p.textSecondary, tnum = false),
                modifier = Modifier.padding(start = px(3), top = px(8)),
            )
        }
    }
}

/** «● Running»: a state in its [tint]. */
@Composable
private fun StateChip(text: String, tint: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(px(20))).background(tint.copy(alpha = 0.10f)).padding(horizontal = px(12)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(px(8)).clip(CircleShape).background(tint))
        Spacer(Modifier.width(px(8)))
        Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, 500, color = tint, tnum = false).copy(lineHeight = fs(26f)))
    }
}

/** The battery's power as the Car and Pano dashboards show it: on the charger the charger's, else green out of the battery and blue back into it. */
internal class PowerNow(val title: String, val kw: Int?, val text: String, val color: Color)

@Composable
internal fun powerNow(d: HomeData): PowerNow {
    val p = LocalGr.current
    val charging = d.chargingStatus == 2
    val kw = (d.batteryPowerKw ?: d.powerKw)?.roundToInt()?.let { if (charging) abs(it) else it }
    return PowerNow(
        stringResource(if (charging) R.string.home_gr_charging_title else R.string.home_gr_power_title),
        kw, kw?.let { grInt(it, LocalGrLang.current) } ?: "—", if ((kw ?: 0) < 0) p.cold else p.electric,
    )
}

/** The place of [kw] in [span], 0..1. */
internal fun powerFraction(kw: Int, span: IntRange): Float = (kw.coerceIn(span) - span.first).toFloat() / (span.last - span.first)

/** The rpm scale's track over [span], filled from the zero mark: right for what the battery gives or takes from the charger, left for what it gets back. */
@Composable
internal fun PowerScale(kw: Int, span: IntRange, step: Int, color: Color, modifier: Modifier) {
    val p = LocalGr.current
    val zero = powerFraction(0, span)
    val at by animatedValue(powerFraction(kw, span), "powerScale")
    val from = minOf(zero, at)
    val to = maxOf(zero, at)
    Column(modifier) {
        if (p.dotMeters) DotMeter(RPM_DOTS_H, rows = 2) { t -> color.takeIf { to > from && t in from..to } } else Canvas(Modifier.fillMaxWidth().height(px(12))) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(p.track, cornerRadius = r)
            drawRoundRect(color, Offset(from * size.width, 0f), Size((to - from) * size.width, size.height), r)
            val mark = px(4).toPx()
            if (zero > 0f) drawRect(p.textPrimary, Offset(zero * size.width - mark / 2, -mark), Size(mark, size.height + 2 * mark))
        }
        RangeScaleRow((0..span.last - span.first step step).toList(), span.last - span.first, Modifier.padding(top = px(8)), from = span.first)
    }
}

/** 12 px track; the fill's green → yellow → red gradient spans the whole scale, so a colour is an rpm. */
@Composable
internal fun RpmScale(rpm: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val frac by animatedValue(rpmScaleFraction(rpm), "rpmScale")
    val stops = listOf(0f to p.electric, 0.5f to Color(0xFFE6D84A), 1f to p.heat)
    Column(modifier) {
        if (p.dotMeters) DotMeter(frac, stops, RPM_DOTS_H, rows = 2) else Canvas(Modifier.fillMaxWidth().height(px(12))) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(p.track, size = size, cornerRadius = r)
            val w = size.width * frac.coerceIn(0f, 1f)
            if (w > 0f) {
                val brush = ShaderBrush(
                    LinearGradientShader(Offset.Zero, Offset(size.width, 0f), stops.map { it.second }, stops.map { it.first }),
                )
                drawRoundRect(brush, size = Size(w, size.height), cornerRadius = CornerRadius(minOf(r.x, w / 2), minOf(r.y, w / 2)))
            }
        }
        // Every 2 000 in both languages: at the caption size seven ticks no longer fit (owner, 2026-12-02).
        val k = stringResource(R.string.home_gr_rpm_k)
        val ticks = ENGINE_TICKS.filter { it % 2_000 == 0 }
        // Each label centred under its own mark (the first and last kept inside the scale), so the
        // labels sit where their rpm is, whatever their widths.
        Layout(
            content = {
                ticks.forEach {
                    Text(
                        if (lang == GrLang.RU && it > 0) "${it / 1_000} $k" else grInt(it, lang),
                        maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption),
                        modifier = Modifier.cssLine(22f),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = px(8)),
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val width = constraints.maxWidth
            layout(width, placeables.maxOf { it.height }) {
                // Owner (2026-12-09, the mockup): spread from edge to edge, as CSS space-between.
                val free = (width - placeables.sumOf { it.width }).coerceAtLeast(0)
                val gap = if (placeables.size > 1) free / (placeables.size - 1) else 0
                var x = 0
                placeables.forEach { pl ->
                    pl.place(x, 0)
                    x += pl.width + gap
                }
            }
        }
    }
}

/** The figure's slot beside the scale: wide enough for «8 888 RPM», so the scale never moves. */
private const val RPM_SLOT = 266f
