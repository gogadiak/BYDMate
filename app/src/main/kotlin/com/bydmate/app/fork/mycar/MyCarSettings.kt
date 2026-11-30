package com.bydmate.app.fork.mycar

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * «Мой автомобиль» own settings in a small prefs file: the user's car name. Battery size and tank
 * live in their existing stores.
 * fork-local.
 */
class MyCarSettings(private val prefs: SharedPreferences) {

    private val nameState = MutableStateFlow(prefs.getString(KEY_NAME, "").orEmpty())
    val carName: StateFlow<String> = nameState.asStateFlow()

    fun setCarName(name: String) {
        prefs.edit().putString(KEY_NAME, name).apply()
        nameState.value = name
    }

    companion object {
        const val PREFS_NAME = "bydmate_fork_my_car"
        private const val KEY_NAME = "car_name"
    }
}
