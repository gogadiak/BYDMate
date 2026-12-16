package com.bydmate.app.ui.home.graphite

import androidx.compose.runtime.getValue
import kotlin.math.roundToInt
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px

enum class TripCardMode { CURRENT, LAST, EMPTY }

data class TripCardModel(
    val mode: TripCardMode,
    val km: Double?,
    val driveMinutes: Int?,
    val parkMinutes: Int?,
    val driveKwh: Double?,
    val driveL: Double?,
    val parkKwh: Double?,
    val parkL: Double?,
) {
    companion object {
        val EMPTY = TripCardModel(TripCardMode.EMPTY, null, null, null, null, null, null, null)
    }
}

object TripCardCalc {
    /** [today] — recorded trips of today (rows); [dayStartMs] — local midnight. */
    fun from(live: LiveTripState, today: List<TripRow>, dayStartMs: Long): TripCardModel {
        val open = live.open?.estimate()
        // the trip of this power-on shows from the first reading: 0,0 km while standing, «стоянка» counting
        if (open != null) return fromEstimate(TripCardMode.CURRENT, open)
        // a finished estimate with a split wins over the recorded rows it overlaps: the driver keeps
        // seeing «в пути» / «стоянка» after power-on; a recorded trip alone shows its totals as «в пути»
        val withSplit = live.finished.filter { it.startMs >= dayStartMs && it.km > 0.0 && it.split != null }
        val recorded = today.filter { r ->
            (r.km ?: 0.0) > 0.0 && withSplit.none { TripMatch.confirmed(it, listOf(r)) }
        }.map { it.startMs to fromRow(TripCardMode.LAST, it) }
        val finished = live.finished.filter {
            it.startMs >= dayStartMs && it.km > 0.0 && (it.split != null || !TripMatch.confirmed(it, today))
        }.map { it.startMs to fromEstimate(TripCardMode.LAST, it) }
        return (recorded + finished).maxByOrNull { it.first }?.second ?: TripCardModel.EMPTY
    }

    /** The card as the trip log records it: the mode, km to 0.1, minutes and the energy cells; equal fields = same card. */
    fun logFields(m: TripCardModel): List<Pair<String, Any?>> = listOf(
        "mode" to m.mode.name,
        "km" to m.km?.let { Math.round(it * 10) / 10.0 },
        "drive_min" to m.driveMinutes, "park_min" to m.parkMinutes,
        "drive_kwh" to m.driveKwh?.let { Math.round(it * 10) / 10.0 }, "drive_l" to m.driveL?.let { Math.round(it * 10) / 10.0 },
        "park_kwh" to m.parkKwh?.let { Math.round(it * 10) / 10.0 }, "park_l" to m.parkL?.let { Math.round(it * 10) / 10.0 },
    )

    private fun minutes(ms: Long): Int = (ms / 60_000L).toInt()

    /** A live trip with its drive / park split; an estimate without one (old data) reads as a recorded trip. */
    private fun fromEstimate(mode: TripCardMode, e: TripEstimate): TripCardModel {
        val s = e.split ?: return fromRow(mode, e.toRow())
        // a counter the car never reported (or an implausible total) is unknown, not a measured zero
        fun kwh(v: Double) = v.takeIf { e.kwh != null }?.coerceAtLeast(0.0)
        fun litres(v: Double) = v.takeIf { e.litres != null }?.coerceAtLeast(0.0)
        return TripCardModel(
            mode, e.km, minutes(s.driveMs), minutes(s.parkMs),
            kwh(s.driveKwh), litres(s.driveL), kwh(s.parkKwh), litres(s.parkL),
        )
    }

    /** A recorded trip has no split: its duration and energy are «в пути», «стоянка» stays unknown. */
    private fun fromRow(mode: TripCardMode, r: TripRow): TripCardModel {
        val minutes = r.endMs?.let { minutes(it - r.startMs) }?.takeIf { it >= 0 }
        return TripCardModel(
            mode, r.km, minutes, null, r.kwh?.coerceAtLeast(0.0), r.litres?.coerceAtLeast(0.0), null, null,
        )
    }
}

/** The driver's usual consumption per 100 km (kWh, litres): the mark on the trip's bars; null = not learned yet. */
data class TripAverages(val kwhPer100: Double?, val litresPer100: Double?)

/** Full bar of the trip card: kWh and litres per 100 km. */
private const val KWH_BAR_MAX = 40.0
private const val LITRES_BAR_MAX = 20.0

/** Below this the trip is too short for a per-100 figure. */
private const val PER100_MIN_KM = 1.0

/**
 * «Trip» tab (owner, 2026-12-09): the km as the hero and the time on the road under it, then a tile
 * each for electricity and fuel — the trip's total, its per-100 figure and a bar with the driver's
 * usual consumption marked — and the average speed. A trip of this power-on shows from the start.
 */
