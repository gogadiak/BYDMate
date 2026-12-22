package com.bydmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.bydmate.app.data.local.entity.BatterySnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BatterySnapshotDao {
    @Insert
    suspend fun insert(snapshot: BatterySnapshotEntity): Long

    @Query("SELECT * FROM battery_snapshots ORDER BY timestamp DESC")
    fun getAll(): Flow<List<BatterySnapshotEntity>>

    /** The newest plausible SoH: a daily 12 V row may have none (range: DailyBatteryRules.validBmsSoh). */
    @Query("SELECT soh_percent FROM battery_snapshots WHERE soh_percent BETWEEN 50 AND 100 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastSoh(): Double?
}
