package com.example.financialcontrolapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AiInsightDao {

    @Query("SELECT * FROM ai_insights WHERE module = :module ORDER BY createdAt DESC LIMIT 1")
    fun observeLatestForModule(module: String): Flow<AiInsightEntity?>

    @Query("SELECT * FROM ai_insights ORDER BY createdAt DESC")
    suspend fun getAllInsightsOnce(): List<AiInsightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(insight: AiInsightEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(insights: List<AiInsightEntity>)

    @Query("DELETE FROM ai_insights WHERE module = :module")
    suspend fun clearModule(module: String)

    @Query("DELETE FROM ai_insights")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(insights: List<AiInsightEntity>) {
        deleteAll()
        insertAll(insights)
    }
}
