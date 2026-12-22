package com.bydmate.app.domain.battery

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.autoservice.BatteryReading
import com.bydmate.app.data.local.database.AppDatabase
import com.bydmate.app.data.local.entity.BatterySnapshotEntity
import com.bydmate.app.data.repository.BatteryHealthRepository
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.data.vehicle.VehicleApi
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The home's SoH when the BMS does not answer: the last one stored. Since 2.1.2 every day adds a 12 V row, often
 * before the BMS gave a SoH, and such a row must not hide the older value (audit of 2.1.4).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class SohFallbackTest {

    @Test
    fun `a newer row without a SoH does not hide the last known one`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.batterySnapshotDao()
            dao.insert(BatterySnapshotEntity(timestamp = 1_000L, socStart = 20, socEnd = 80, kwhCharged = 20.0, sohPercent = 97.0))
            dao.insert(BatterySnapshotEntity(timestamp = 2_000L, socStart = 60, socEnd = 60, kwhCharged = 0.0, voltage12v = 12.7))
            val silentBms = mockk<VehicleApi> {
                coEvery { isAvailable() } returns true
                coEvery { readBatterySnapshot() } returns BatteryReading(null, 60f, null, null, 12.7f, 0L)
            }

            val state = BatteryStateRepository(silentBms, BatteryHealthRepository(dao), mockk<SettingsRepository>(relaxed = true)).refresh()

            assertEquals(97f, state.sohPercent)
        } finally {
            db.close()
        }
    }
}
