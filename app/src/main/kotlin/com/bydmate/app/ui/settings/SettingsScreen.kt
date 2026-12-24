package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.bydmate.app.ui.battery.BatteriesCard
import com.bydmate.app.ui.design.SIDE_COLUMN
import com.bydmate.app.ui.design.px

/** Settings as a dashboard (owner, 2026-12-24): every choice on one page, on the home's three columns. */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state = viewModel.ui()
    SettingsBoard(
        left = {
            CarCard()
            BatteriesCard(Modifier.weight(1f))
            ServiceCard()
        },
        centre = { AppearanceCard(viewModel) },
        right = {
            HudCard(Modifier.weight(HUD_WEIGHT))
            AppCard(state, viewModel, Modifier.weight(APP_WEIGHT))
            BackupCard(state, viewModel, Modifier.weight(BACKUP_WEIGHT))
        },
    )
}

/** The columns are as wide as the home's. */
@Composable
internal fun SettingsBoard(left: @Composable ColumnScope.() -> Unit, centre: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit) =
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(px(20))) {
        val side = Modifier.width(px(SIDE_COLUMN)).fillMaxHeight()
        val gap = Arrangement.spacedBy(px(20))
        Column(side, gap, content = left)
        Column(Modifier.weight(1f).fillMaxHeight(), gap, content = centre)
        Column(side, gap, content = right)
    }

internal const val HUD_WEIGHT = 1.2f
internal const val APP_WEIGHT = 1.1f
internal const val BACKUP_WEIGHT = 0.95f
