package com.example.financialcontrolapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.financialcontrolapp.data.local.dao.AiInsightDao
import com.example.financialcontrolapp.data.local.dao.HealthSnapshotDao
import com.example.financialcontrolapp.data.local.dao.MealDao
import com.example.financialcontrolapp.data.local.dao.NotificationDao
import com.example.financialcontrolapp.data.local.dao.TransactionDao
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.CachedNotificationEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.data.local.entity.MealEntity
import com.example.financialcontrolapp.data.local.entity.SenderPreferenceEntity
import com.example.financialcontrolapp.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        MealEntity::class,
        HealthSnapshotEntity::class,
        CachedNotificationEntity::class,
        SenderPreferenceEntity::class,
        AiInsightEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun mealDao(): MealDao
    abstract fun healthSnapshotDao(): HealthSnapshotDao
    abstract fun notificationDao(): NotificationDao
    abstract fun aiInsightDao(): AiInsightDao

    companion object {
        private const val DATABASE_NAME = "pulse_command_center.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
