package com.bydmate.app.ui.home.graphite

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.words

/** What the battery or the tank holds: the percent, the km they give, the kWh or litres [left]. */
internal class Store(val icon: Int, val name: String, val color: Color, val percent: Int?, val km: String?, val left: String?) {
    val text = percent?.let { "$it%" } ?: "—"
    val share = percent?.let { it / 100f }
}

@Composable
private fun kmText(km: Int?): String? = km?.let { "${grInt(it, LocalGrLang.current)} ${LocalGrLang.current.words.km}" }

@Composable
internal fun GraphiteCardsState.battery(): Store {
    val lang = LocalGrLang.current
    val kwh = kwhFromPercent(data.socPercent, capacityKwh, soh?.toDouble())?.let { "${grInt(it, lang)} ${lang.words.kwh}" }
    return Store(R.drawable.gr_ic_battery, stringResource(R.string.home_gr_battery), LocalGr.current.electric, data.socPercent, kmText(data.evRangeKm), kwh)
}

/** The fuel, its litres named by [unit]; null in a car with no tank. */
@Composable
internal fun GraphiteCardsState.tank(unit: String = stringResource(R.string.home_gr_litres_long)): Store? {
    if (!hasFuelTank) return null
    val litres = litresFromPercent(data.fuelPercent, tankL)?.let { "${grInt(it, LocalGrLang.current)} $unit" }
    return Store(R.drawable.gr_ic_fuel, stringResource(R.string.home_gr_fuel), LocalGr.current.fuel, data.fuelPercent, kmText(data.fuelRangeKm), litres)
}
