package com.example.financialcontrolapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.financialcontrolapp.data.local.entity.CachedNotificationEntity
import com.example.financialcontrolapp.data.local.entity.SenderPreferenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM cached_notifications WHERE isRead = 0 ORDER BY timestamp DESC")
    fun observeUnreadNotifications(): Flow<List<CachedNotificationEntity>>

    @Query("SELECT * FROM cached_notifications ORDER BY timestamp DESC")
    suspend fun getAllNotificationsOnce(): List<CachedNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notification: CachedNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notifications: List<CachedNotificationEntity>)

    @Query("UPDATE cached_notifications SET isRead = 1 WHERE notificationKey = :key")
    suspend fun markAsRead(key: String)

    @Query("UPDATE cached_notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAsRead()

    @Query("DELETE FROM cached_notifications WHERE notificationKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM cached_notifications WHERE isRead = 1 AND timestamp < :cutoffMillis")
    suspend fun deleteReadOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM cached_notifications")
    suspend fun deleteAllNotifications()

    // Sender Preferences (VIP & Muted)
    @Query("SELECT * FROM sender_preferences")
    fun observeSenderPreferences(): Flow<List<SenderPreferenceEntity>>

    @Query("SELECT * FROM sender_preferences")
    suspend fun getAllSenderPreferencesOnce(): List<SenderPreferenceEntity>

    @Query("SELECT * FROM sender_preferences WHERE senderKey = :senderKey LIMIT 1")
    suspend fun getSenderPreference(senderKey: String): SenderPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSenderPreference(preference: SenderPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSenderPreferences(preferences: List<SenderPreferenceEntity>)

    @Query("DELETE FROM sender_preferences")
    suspend fun deleteAllSenderPreferences()

    @Transaction
    suspend fun replaceAllNotifications(
        notifications: List<CachedNotificationEntity>,
        preferences: List<SenderPreferenceEntity>,
    ) {
        deleteAllNotifications()
        deleteAllSenderPreferences()
        insertAll(notifications)
        insertAllSenderPreferences(preferences)
    }
}
