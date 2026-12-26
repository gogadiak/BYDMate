package com.bydmate.app.ui.battery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.bydmate.app.R
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import java.util.Locale

/** The 12 V battery's days on the Settings board, and the live cells window its «Ячейки» button opens. */
@Composable
internal fun BatteriesCard(modifier: Modifier, vm: BatteryViewModel = hiltViewModel()) {
    val ui = vm.ui()
    // The BMS stream must not outlive the screen: a driver who leaves the app forgets the window.
    LifecycleStartEffect(vm) { onStopOrDispose { vm.closeWindow() } }
    V12Trend(ui.v12, modifier)
    ui.live?.let { BatteryCellsWindow(it, vm::closeWindow) }
}

/** The daily 12 V minimum: its last figure and verdict, then its days; before the first one, when it comes. */
@Composable
internal fun V12Trend(v12: V12History, modifier: Modifier) =
    BoardCard(R.drawable.gr_ic_battery, stringResource(R.string.battery_v12_title), modifier) {
        val last = v12.days.lastOrNull() ?: return@BoardCard GrNote(stringResource(R.string.battery_v12_none))
        val p = LocalGr.current
        val weak = v12.alert != null
        val ink = if (weak) p.heat else p.electric
        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(16))) {
            Column(Modifier.width(px(190)), Arrangement.spacedBy(px(8))) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(volts(last.minV), maxLines = 1, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = ink))
                    GrNote(stringResource(R.string.battery_unit_v), Modifier.padding(start = px(8), bottom = px(6)))
                }
                GrNote(stringResource(if (weak) R.string.battery_v12_weak else R.string.battery_verdict_ok), color = ink, maxLines = 2)
            }
            V12Chart(v12.days, Modifier.weight(1f).fillMaxHeight())
        }
    }

internal fun volts(v: Double): String = String.format(Locale.getDefault(), "%.1f", v)
