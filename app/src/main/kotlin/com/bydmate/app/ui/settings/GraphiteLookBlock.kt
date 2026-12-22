package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bydmate.app.R
import com.bydmate.app.ui.skin.Card
import com.bydmate.app.ui.skin.RoundedCornerShape
import com.bydmate.app.ui.home.graphite.GraphiteLookState
import com.bydmate.app.ui.home.graphite.GrChart
import com.bydmate.app.ui.home.graphite.GrSeats
import com.bydmate.app.ui.home.graphite.GrMaterial
import com.bydmate.app.ui.home.graphite.GrScales
import com.bydmate.app.ui.home.graphite.GrScheme
import com.bydmate.app.ui.home.graphite.rememberGrLang
import com.bydmate.app.ui.theme.CardSurfaceElevated

/** Settings › Appearance: the Graphite look, which colours the home and the whole app. */
@Composable
internal fun GraphiteLookBlock() {
    // A name: the same in every language.
    SectionHeader(text = "Graphite")
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GraphiteLookRows()
        }
    }
}

/** The Graphite look: scheme and material; the whole app follows it. */
@Composable
private fun GraphiteLookRows() {
    val context = LocalContext.current
    val lang = rememberGrLang()
    val schemes = GrScheme.entries
    // Owner (2.0.3): three materials; relief, 2.5D edges and the font are fixed (flat, off, Inter).
    val materials = GrMaterial.OFFERED
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_scheme),
        description = stringResource(R.string.home_gr_set_scheme_desc_app),
        // Scheme names are names: the same in every language.
        options = schemes.map { it.title },
        selectedIndex = schemes.indexOf(GraphiteLookState.scheme),
        onSelect = { GraphiteLookState.selectScheme(context, schemes[it]) },
    )
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_material),
        description = stringResource(R.string.home_gr_set_material_desc),
        options = materials.map { it.title(lang) },
        selectedIndex = materials.indexOf(GraphiteLookState.material),
        onSelect = { GraphiteLookState.selectMaterial(context, materials[it]) },
    )
    // Owner (2026-12-16, after Device Status+): scales as bars or dots, the «Расход» chart as columns or lines.
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_scales),
        description = stringResource(R.string.home_gr_set_scales_desc),
        options = listOf(stringResource(R.string.home_gr_set_scales_bars), stringResource(R.string.home_gr_set_scales_dots)),
        selectedIndex = GrScales.entries.indexOf(GraphiteLookState.scales),
        onSelect = { GraphiteLookState.selectScales(context, GrScales.entries[it]) },
    )
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_chart),
        description = stringResource(R.string.home_gr_set_chart_desc),
        options = listOf(stringResource(R.string.home_gr_set_chart_columns), stringResource(R.string.home_gr_set_chart_lines)),
        selectedIndex = GrChart.entries.indexOf(GraphiteLookState.chart),
        onSelect = { GraphiteLookState.selectChart(context, GrChart.entries[it]) },
    )
    // Owner (2026-12-22): the «Климат» seat buttons heat or ventilate; ventilation lights in blue.
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_seats),
        description = stringResource(R.string.home_gr_set_seats_desc),
        options = listOf(stringResource(R.string.home_gr_set_seats_heat), stringResource(R.string.home_gr_set_seats_vent)),
        selectedIndex = GrSeats.entries.indexOf(GraphiteLookState.seats),
        onSelect = { GraphiteLookState.selectSeats(context, GrSeats.entries[it]) },
    )
    // BYD Friend 2.0.0: the cards with two contents switch them by tabs on the home itself.
    SettingToggleRow(
        title = stringResource(R.string.home_gr_set_gallery_map),
        description = stringResource(R.string.home_gr_set_gallery_map_desc),
        checked = GraphiteLookState.galleryMap,
        onCheckedChange = { GraphiteLookState.selectGalleryMap(context, it) },
    )
}
