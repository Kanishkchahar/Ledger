package com.ledger.app.data

import androidx.room.*

enum class TransactionType { GAVE, RECEIVED }

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(entity = Person::class, parentColumns = ["id"],
        childColumns = ["personId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("personId", "deleted", "date")]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val type: TransactionType,
    val amount: Long, // Integer paise throughout storage, calculations and UI.
    val date: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val account: String = "Cash",
    val category: String = "Other",
    val nextRepeat: Long? = null,
    val deleted: Boolean = false
)

@Entity(tableName = "receipts", foreignKeys = [ForeignKey(entity = Transaction::class,
    parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE)])
class Receipt(@PrimaryKey val transactionId: Long, val jpeg: ByteArray)

data class Entry(@Embedded val txn: Transaction, val name: String)
