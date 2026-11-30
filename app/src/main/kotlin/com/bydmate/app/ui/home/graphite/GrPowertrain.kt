package com.bydmate.app.ui.home.graphite

import com.bydmate.app.fork.cells.motors.MotorTemps

/** Motor / inverter and coolant °C polled for the Temperature and Engine cards; null = not read (a dash). */
data class GrPowertrain(val temps: MotorTemps? = null, val coolantC: Int? = null)
