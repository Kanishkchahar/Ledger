package com.ledger.app.data

import androidx.room.withTransaction
import com.ledger.app.util.Formatting
import javax.inject.Inject

class LedgerRepository @Inject constructor(val db: LedgerDatabase) {
    val people = db.personDao()
    val txns = db.transactionDao()
    fun observePeople(query: String) = people.observePeopleWithBalance(query)
    fun observePerson(id: Long) = people.observePersonWithBalance(id)
    fun observeTransactions(id: Long, limit: Int = -1) = txns.observeForPerson(id, limit)
    suspend fun addPerson(name: String): Long {
        require(name.isNotBlank())
        return people.insert(Person(name = name.trim()))
    }
    suspend fun getPerson(id: Long) = people.getById(id)
    suspend fun getTransaction(id: Long) = txns.getById(id)
    suspend fun deletePerson(person: Person) = people.update(person.copy(deleted = true))
    suspend fun addTransaction(personId: Long, type: TransactionType, amount: Long, date: Long, note: String) =
        save(Transaction(personId = personId, type = type, amount = amount, date = date, note = note.trim()))

    suspend fun save(t: Transaction, image: ByteArray? = null, removeImage: Boolean = false): Long = db.withTransaction {
        require(t.amount in 1..Formatting.MAX && people.getById(t.personId)?.deleted == false)
        val id = if (t.id == 0L) txns.insert(t) else {
            require(txns.getById(t.id)?.personId == t.personId)
            txns.update(t)
            t.id
        }
        if (image != null) txns.attach(Receipt(id, image)) else if (removeImage) txns.clearReceipt(id)
        val person = requireNotNull(people.getById(t.personId))
        if (person.due != null && people.balance(t.personId) == 0L) {
            people.update(person.copy(due = null))
        }
        id
    }

    suspend fun split(ids: List<Long>, total: Long, note: String, account: String) = db.withTransaction {
        require(ids.isNotEmpty() && ids.distinct().size == ids.size)
        val shares = Formatting.split(total, ids.size + 1)
        val now = System.currentTimeMillis()
        ids.forEachIndexed { index, id ->
            save(Transaction(personId=id, type=TransactionType.GAVE, amount=shares[index+1],
                date=now, note=note, account=account, category="Split"))
        }
    }

    suspend fun repeatDue(now: Long) = db.withTransaction {
        txns.repeats(now).forEach { entry ->
            val t = entry.txn
            var next = requireNotNull(t.nextRepeat)
            var count = 0
            while (next <= now && count++ < 120) {
                save(t.copy(id=0, date=next, nextRepeat=null, createdAt=now))
                next = Formatting.nextMonth(next, t.date)
            }
            txns.update(t.copy(nextRepeat=next))
        }
    }
}
