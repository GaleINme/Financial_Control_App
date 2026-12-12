package com.example.financialcontrolapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.financialcontrolapp.data.local.entity.MealEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {

    @Query("SELECT * FROM meals ORDER BY timestamp DESC")
    fun observeAllMeals(): Flow<List<MealEntity>>

    @Query(
        """
        SELECT * FROM meals
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
        ORDER BY timestamp DESC
        """,
    )
    fun observeMealsInRange(startMillis: Long, endMillis: Long): Flow<List<MealEntity>>

    @Query(
        """
        SELECT * FROM meals
        WHERE timestamp >= :sinceMillis
        ORDER BY timestamp DESC
        """,
    )
    suspend fun getMealsSince(sinceMillis: Long): List<MealEntity>

    @Query("SELECT * FROM meals ORDER BY timestamp DESC")
    suspend fun getAllMealsOnce(): List<MealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(meals: List<MealEntity>)

    @Update
    suspend fun update(meal: MealEntity)

    @Query("SELECT * FROM meals WHERE id = :id LIMIT 1")
    suspend fun getMealById(id: Long): MealEntity?

    @Query("DELETE FROM meals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM meals")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(meals: List<MealEntity>) {
        deleteAll()
        insertAll(meals)
    }
}