@Composable
internal fun TripPane(model: TripCardModel, avg: TripAverages, hasFuelTank: Boolean) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val w = lang.words
    val totals = tripTotals(model, hasFuelTank, lang)
    val km = model.km
    fun sum(a: Double?, b: Double?): Double? = if (a == null && b == null) null else (a ?: 0.0) + (b ?: 0.0)
    val kwh = sum(model.driveKwh, model.parkKwh)
    val litres = sum(model.driveL, model.parkL)
    fun per100(v: Double?): Double? = if (v == null || km == null || km < PER100_MIN_KM) null else v.coerceAtLeast(0.0) / km * 100
    val speed = model.driveMinutes?.takeIf { it > 0 }?.let { m -> km?.let { (it / (m / 60.0)).roundToInt() } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                FitText(
                    km?.let { grDec(it, lang = lang) } ?: "0",
                    grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary).copy(lineHeight = fs(GrType.HERO)), GrType.HERO, 56f,
                    Modifier.weight(1f, fill = false).cssLine(GrType.HERO),
                )
                Text(
                    w.km, maxLines = 1, softWrap = false,
                    style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false),
                    modifier = Modifier.padding(start = px(8), bottom = px(12)),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = px(8)), verticalAlignment = Alignment.CenterVertically) {
                GrIcon(R.drawable.gr_ic_clock, 34f, p.textSecondary)
                Spacer(Modifier.width(px(12)))
                FitText(totals.time, grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary).copy(lineHeight = fs(48f)), GrType.VALUE, 32f, Modifier.cssLine(48f))
            }
        }
        EnergyTile(
            p.electric, R.drawable.gr_ic_bolt, stringResource(R.string.home_gr_trip_electricity), w.kwh,
            totals.kwh, per100(kwh), KWH_BAR_MAX, avg.kwhPer100,
        )
        if (hasFuelTank) {
            EnergyTile(
                p.fuel, R.drawable.gr_ic_fuel, stringResource(R.string.home_gr_trip_fuel_tile), w.litre,
                totals.litres, per100(litres), LITRES_BAR_MAX, avg.litresPer100,
            )
        }
        Row(
            Modifier.fillMaxWidth().height(px(64)).grTile(p.textSecondary, grey = true).padding(horizontal = px(16)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Owner (2026-12-10): the gauge before a short «Avg.» / «Ср.», all at full size.
            GrIcon(R.drawable.gr_ic_gauge, 28f, p.textSecondary)
            Spacer(Modifier.width(px(10)))
            FitText(
                stringResource(R.string.home_gr_trip_avg_speed), grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textPrimary, tnum = false),
                GrType.LABEL, 22f, Modifier.weight(1f), lineBox = true,
            )
            Spacer(Modifier.width(px(10)))
            Text(
                buildAnnotatedString {
                    append(speed?.let { grInt(it, lang) } ?: "—")
                    withStyle(SpanStyle(color = p.caption, fontSize = fs(GrType.CAPTION), fontWeight = FontWeight(GrType.W_CAPTION))) {
                        append(" " + w.kmh)
                    }
                },
                maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary),
            )
        }
    }
}

/**
 * One source: icon, name and unit; the trip's total in its colour, a divider, the per-100 figure
 * over a bar (full = [barMax]) with the [usual] figure marked.
 */
@Composable
private fun EnergyTile(color: Color, icon: Int, name: String, unit: String, total: String, per100: Double?, barMax: Double, usual: Double?) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Column(Modifier.fillMaxWidth().grTile(color).padding(horizontal = px(16), vertical = px(14))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GrIcon(icon, 28f, color)
            Spacer(Modifier.width(px(10)))
            FitText(name, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textPrimary, tnum = false), GrType.LABEL, 22f, Modifier.weight(1f), lineBox = true)
            Spacer(Modifier.width(px(8)))
            Text(unit, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false))
        }
        Row(Modifier.padding(top = px(4)).fillMaxWidth().height(px(66)), verticalAlignment = Alignment.CenterVertically) {
            FitText(total, grStyle(GrType.VALUE, GrType.W_VALUE, color = color).copy(lineHeight = fs(48f)), GrType.VALUE, 32f, Modifier.cssLine(48f))
            Spacer(Modifier.width(px(14)))
            Box(Modifier.padding(vertical = px(4)).width(px(1)).fillMaxHeight().background(p.textSecondary.copy(alpha = 0.16f)))
            Spacer(Modifier.width(px(14)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(px(10))) {
                Text(
                    buildAnnotatedString {
                        append(per100?.let { grDec(it, lang = lang) } ?: "—")
                        withStyle(SpanStyle(color = p.caption, fontSize = fs(GrType.CAPTION), fontWeight = FontWeight(GrType.W_CAPTION))) {
                            append(" " + stringResource(R.string.home_gr_per100))
                        }
                    },
                    maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = color),
                )
                UsageBar(color, per100?.let { (it / barMax).toFloat() }, usual?.let { (it / barMax).toFloat() })
            }
        }
    }
}

