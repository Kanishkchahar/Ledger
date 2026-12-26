package com.ledger.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    GAVE,      // I gave money to them
    RECEIVED   // I received money from them
}

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("personId")]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val personId: Long,
    val type: TransactionType,
    val amount: Double,
    val date: Long,          // epoch millis, user-selected transaction date
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
