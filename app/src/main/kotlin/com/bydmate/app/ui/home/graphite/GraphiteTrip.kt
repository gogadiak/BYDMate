package com.bydmate.app.ui.home.graphite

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

/**
 * «Текущая поездка» / «Последняя поездка» card (owner, 2026-12-01): km large on the left, then time on the
 * road and the energy of the whole trip, kWh in green and litres in orange; no «стоянка» cells any more.
 */
@Composable
@Suppress("UNUSED_PARAMETER") // [tall]: the card has one height now; kept for the call sites
fun TripCard(model: TripCardModel, hasFuelTank: Boolean, tall: Boolean, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val totals = tripTotals(model, hasFuelTank, lang)
    CardBody(modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_route, stringResource(if (model.mode == TripCardMode.LAST) R.string.home_gr_trip_last else R.string.home_gr_trip_current))
        // Owner (2026-12-02): km on the left; on the right two floors, the time on top, kWh and litres below.
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.width(px(TRIP_KM_W)), verticalAlignment = Alignment.Bottom) {
                FitText(
                    model.km?.let { grDec(it, lang = lang) } ?: "—",
                    grStyle(GrType.HERO, GrType.W_HERO, -4f, p.textPrimary), GrType.HERO, 56f, Modifier.weight(1f, fill = false),
                )
                Text(
                    lang.words.km, maxLines = 1, softWrap = false,
                    style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false),
                    modifier = Modifier.padding(start = px(8), bottom = px(14)),
                )
            }
            Box(Modifier.width(px(1)).fillMaxHeight().padding(vertical = px(6)).background(p.divider))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(totals.time, maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary))
                    Text(
                        lang.words.onTheRoad, maxLines = 1, softWrap = false,
                        style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), modifier = Modifier.padding(start = px(14)),
                    )
                }
                Box(Modifier.fillMaxWidth().padding(start = px(20)).height(px(1)).background(p.divider))
                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    TotalCell(totals.kwh, lang.words.kwh, p.electric, Modifier.weight(1f))
                    if (hasFuelTank) {
                        Box(Modifier.width(px(1)).height(px(64)).background(p.divider))
                        TotalCell(totals.litres, stringResource(R.string.home_gr_trip_fuel), p.fuel, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private const val TRIP_KM_W = 300f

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

/** One figure: bold value in its colour over its unit, small and grey. */
@Composable
private fun TotalCell(value: String, caption: String, color: Color, modifier: Modifier) {
    val p = LocalGr.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = color).copy(lineHeight = fs(48f)))
        Text(caption, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
            modifier = Modifier.padding(top = px(2)))
    }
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

@Composable
private fun StatCell(c: TripCell, modifier: Modifier) {
    val p = LocalGr.current
    val line = p.divider
    Column(
        modifier.drawBehind { drawRect(line, Offset.Zero, Size(px(1).toPx(), size.height)) }.padding(start = px(18)),
    ) {
        FitText(c.value, grStyle(30f, 500, color = c.color), 30f, 22f, Modifier)
        FitText(c.label, grStyle(19f, 400, color = p.textTertiary, tnum = false), 19f, 15f, Modifier)
    }
}
