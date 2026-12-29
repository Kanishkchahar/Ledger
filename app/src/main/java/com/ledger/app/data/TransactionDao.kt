package com.ledger.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

private const val JOINED = """SELECT t.*, p.name FROM transactions t JOIN people p ON p.id=t.personId
    WHERE p.deleted=0 AND t.deleted=0 """
private const val ORDER = " ORDER BY t.date DESC, t.id DESC"

@Dao
interface TransactionDao {
    @Insert suspend fun insert(transaction: Transaction): Long
    @Update suspend fun update(transaction: Transaction)
    @Query("DELETE FROM transactions WHERE id=:id AND deleted=1") suspend fun purge(id: Long)
    @Query("SELECT * FROM transactions WHERE id=:id") suspend fun getById(id: Long): Transaction?
    @Query("SELECT * FROM transactions WHERE personId=:personId AND deleted=0 ORDER BY date DESC, id DESC LIMIT :limit")
    fun observeForPerson(personId: Long, limit: Int = -1): Flow<List<Transaction>>
    @Query(JOINED + ORDER) suspend fun entries(): List<Entry>
    @Query(JOINED + ORDER) fun observeEntries(): Flow<List<Entry>>
    @Query(JOINED + " AND nextRepeat<=:now") suspend fun repeats(now: Long): List<Entry>
    @Query("SELECT * FROM transactions ORDER BY id") suspend fun all(): List<Transaction>
    @Query("SELECT t.*,p.name FROM transactions t JOIN people p ON p.id=t.personId WHERE p.deleted=0 AND t.deleted=1")
    fun trash(): Flow<List<Entry>>
    @Query("SELECT * FROM receipts WHERE transactionId=:id") suspend fun receipt(id: Long): Receipt?
    @Query("DELETE FROM receipts WHERE transactionId=:id") suspend fun clearReceipt(id: Long)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun attach(receipt: Receipt)
}
