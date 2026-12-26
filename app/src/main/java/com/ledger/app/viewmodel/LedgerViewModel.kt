package com.ledger.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ledger.app.data.LedgerRepository
import com.ledger.app.data.Person
import com.ledger.app.data.PersonWithBalance
import com.ledger.app.data.Transaction
import com.ledger.app.data.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LedgerViewModel(private val repository: LedgerRepository) : ViewModel() {

    // ---- Home screen ----

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val people: StateFlow<List<PersonWithBalance>> = _searchQuery
        .flatMapLatest { query -> repository.observePeople(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addPerson(name: String, onDone: (Long) -> Unit = {}) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.addPerson(name)
            onDone(id)
        }
    }

    fun deletePerson(person: Person) {
        viewModelScope.launch { repository.deletePerson(person) }
    }

    // ---- Person profile screen ----

    fun personState(personId: Long): StateFlow<PersonWithBalance?> =
        repository.observePerson(personId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun transactionsState(personId: Long): StateFlow<List<Transaction>> =
        repository.observeTransactions(personId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun renamePerson(person: Person, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.renamePerson(person, newName) }
    }

    // ---- Add / edit transaction ----

    fun addTransaction(personId: Long, type: TransactionType, amount: Double, date: Long, note: String, onDone: () -> Unit = {}) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.addTransaction(personId, type, amount, date, note)
            onDone()
        }
    }

    fun updateTransaction(transaction: Transaction, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateTransaction(transaction)
            onDone()
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { repository.deleteTransaction(transaction) }
    }

    suspend fun getTransaction(id: Long): Transaction? = repository.getTransaction(id)

    suspend fun getPerson(id: Long): Person? = repository.getPerson(id)

    suspend fun getAllTransactionsForExport() = repository.getAllTransactionsForExport()
}
