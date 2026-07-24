package com.ledger.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {

    @Insert
    suspend fun insert(person: Person): Long

    @Update
    suspend fun update(person: Person)

    @Delete
    suspend fun delete(person: Person)

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getById(id: Long): Person?

    /**
     * Home screen data source: every person joined with their
     * SUM(gave) / SUM(received), computed in SQL. Optional `query`
     * powers the search box (empty string matches everyone).
     */
    @Query(
        """
        SELECT
            p.id AS id,
            p.name AS name,
            COALESCE(SUM(CASE WHEN t.type = 'GAVE' THEN t.amount ELSE 0 END), 0) AS totalGiven,
            COALESCE(SUM(CASE WHEN t.type = 'RECEIVED' THEN t.amount ELSE 0 END), 0) AS totalReceived
        FROM people p
        LEFT JOIN transactions t ON t.personId = p.id
        WHERE p.name LIKE '%' || :query || '%'
        GROUP BY p.id
        ORDER BY p.name COLLATE NOCASE ASC
        """
    )
    fun observePeopleWithBalance(query: String = ""): Flow<List<PersonWithBalance>>

    @Query(
        """
        SELECT
            p.id AS id,
            p.name AS name,
            COALESCE(SUM(CASE WHEN t.type = 'GAVE' THEN t.amount ELSE 0 END), 0) AS totalGiven,
            COALESCE(SUM(CASE WHEN t.type = 'RECEIVED' THEN t.amount ELSE 0 END), 0) AS totalReceived
        FROM people p
        LEFT JOIN transactions t ON t.personId = p.id
        WHERE p.id = :personId
        GROUP BY p.id
        """
    )
    fun observePersonWithBalance(personId: Long): Flow<PersonWithBalance?>
}
