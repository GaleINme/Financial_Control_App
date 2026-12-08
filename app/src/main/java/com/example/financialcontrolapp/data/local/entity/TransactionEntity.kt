package com.example.financialcontrolapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dedupeHash"]),
        Index(value = ["dateEpochMillis"]),
        Index(value = ["isPending"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateEpochMillis: Long,
    val merchant: String,
    val category: String,
    val amount: Double,
    val type: String, // "INCOME" or "EXPENSE"
    val account: String,
    val currency: String = "MYR",
    val dedupeHash: String,
    val isPending: Boolean = false,
    val isRecurring: Boolean = false,
    val source: String = "MANUAL", // "MANUAL", "CSV", "AI_STATEMENT", "NOTIFICATION"
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val TYPE_INCOME = "INCOME"
        const val TYPE_EXPENSE = "EXPENSE"

        const val SOURCE_MANUAL = "MANUAL"
        const val SOURCE_CSV = "CSV"
        const val SOURCE_AI_STATEMENT = "AI_STATEMENT"
        const val SOURCE_NOTIFICATION = "NOTIFICATION"

        val DEFAULT_CATEGORIES = listOf(
            "Food & Dining",
            "Groceries",
            "Transport",
            "Utilities",
            "Housing",
            "Shopping",
            "Health & Fitness",
            "Subscriptions",
            "Entertainment",
            "Salary",
            "Freelance & Business",
            "Investments",
            "Transfers",
            "Other",
        )
    }
}