/**
 * 8 px track, the fill in [color] (a gradient from 60 %), a 3 × 18 mark at the driver's usual figure;
 * with dot scales one row of 8 px dots under the same mark.
 */
@Composable
private fun UsageBar(color: Color, fill: Float?, mark: Float?) {
    val p = LocalGr.current
    val frac by animatedValue(fill?.coerceIn(0f, 1f), "usage")
    val dots = p.dotMeters
    Box(Modifier.fillMaxWidth().height(px(8))) {
        if (dots) DotMeter(if (fill != null) frac else 0f, listOf(0f to color.copy(alpha = 0.6f), 1f to color), 8f, rows = 1)
        Canvas(Modifier.fillMaxWidth().height(px(8))) {
            val u = px(1).toPx()
            val r = CornerRadius(4 * u)
            if (!dots) {
                drawRoundRect(p.textSecondary.copy(alpha = 0.12f), cornerRadius = r)
                if (fill != null && frac > 0f) {
                    val w = size.width * frac
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color), endX = w), size = Size(w, size.height), cornerRadius = r,
                    )
                }
            }
            if (mark != null) {
                val x = size.width * mark.coerceIn(0f, 1f)
                drawRoundRect(color, Offset(x - 1.5f * u, -5 * u), Size(3 * u, 18 * u), CornerRadius(2 * u))
            }
        }
    }
}

/** Time on the road, kWh and litres of the whole trip (on the road and parked together). */
internal data class TripTotals(val time: String, val kwh: String, val litres: String)

/** The figures of [m]; no data reads «0», a value a real trip lacks «—». */
internal fun tripTotals(m: TripCardModel, hasFuelTank: Boolean, lang: GrLang = GrLang.RU): TripTotals {
    val empty = m.mode == TripCardMode.EMPTY
    val none = if (empty) "0" else "—"
    fun sum(a: Double?, b: Double?): Double? = if (a == null && b == null) null else (a ?: 0.0) + (b ?: 0.0)
    // The units stand under the values (owner, 2026-12-02).
    fun num(v: Double?) = v?.let { grDec(it.coerceAtLeast(0.0), lang = lang) } ?: none
    val time = if (m.driveMinutes != null || empty) grDuration(m.driveMinutes ?: 0, lang) else "—"
    return TripTotals(
        time = time,
        kwh = num(sum(m.driveKwh, m.parkKwh)),
        litres = if (hasFuelTank) num(sum(m.driveL, m.parkL)) else none,
    )
}

internal data class TripCell(val value: String, val label: String, val color: Color)

/**
 * The four trip cells, always all four so the card never looks empty before the first trip: time and
 * energy «в пути» and «стоянка». No data reads «0»; a value a real trip does not have (the stop of a
 * recorded trip) reads «—».
 */
internal fun tripCells(
    m: TripCardModel, hasFuelTank: Boolean, primary: Color, lang: GrLang = GrLang.RU,
): List<TripCell> {
    val w = lang.words
    val empty = m.mode == TripCardMode.EMPTY
    fun time(min: Int?) = if (min != null || empty) grDuration(min ?: 0, lang) else "—"
    return listOf(
        TripCell(time(m.driveMinutes), w.onTheRoad, primary),
        TripCell(time(m.parkMinutes), w.parked, primary),
        energyCell(m, park = false, hasFuelTank, lang).let { TripCell(it.first, it.second, primary) },
        energyCell(m, park = true, hasFuelTank, lang).let { TripCell(it.first, it.second, primary) },
    )
}

/** «kWh · l» of one bucket; a value the trip lacks reads «—» (zero on the empty card), both lacking one «—». */
private fun energyCell(
    m: TripCardModel, park: Boolean, hasFuelTank: Boolean, lang: GrLang,
): Pair<String, String> {
    val w = lang.words
    val empty = m.mode == TripCardMode.EMPTY
    val kwh = if (park) m.parkKwh else m.driveKwh
    val litres = if (park) m.parkL else m.driveL
    val suffix = if (park) w.onParkSuffix else w.onDriveSuffix
    val none = if (empty) "0" else "—"
    fun num(v: Double?) = v?.let { grDec(it.coerceAtLeast(0.0), lang = lang) } ?: none
    val label = if (hasFuelTank) "${w.kwh} · ${w.litre} $suffix" else "${w.kwh} $suffix"
    val value = if (hasFuelTank) "${num(kwh)} · ${num(litres)}" else num(kwh)
    // nothing known at all reads one dash, not «— · —»
    val allUnknown = !empty && kwh == null && (litres == null || !hasFuelTank)
    return (if (allUnknown) "—" else value) to label
}
