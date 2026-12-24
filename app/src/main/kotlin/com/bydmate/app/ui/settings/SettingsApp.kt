package com.bydmate.app.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.bydmate.app.BuildConfig
import com.bydmate.app.R
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GrToggle
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.TileRow
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.tech.CommandJournalViewModel
import com.bydmate.app.ui.tech.CommandJournalWindow
import com.bydmate.app.util.AutostartScreen

/** The app itself: its update, the start with the car, the ADB it lives on, the journal. */
@Composable
internal fun AppCard(state: SettingsUiState, viewModel: SettingsViewModel, modifier: Modifier) = AppTiles(
    modifier, listOf({ UpdateTile(it) }, { AutostartTile(state.lastBootInfo, it) }, { AdbTile(viewModel, it) }, { JournalTile(it) }),
)

/** The card: its [tiles] two a row, the notice under them. */
@Composable
internal fun AppTiles(modifier: Modifier, tiles: List<@Composable (Modifier) -> Unit>) =
    BoardCard(R.drawable.gr_ic_chip, "BYD Friend ${BuildConfig.VERSION_NAME}", modifier) {
        tiles.chunked(2).forEach { row -> TileRow { tile -> row.forEach { it(tile) } } }
        // PolyForm Noncommercial: every copy carries the licensor's Required Notice.
        Text(
            stringResource(R.string.settings_based_on), maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = grStyle(NOTICE, GrType.W_CAPTION, color = LocalGr.current.caption, tnum = false),
        )
    }

private const val NOTICE = 18f

/** [lastBoot]: when the app last started with the car; a tap opens the system's own list. */
@Composable
internal fun AutostartTile(lastBoot: String?, modifier: Modifier) {
    val context = LocalContext.current
    GrToggle(
        Icons.Outlined.PowerSettingsNew, stringResource(R.string.settings_autostart_title),
        lastBoot ?: stringResource(R.string.settings_autostart_not_recorded), lastBoot != null, { AutostartScreen.open(context) }, modifier,
    )
}

/** The temporary «Журнал» (2.0.2): raw values and the last commands, for a photo to the developer. */
@Composable
private fun JournalTile(modifier: Modifier, viewModel: CommandJournalViewModel = hiltViewModel()) {
    JournalTile(modifier, viewModel::open)
    CommandJournalWindow(viewModel)
}

@Composable
internal fun JournalTile(modifier: Modifier, onClick: () -> Unit) = GrToggle(
    Icons.AutoMirrored.Outlined.ReceiptLong, stringResource(R.string.settings_journal_title), stringResource(R.string.settings_journal_desc),
    on = false, onClick, modifier,
)
