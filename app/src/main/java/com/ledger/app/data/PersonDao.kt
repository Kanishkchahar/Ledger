package com.ledger.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

private const val TOTALS = """
    SELECT p.id, p.name, p.color, p.due,
      COALESCE(SUM(CASE WHEN t.type = 'GAVE' THEN t.amount ELSE 0 END),0) totalGiven,
      COALESCE(SUM(CASE WHEN t.type = 'RECEIVED' THEN t.amount ELSE 0 END),0) totalReceived
    FROM people p LEFT JOIN transactions t ON p.id=t.personId AND t.deleted=0
    WHERE p.deleted=0
"""

@Dao
interface PersonDao {
    @Insert suspend fun insert(person: Person): Long
    @Query("SELECT COALESCE(SUM(CASE WHEN type='GAVE' THEN amount ELSE -amount END),0) FROM transactions WHERE personId=:id AND deleted=0")
    suspend fun balance(id: Long): Long
    @Update suspend fun update(person: Person)
    @Query("DELETE FROM people WHERE id=:id AND deleted=1") suspend fun purge(id: Long)
    @Query("DELETE FROM people") suspend fun clear()
    @Query("SELECT * FROM people WHERE id=:id") suspend fun getById(id: Long): Person?
    @Query("SELECT * FROM people ORDER BY id") suspend fun all(): List<Person>
    @Query("SELECT * FROM people WHERE deleted=1") fun trash(): Flow<List<Person>>
    @Query(TOTALS + " AND instr(lower(p.name),lower(:query))>0 GROUP BY p.id ORDER BY p.name COLLATE NOCASE")
    fun observePeopleWithBalance(query: String = ""): Flow<List<PersonWithBalance>>
    @Query(TOTALS + " AND p.id=:personId GROUP BY p.id")
    fun observePersonWithBalance(personId: Long): Flow<PersonWithBalance?>
    @Query(TOTALS + " GROUP BY p.id") suspend fun totals(): List<PersonWithBalance>
}
