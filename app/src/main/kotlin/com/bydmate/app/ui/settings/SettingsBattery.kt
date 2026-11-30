package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.bydmate.app.ui.skin.RoundedCornerShape // fork: skin
import com.bydmate.app.ui.skin.Card // fork: skin
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.ui.theme.*

@Composable
internal fun BatterySection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
) {
    SectionHeader(text = stringResource(R.string.settings_range_calc_section_header))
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
                title = stringResource(R.string.settings_range_calc_method_label),
                description = stringResource(R.string.settings_range_calc_method_desc),
                options = listOf(
                    stringResource(R.string.settings_range_calc_auto),
                    stringResource(R.string.settings_range_calc_manual),
                ),
                selectedIndex = if (state.rangeCalcMethod == SettingsRepository.RANGE_CALC_MANUAL) 1 else 0,
                onSelect = { idx ->
                    viewModel.saveRangeCalcMethod(
                        if (idx == 1) SettingsRepository.RANGE_CALC_MANUAL else SettingsRepository.RANGE_CALC_AUTO
                    )
                },
            )
            if (state.rangeCalcMethod == SettingsRepository.RANGE_CALC_MANUAL) {
                SettingDivider()
                SettingActionRow(
                    title = stringResource(R.string.settings_range_calc_edit_table_button),
                    description = stringResource(R.string.settings_range_calc_edit_table_desc),
                    buttonLabel = stringResource(R.string.settings_range_calc_edit_table_button),
                    onClick = { viewModel.showManualRangeTableDialog() },
                )
            }
        }
    }
}
