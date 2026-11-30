package com.bydmate.app.fork.cells

import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.fork.cells.coolant.CoolantReader
import com.bydmate.app.fork.cells.coolant.HelperCoolantReader
import com.bydmate.app.fork.cells.motors.HelperMotorTempsReader
import com.bydmate.app.fork.cells.motors.MotorTempsReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The Leopard 5 coolant and motor / inverter °C readers behind the home's Temperature card. */
@Module
@InstallIn(SingletonComponent::class)
object ReadersModule {

    @Provides @Singleton
    fun provideCoolantReader(helper: HelperClient): CoolantReader = HelperCoolantReader(helper)

    @Provides @Singleton
    fun provideMotorTempsReader(helper: HelperClient): MotorTempsReader = HelperMotorTempsReader(helper)
}
