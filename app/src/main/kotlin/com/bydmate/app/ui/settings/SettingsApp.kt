package com.bydmate.app.ui.settings

import android.content.Intent
import android.net.Uri
import com.bydmate.app.data.local.LocalePreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.bydmate.app.ui.skin.RoundedCornerShape // fork: skin
import com.bydmate.app.ui.skin.Card // fork: skin
import androidx.compose.material3.CardDefaults
import com.bydmate.app.ui.skin.Text // fork: skin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.ui.home.graphite.TyrePressureUnit
import com.bydmate.app.ui.theme.*
import com.bydmate.app.util.APP_LANGUAGES

@Composable
internal fun AppSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val lang by viewModel.appLanguage.collectAsState()
    LanguageBlock(currentLang = lang, onLanguageChange = viewModel::setAppLanguage)
    val fontScale by viewModel.fontScale.collectAsState()
    FontScaleBlock(current = fontScale, onChange = viewModel::setFontScale)

    SectionHeader(text = stringResource(R.string.settings_app_units_header))
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingChipRow(
                title = stringResource(R.string.settings_app_distance_label),
                options = listOf(stringResource(R.string.settings_unit_km), stringResource(R.string.settings_unit_miles)),
                selectedIndex = if (state.units == "km") 0 else 1,
                onSelect = { idx -> viewModel.saveUnits(if (idx == 0) "km" else "miles") },
            )
            SettingDivider()
            SettingChipRow(
                title = stringResource(R.string.settings_app_pressure_unit_label),
                options = listOf(stringResource(R.string.settings_unit_bar), stringResource(R.string.settings_unit_psi)),
                selectedIndex = if (com.bydmate.app.ui.home.graphite.TyrePressureUnit.fromSetting(state.pressureUnit) == com.bydmate.app.ui.home.graphite.TyrePressureUnit.Unit.PSI) 1 else 0,
                onSelect = { idx ->
                    viewModel.savePressureUnit(
                        if (idx == 1) com.bydmate.app.ui.home.graphite.TyrePressureUnit.SETTING_PSI else com.bydmate.app.ui.home.graphite.TyrePressureUnit.SETTING_BAR
                    )
                },
            )
            SettingDivider()
            SettingChipRow(
                title = stringResource(R.string.settings_app_currency_label),
                options = SettingsRepository.CURRENCIES.map { it.code },
                selectedIndex = SettingsRepository.CURRENCIES.indexOfFirst { it.code == state.currency }.coerceAtLeast(0),
                onSelect = { idx -> viewModel.saveCurrency(SettingsRepository.CURRENCIES[idx].code) },
            )
            SettingDivider()
            val routeNavigatorIds = listOf(
                com.bydmate.app.data.automation.RouteNavigatorUris.YANDEX,
                com.bydmate.app.data.automation.RouteNavigatorUris.DGIS,
                com.bydmate.app.data.automation.RouteNavigatorUris.MAPS,
                com.bydmate.app.data.automation.RouteNavigatorUris.WAZE,
            )
            SettingChipRow(
                title = stringResource(R.string.settings_route_navigator_label),
                description = stringResource(R.string.settings_route_navigator_hint),
                options = listOf(
                    stringResource(R.string.settings_route_navigator_yandex),
                    stringResource(R.string.settings_route_navigator_dgis),
                    stringResource(R.string.settings_route_navigator_maps),
                    stringResource(R.string.settings_route_navigator_waze),
                ),
                selectedIndex = routeNavigatorIds.indexOf(state.routeNavigator).coerceAtLeast(0),
                onSelect = { viewModel.setRouteNavigator(routeNavigatorIds[it]) },
            )
            SettingDivider()
            SettingChipRow(
                title = stringResource(R.string.settings_map_tile_source_label),
                options = listOf("OpenStreetMap", "Amap"),
                selectedIndex = if (state.mapTileSource == "osm") 0 else 1,
                onSelect = { idx -> viewModel.saveMapTileSource(if (idx == 0) "osm" else "amap") },
            )
        }
    }

    SectionHeader(text = stringResource(R.string.settings_about_header))
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        val context = LocalContext.current
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("BYDMate v${state.appVersion}", color = TextPrimary, fontSize = 14.sp)
            Text(stringResource(R.string.settings_copyright), color = TextSecondary, fontSize = 14.sp)
            Text(
                text = "github.com/AndyShaman/BYDMate",
                color = AccentBlue,
                fontSize = 14.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/AndyShaman/BYDMate")))
                }
            )
            Text(
                text = stringResource(R.string.settings_weather_attribution),
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun LanguageBlock(
    currentLang: String,
    onLanguageChange: (String) -> Unit
) {
    // No Activity.recreate(): MainActivity listens to LocalePreferences,
    // mutates Resources.configuration in place, and re-provides
    // LocalConfiguration so every stringResource recomposes on next frame.
    val langCodes = APP_LANGUAGES.map { it.first }
    val langLabels = APP_LANGUAGES.map { it.second }
    SectionHeader(text = stringResource(R.string.settings_language_title))
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingChipRow(
                title = stringResource(R.string.settings_language_title),
                options = langLabels,
                selectedIndex = langCodes.indexOf(currentLang).coerceAtLeast(0),
                onSelect = { idx -> if (langCodes[idx] != currentLang) onLanguageChange(langCodes[idx]) },
            )
        }
    }
}

@Composable
private fun FontScaleBlock(
    current: Float,
    onChange: (Float) -> Unit
) {
    val scales = LocalePreferences.FONT_SCALES
    val labels = listOf(
        stringResource(R.string.settings_font_scale_normal),
        stringResource(R.string.settings_font_scale_large),
        stringResource(R.string.settings_font_scale_xlarge),
    )
    SectionHeader(text = stringResource(R.string.settings_font_scale_title))
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingChipRow(
                title = stringResource(R.string.settings_font_scale_title),
                description = stringResource(R.string.settings_font_scale_desc),
                options = labels,
                selectedIndex = scales.indexOf(current).coerceAtLeast(0),
                onSelect = { idx -> if (scales[idx] != current) onChange(scales[idx]) },
            )
        }
    }
}

/** Preset for the custom connection card: fills URL and model, key stays the user's. */
internal data class CustomPreset(val name: String, val baseUrl: String, val model: String, val hintRes: Int)
