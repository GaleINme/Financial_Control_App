package com.example.financialcontrolapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "cached_notifications",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["senderKey"]),
        Index(value = ["isRead"]),
    ],
)
data class CachedNotificationEntity(
    @PrimaryKey
    val notificationKey: String,
    val packageName: String,
    val appSource: String, // "WhatsApp", "WhatsApp Business", "Messenger", "Instagram"
    val senderName: String,
    val conversationTitle: String? = null,
    val messagePreview: String,
    val timestamp: Long,
    val isRead: Boolean = false,
    val hasInlineReply: Boolean = false,
    val senderKey: String,
)
