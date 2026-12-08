package com.example.financialcontrolapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthSnapshotDao {

    @Query("SELECT * FROM health_snapshots ORDER BY dateEpochDay DESC LIMIT :limit")
    fun observeRecentSnapshots(limit: Int = 30): Flow<List<HealthSnapshotEntity>>

    @Query("SELECT * FROM health_snapshots WHERE dateEpochDay = :epochDay LIMIT 1")
    fun observeSnapshotForDay(epochDay: Long): Flow<HealthSnapshotEntity?>

    @Query("SELECT * FROM health_snapshots WHERE dateEpochDay = :epochDay LIMIT 1")
    suspend fun getSnapshotForDay(epochDay: Long): HealthSnapshotEntity?

    @Query("SELECT * FROM health_snapshots ORDER BY dateEpochDay DESC LIMIT :limit")
    suspend fun getRecentSnapshotsOnce(limit: Int = 14): List<HealthSnapshotEntity>

    @Query("SELECT * FROM health_snapshots ORDER BY dateEpochDay DESC")
    suspend fun getAllSnapshotsOnce(): List<HealthSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: HealthSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(snapshots: List<HealthSnapshotEntity>)

    @Query("DELETE FROM health_snapshots")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(snapshots: List<HealthSnapshotEntity>) {
        deleteAll()
        upsertAll(snapshots)
    }
}
