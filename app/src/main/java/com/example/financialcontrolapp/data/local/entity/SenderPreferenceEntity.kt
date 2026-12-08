package com.example.financialcontrolapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "sender_preferences")
data class SenderPreferenceEntity(
    @PrimaryKey
    val senderKey: String, // "$packageName|$senderName"
    val packageName: String,
    val senderName: String,
    val isVip: Boolean = false,
    val isMuted: Boolean = false,
)
