package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CarCrash
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.TireRepair
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.data.nativestack.VehicleKind
import com.bydmate.app.fork.mycar.MyCarViewModel
import com.bydmate.app.ui.battery.BatteryViewModel
import com.bydmate.app.ui.design.BoardCard
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrField
import com.bydmate.app.ui.design.GrFigure
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.TileRow
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.tech.DiagnosticsViewModel
import com.bydmate.app.ui.tech.DiagnosticsWindow
import com.bydmate.app.ui.tech.TyreIdsViewModel
import com.bydmate.app.ui.tech.TyreWindow

/** The car's name and sizes; a tap opens them for editing. */
@Composable
internal fun CarCard(vm: MyCarViewModel = hiltViewModel()) {
    val name by vm.carName.collectAsStateWithLifecycle()
    val driveKind by vm.driveKind.collectAsStateWithLifecycle()
    val battery by vm.batteryCapacity.collectAsStateWithLifecycle()
    val tank by vm.tankCapacity.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    val hybrid = driveKind == VehicleKind.HYBRID
    CarFigures(name, battery, tank.takeIf { hybrid }) { editing = true }
    if (editing) {
        GrWindow(R.drawable.gr_ic_car, stringResource(R.string.settings_section_car), { editing = false }, QUESTION_W) {
            CarField(R.string.fork_my_car_name_label, name, KeyboardType.Text, vm::setCarName)
            CarField(R.string.settings_battery_capacity_label, battery, KeyboardType.Decimal, vm::setBatteryCapacity)
            if (hybrid) CarField(R.string.fork_my_car_tank_label, tank, KeyboardType.Decimal, vm::setTankCapacity)
        }
    }
}

/** [tank] null: an electric car. */
@Composable
internal fun CarFigures(name: String, battery: String, tank: String?, onEdit: () -> Unit) =
    BoardCard(R.drawable.gr_ic_car, stringResource(R.string.settings_section_car), Modifier.height(px(246)).grPress(onClick = onEdit)) {
        val words = LocalGrLang.current.words
        TileRow {
            GrFigure(stringResource(R.string.fork_my_car_name_label), name, "", Modifier.weight(1.5f).fillMaxHeight())
            GrFigure(stringResource(R.string.settings_battery_capacity_label), battery, words.kwh, Modifier.weight(1f).fillMaxHeight())
            if (tank != null) GrFigure(stringResource(R.string.fork_my_car_tank_label), tank, words.litre, Modifier.weight(0.8f).fillMaxHeight())
        }
    }

@Composable
private fun CarField(label: Int, value: String, keyboard: KeyboardType, onChange: (String) -> Unit) = GrField(
    value, onChange, Modifier.padding(bottom = px(20)).fillMaxWidth(), stringResource(label), keyboard = KeyboardOptions(keyboardType = keyboard),
)

/** What looks into the car: the live cells, the tyre sensors, the modules' faults, and what else it has. */
@Composable
internal fun ServiceCard(
    batteries: BatteryViewModel = hiltViewModel(), tyres: TyreIdsViewModel = hiltViewModel(), faults: DiagnosticsViewModel = hiltViewModel(),
) {
    ServiceButtons(batteries::openWindow, tyres::open, faults::open, {})
    TyreWindow(tyres)
    DiagnosticsWindow(faults)
}

@Composable
internal fun ServiceButtons(onCells: () -> Unit, onTyres: () -> Unit, onFaults: () -> Unit, onExplore: () -> Unit) =
    BoardCard(R.drawable.gr_ic_gauge, stringResource(R.string.settings_section_service), Modifier.height(px(292))) {
        TileRow { tile ->
            GrButton(Icons.Outlined.BatteryChargingFull, stringResource(R.string.settings_cells_title), onCells, tile)
            GrButton(Icons.Outlined.TireRepair, stringResource(R.string.settings_tyre_sensors_title), onTyres, tile)
        }
        TileRow { tile ->
            GrButton(Icons.Outlined.CarCrash, stringResource(R.string.settings_diag_title), onFaults, tile)
            GrButton(Icons.Outlined.Radar, stringResource(R.string.explore_title), onExplore, tile)
        }
    }
