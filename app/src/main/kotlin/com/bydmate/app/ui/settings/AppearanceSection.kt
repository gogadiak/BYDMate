package com.bydmate.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrChart
import com.bydmate.app.ui.design.GrDashboard
import com.bydmate.app.ui.design.GrMaterial
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrScales
import com.bydmate.app.ui.design.GrScheme
import com.bydmate.app.ui.design.GrSeats
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import com.bydmate.app.util.APP_LANGUAGES

/** The look every page and window follows, what some cards show, and the language. */
@Composable
internal fun ColumnScope.AppearanceCard(viewModel: SettingsViewModel) {
    // No Activity.recreate(): MainActivity listens to LocalePreferences and re-provides LocalConfiguration in place.
    val language = viewModel.language()
    AppearanceRows(language, viewModel::setAppLanguage)
}

@Composable
internal fun ColumnScope.AppearanceRows(language: String, onLanguage: (String) -> Unit) =
    BoardCard(R.drawable.gr_ic_droplet, stringResource(R.string.settings_section_appearance), Modifier.weight(1f)) {
        val context = LocalContext.current
        val look = GraphiteLookState
        Row(Modifier.fillMaxWidth().weight(TILES_WEIGHT), Arrangement.spacedBy(px(GR_GAP))) {
            GrDashboard.entries.forEach { DashboardTile(it, it == look.dashboard, Modifier.weight(1f).fillMaxHeight()) { look.selectDashboard(context, it) } }
        }
        Row(Modifier.fillMaxWidth().weight(TILES_WEIGHT), Arrangement.spacedBy(px(GR_GAP))) {
            GrScheme.entries.forEach { SchemeTile(it, it == look.scheme, Modifier.weight(1f).fillMaxHeight()) { look.selectScheme(context, it) } }
        }
        val lang = LocalGrLang.current
        Choice(R.string.home_gr_set_material, GrMaterial.entries, look.material, { it.title(lang) }) { look.selectMaterial(context, it) }
        Choice(R.string.home_gr_set_scales, GrScales.entries, look.scales, {
            stringResource(if (it == GrScales.BARS) R.string.home_gr_set_scales_bars else R.string.home_gr_set_scales_dots)
        }) { look.selectScales(context, it) }
        Choice(R.string.home_gr_set_chart, GrChart.entries, look.chart, {
            stringResource(if (it == GrChart.COLUMNS) R.string.home_gr_set_chart_columns else R.string.home_gr_set_chart_lines)
        }) { look.selectChart(context, it) }
        Choice(R.string.home_gr_set_seats, GrSeats.entries, look.seats, {
            stringResource(if (it == GrSeats.HEAT) R.string.home_gr_set_seats_heat else R.string.home_gr_set_seats_vent)
        }) { look.selectSeats(context, it) }
        Choice(R.string.home_gr_set_gallery, listOf(false, true), look.galleryMap, {
            stringResource(if (it) R.string.home_gr_set_gallery_route else R.string.home_gr_set_gallery_photos)
        }) { look.selectGalleryMap(context, it) }
        Choice(R.string.settings_language_title, APP_LANGUAGES, APP_LANGUAGES.firstOrNull { it.first == language }, { it.second }) { onLanguage(it.first) }
    }

/** The dashboards' and the schemes' rows are higher than a [Choice]. */
private const val TILES_WEIGHT = 1.45f

/** A row of the card: its [title], then every option as a tile of the same width. */
@Composable
private fun <T> ColumnScope.Choice(title: Int, options: List<T>, selected: T?, name: @Composable (T) -> String, onSelect: (T) -> Unit) =
    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(GR_GAP)), Alignment.CenterVertically) {
        GrBody(stringResource(title), Modifier.width(px(156)), LocalGr.current.textSecondary, maxLines = 1)
        options.forEach { GrOption(name(it), it == selected, { if (it != selected) onSelect(it) }, Modifier.weight(1f).fillMaxHeight()) }
    }

/** A colour scheme: its card with the highlight, the fuel and the text colour on it, over its name. */
@Composable
private fun SchemeTile(scheme: GrScheme, on: Boolean, modifier: Modifier, onClick: () -> Unit) = GrTile(on, onClick, modifier) { ink ->
    val p = LocalGr.current
    val shape = RoundedCornerShape(px(14))
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(px(12))) {
        Row(
            Modifier.size(px(92), px(56)).clip(shape).background(scheme.palette.cardTop).border(px(1.5f), p.textTertiary.copy(alpha = 0.5f), shape),
            Arrangement.spacedBy(px(9), Alignment.CenterHorizontally), Alignment.CenterVertically,
        ) {
            listOf(scheme.palette.highlight, scheme.palette.fuel, scheme.palette.textPrimary).forEach { Box(Modifier.size(px(15)).clip(CircleShape).background(it)) }
        }
        GrBody(scheme.title, color = if (on) ink else p.textPrimary, maxLines = 1)
    }
}
