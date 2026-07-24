package com.ledger.app.data

import kotlinx.coroutines.flow.Flow

class LedgerRepository(private val db: LedgerDatabase) {

    private val personDao = db.personDao()
    private val transactionDao = db.transactionDao()

    // ---- People ----

    fun observePeople(query: String): Flow<List<PersonWithBalance>> =
        personDao.observePeopleWithBalance(query)

    fun observePerson(personId: Long): Flow<PersonWithBalance?> =
        personDao.observePersonWithBalance(personId)

    suspend fun addPerson(name: String): Long = personDao.insert(Person(name = name.trim()))

    suspend fun renamePerson(person: Person, newName: String) =
        personDao.update(person.copy(name = newName.trim()))

    suspend fun deletePerson(person: Person) = personDao.delete(person)

    suspend fun getPerson(id: Long): Person? = personDao.getById(id)

    // ---- Transactions ----

    fun observeTransactions(personId: Long): Flow<List<Transaction>> =
        transactionDao.observeForPerson(personId)

    suspend fun addTransaction(
        personId: Long,
        type: TransactionType,
        amount: Double,
        date: Long,
        note: String
    ): Long = transactionDao.insert(
        Transaction(personId = personId, type = type, amount = amount, date = date, note = note.trim())
    )

    suspend fun updateTransaction(transaction: Transaction) = transactionDao.update(transaction)

    suspend fun deleteTransaction(transaction: Transaction) = transactionDao.delete(transaction)

    suspend fun getTransaction(id: Long): Transaction? = transactionDao.getById(id)

    // ---- Export ----

    /** All transactions joined with person names, for CSV export. */
    suspend fun getAllTransactionsForExport(): List<Pair<Person, Transaction>> {
        val txns = transactionDao.getAll()
        val peopleCache = HashMap<Long, Person?>()
        return txns.mapNotNull { t ->
            val person = peopleCache.getOrPut(t.personId) {
                // Small dataset assumption (personal-use app) — fine to look up per row.
                null
            } ?: personDao.getById(t.personId).also { peopleCache[t.personId] = it }
            person?.let { it to t }
        }
    }
}
