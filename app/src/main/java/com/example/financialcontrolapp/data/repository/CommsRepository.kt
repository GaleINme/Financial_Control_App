package com.example.financialcontrolapp.data.repository

import android.content.Context
import com.example.financialcontrolapp.data.local.dao.NotificationDao
import com.example.financialcontrolapp.data.local.entity.CachedNotificationEntity
import com.example.financialcontrolapp.data.local.entity.SenderPreferenceEntity
import com.example.financialcontrolapp.service.notifications.NotificationActionCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class CommsFeedItem(
    val notificationKey: String,
    val packageName: String,
    val appSource: String,
    val senderName: String,
    val conversationTitle: String?,
    val messagePreview: String,
    val timestamp: Long,
    val isVip: Boolean,
    val isMuted: Boolean,
    val canInlineReply: Boolean,
    val senderKey: String,
)

class CommsRepository(
    private val context: Context,
    private val notificationDao: NotificationDao,
) {

    fun observeUnreadFeed(): Flow<List<CommsFeedItem>> {
        return combine(
            notificationDao.observeUnreadNotifications(),
            notificationDao.observeSenderPreferences(),
        ) { notifications, prefs ->
            val prefByKey = prefs.associateBy { it.senderKey }
            notifications.map { item ->
                val pref = prefByKey[item.senderKey]
                CommsFeedItem(
                    notificationKey = item.notificationKey,
                    packageName = item.packageName,
                    appSource = item.appSource,
                    senderName = item.senderName,
                    conversationTitle = item.conversationTitle,
                    messagePreview = item.messagePreview,
                    timestamp = item.timestamp,
                    isVip = pref?.isVip == true,
                    isMuted = pref?.isMuted == true,
                    canInlineReply = item.hasInlineReply && NotificationActionCache.hasInlineReply(item.notificationKey),
                    senderKey = item.senderKey,
                )
            }.sortedWith(compareByDescending<CommsFeedItem> { it.isVip }.thenByDescending { it.timestamp })
        }
    }

    fun observeSenderPreferences(): Flow<List<SenderPreferenceEntity>> =
        notificationDao.observeSenderPreferences()

    suspend fun markAsRead(notificationKey: String) {
        notificationDao.markAsRead(notificationKey)
    }

    suspend fun markAllAsRead() {
        notificationDao.markAllAsRead()
    }

    suspend fun toggleVip(item: CommsFeedItem) {
        val current = notificationDao.getSenderPreference(item.senderKey)
        val nextVip = !(current?.isVip ?: item.isVip)
        notificationDao.upsertSenderPreference(
            SenderPreferenceEntity(
                senderKey = item.senderKey,
                packageName = item.packageName,
                senderName = item.senderName,
                isVip = nextVip,
                isMuted = if (nextVip) false else (current?.isMuted ?: false),
            ),
        )
    }

    suspend fun toggleMuted(senderKey: String, packageName: String, senderName: String) {
        val current = notificationDao.getSenderPreference(senderKey)
        val nextMuted = !(current?.isMuted ?: false)
        notificationDao.upsertSenderPreference(
            SenderPreferenceEntity(
                senderKey = senderKey,
                packageName = packageName,
                senderName = senderName,
                isVip = if (nextMuted) false else (current?.isVip ?: false),
                isMuted = nextMuted,
            ),
        )
    }

    fun openConversation(item: CommsFeedItem): Boolean {
        return NotificationActionCache.openConversation(
            context = context,
            key = item.notificationKey,
            fallbackPackageName = item.packageName,
        )
    }

    suspend fun sendInlineReply(item: CommsFeedItem, message: String): Result<Unit> {
        val result = NotificationActionCache.sendInlineReply(
            context = context,
            key = item.notificationKey,
            message = message,
        )
        if (result.isSuccess) {
            notificationDao.markAsRead(item.notificationKey)
        }
        return result
    }
}
