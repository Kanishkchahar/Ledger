package com.ledger.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): Transaction?

    @Query("SELECT * FROM transactions WHERE personId = :personId ORDER BY date DESC, id DESC")
    fun observeForPerson(personId: Long): Flow<List<Transaction>>

    // Used for full CSV export across everyone
    @Query(
        """
        SELECT t.* FROM transactions t
        ORDER BY t.date DESC, t.id DESC
        """
    )
    suspend fun getAll(): List<Transaction>
}
