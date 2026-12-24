package com.bydmate.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.home.graphite.GraphiteLookState
import com.bydmate.app.ui.home.graphite.GrChart
import com.bydmate.app.ui.home.graphite.GrSeats
import com.bydmate.app.ui.home.graphite.GrMaterial
import com.bydmate.app.ui.home.graphite.GrScales
import com.bydmate.app.ui.home.graphite.GrScheme
import com.bydmate.app.ui.home.graphite.rememberGrLang
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.data.local.LocalePreferences
import com.bydmate.app.util.APP_LANGUAGES

/** Settings › «Вид»: the Graphite look the whole app follows, the text size and the language. */
@Composable
internal fun AppearanceSection(viewModel: SettingsViewModel) {
    SettingCard { GraphiteLookRows() }
    SettingCard {
        val scale by viewModel.fontScale.collectAsStateWithLifecycle()
        val scales = LocalePreferences.FONT_SCALES
        SettingChipRow(
            title = stringResource(R.string.settings_font_scale_title),
            options = listOf(R.string.settings_font_scale_normal, R.string.settings_font_scale_large, R.string.settings_font_scale_xlarge)
                .map { stringResource(it) },
            selectedIndex = scales.indexOf(scale).coerceAtLeast(0),
            onSelect = { viewModel.setFontScale(scales[it]) },
        )
        SettingDivider()
        // No Activity.recreate(): MainActivity listens to LocalePreferences, mutates
        // Resources.configuration in place, and re-provides LocalConfiguration so every
        // stringResource recomposes on next frame.
        val lang by viewModel.appLanguage.collectAsStateWithLifecycle()
        SettingChipRow(
            title = stringResource(R.string.settings_language_title),
            options = APP_LANGUAGES.map { it.second },
            selectedIndex = APP_LANGUAGES.indexOfFirst { it.first == lang }.coerceAtLeast(0),
            onSelect = { idx -> APP_LANGUAGES[idx].first.let { if (it != lang) viewModel.setAppLanguage(it) } },
        )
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
        // Scheme names are names: the same in every language.
        options = schemes.map { it.title },
        selectedIndex = schemes.indexOf(GraphiteLookState.scheme),
        onSelect = { GraphiteLookState.selectScheme(context, schemes[it]) },
    )
    SettingDivider()
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_material),
        options = materials.map { it.title(lang) },
        selectedIndex = materials.indexOf(GraphiteLookState.material),
        onSelect = { GraphiteLookState.selectMaterial(context, materials[it]) },
    )
    SettingDivider()
    // Owner (2026-12-16, after Device Status+): scales as bars or dots, the «Расход» chart as columns or lines.
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_scales),
        options = listOf(stringResource(R.string.home_gr_set_scales_bars), stringResource(R.string.home_gr_set_scales_dots)),
        selectedIndex = GrScales.entries.indexOf(GraphiteLookState.scales),
        onSelect = { GraphiteLookState.selectScales(context, GrScales.entries[it]) },
    )
    SettingDivider()
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_chart),
        options = listOf(stringResource(R.string.home_gr_set_chart_columns), stringResource(R.string.home_gr_set_chart_lines)),
        selectedIndex = GrChart.entries.indexOf(GraphiteLookState.chart),
        onSelect = { GraphiteLookState.selectChart(context, GrChart.entries[it]) },
    )
    SettingDivider()
    // Owner (2026-12-22): the «Климат» seat buttons heat or ventilate; ventilation lights in blue.
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_seats),
        options = listOf(stringResource(R.string.home_gr_set_seats_heat), stringResource(R.string.home_gr_set_seats_vent)),
        selectedIndex = GrSeats.entries.indexOf(GraphiteLookState.seats),
        onSelect = { GraphiteLookState.selectSeats(context, GrSeats.entries[it]) },
    )
    SettingDivider()
    // BYD Friend 2.0.0: the cards with two contents switch them by tabs on the home itself.
    SettingToggleRow(
        title = stringResource(R.string.home_gr_set_gallery_map),
        checked = GraphiteLookState.galleryMap,
        onCheckedChange = { GraphiteLookState.selectGalleryMap(context, it) },
    )
}
