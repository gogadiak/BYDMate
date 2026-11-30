package com.bydmate.app.cluster

import com.bydmate.app.data.autoservice.AdbRestoreManager
import com.bydmate.app.data.vehicle.HelperBootstrap
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.hud.HudCheck
import com.bydmate.app.hud.HudController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Bridges the @Singleton HelperClient/HelperBootstrap/HudController/AdbRestoreManager
 * into SteeringWheelKeyService and SettingsScreen composables (framework-instantiated, not Hilt).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ClusterEntryPoint {
    fun helperClient(): HelperClient
    fun helperBootstrap(): HelperBootstrap
    fun hudController(): HudController
    fun adbRestoreManager(): AdbRestoreManager
    fun hudCheck(): HudCheck
}
