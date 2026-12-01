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
import com.bydmate.app.ui.home.graphite.GrMaterial
import com.bydmate.app.ui.home.graphite.GrFont
import com.bydmate.app.ui.home.graphite.GrRelief
import com.bydmate.app.ui.home.graphite.GrScheme
import com.bydmate.app.ui.home.graphite.GrRightBottom
import com.bydmate.app.ui.home.graphite.GrCenterBottom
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

/** The Graphite look: scheme, font, material, relief and edges; the whole app follows it. */
@Composable
private fun GraphiteLookRows() {
    val context = LocalContext.current
    val lang = rememberGrLang()
    val schemes = GrScheme.entries
    val materials = GrMaterial.entries
    val reliefs = GrRelief.entries
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_scheme),
        description = stringResource(R.string.home_gr_set_scheme_desc_app),
        // Scheme names are names: the same in every language.
        options = schemes.map { it.title },
        selectedIndex = schemes.indexOf(GraphiteLookState.scheme),
        onSelect = { GraphiteLookState.selectScheme(context, schemes[it]) },
    )
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_font),
        // Font names are names: the same in every language.
        options = GrFont.entries.map { it.title },
        selectedIndex = GrFont.entries.indexOf(GraphiteLookState.font),
        onSelect = { GraphiteLookState.selectFont(context, GrFont.entries[it]) },
    )
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_material),
        description = stringResource(R.string.home_gr_set_material_desc),
        options = materials.map { it.title(lang) },
        selectedIndex = materials.indexOf(GraphiteLookState.material),
        onSelect = { GraphiteLookState.selectMaterial(context, materials[it]) },
    )
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_relief),
        options = reliefs.map { it.title(lang) },
        selectedIndex = reliefs.indexOf(GraphiteLookState.relief),
        onSelect = { GraphiteLookState.selectRelief(context, reliefs[it]) },
    )
    SettingToggleRow(
        title = stringResource(R.string.home_gr_set_edges),
        description = stringResource(R.string.home_gr_set_edges_desc),
        checked = GraphiteLookState.edges25d,
        onCheckedChange = { GraphiteLookState.selectEdges25d(context, it) },
    )
    // Owner (2026-12-01): the player has its own place now (bottom left), so the swap is gone;
    // instead two cards can be chosen, and the photo card's route guidance can be switched off.
    val rightBottom = GrRightBottom.entries
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_right_bottom),
        description = stringResource(R.string.home_gr_set_right_bottom_desc),
        options = listOf(stringResource(R.string.home_gr_opt_tires), stringResource(R.string.home_gr_opt_weather)),
        selectedIndex = rightBottom.indexOf(GraphiteLookState.rightBottom),
        onSelect = { GraphiteLookState.selectRightBottom(context, rightBottom[it]) },
    )
    val centerBottom = GrCenterBottom.entries
    SettingChipRow(
        title = stringResource(R.string.home_gr_set_center_bottom),
        description = stringResource(R.string.home_gr_set_center_bottom_desc),
        options = listOf(stringResource(R.string.home_gr_opt_energy), stringResource(R.string.home_gr_opt_geography)),
        selectedIndex = centerBottom.indexOf(GraphiteLookState.centerBottom),
        onSelect = { GraphiteLookState.selectCenterBottom(context, centerBottom[it]) },
    )
    SettingToggleRow(
        title = stringResource(R.string.home_gr_set_gallery_map),
        description = stringResource(R.string.home_gr_set_gallery_map_desc),
        checked = GraphiteLookState.galleryMap,
        onCheckedChange = { GraphiteLookState.selectGalleryMap(context, it) },
    )
}
