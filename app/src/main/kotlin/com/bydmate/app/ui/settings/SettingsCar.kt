package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.data.nativestack.VehicleKind
import com.bydmate.app.fork.mycar.MyCarViewModel
import com.bydmate.app.ui.battery.BatterySection

/** Settings › «Машина»: its name and sizes, the batteries, the tyre sensors and the faults. */
@Composable
internal fun CarSection() {
    CarFields()
    BatterySection {
        SettingDivider()
        TyreSensorsRow()
        SettingDivider()
        DiagnosticsRow()
    }
}

/** Name, battery size and, for a hybrid, tank size: the same keys the other screens use. */
@Composable
internal fun CarFields(vm: MyCarViewModel = hiltViewModel()) {
    val name by vm.carName.collectAsStateWithLifecycle()
    val driveKind by vm.driveKind.collectAsStateWithLifecycle()
    val battery by vm.batteryCapacity.collectAsStateWithLifecycle()
    val tank by vm.tankCapacity.collectAsStateWithLifecycle()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsTextField(
            stringResource(R.string.fork_my_car_name_label), name, vm::setCarName, KeyboardType.Text, modifier = Modifier.weight(2f),
        )
        SettingsTextField(
            stringResource(R.string.settings_battery_capacity_label), battery, vm::setBatteryCapacity, KeyboardType.Decimal,
            modifier = Modifier.weight(1f),
        )
        if (driveKind == VehicleKind.HYBRID) {
            SettingsTextField(
                stringResource(R.string.fork_my_car_tank_label), tank, vm::setTankCapacity, KeyboardType.Decimal, modifier = Modifier.weight(1f),
            )
        }
    }
}
