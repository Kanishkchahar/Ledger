package com.ledger.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ledger.app.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class LedgerViewModel(val repo: LedgerRepository) : ViewModel() {
    val searchQuery = MutableStateFlow("")
    val people = repo.observePeople("").stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val entries = repo.txns.observeEntries().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000), emptyList())
    val failures = MutableSharedFlow<String>(extraBufferCapacity=2)
    fun runTask(block: suspend () -> Unit) = viewModelScope.launch {
        try { block() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { failures.emit("Could not save. Check the entry and try again.") }
    }
    fun addPerson(name: String, done: (Long)->Unit) = runTask { done(repo.addPerson(name)) }
    fun editPerson(id: Long, edit: (Person)->Person) = runTask {
        repo.people.update(edit(requireNotNull(repo.getPerson(id))))
    }
    fun deletePerson(id: Long, done: ()->Unit) = runTask {
        repo.deletePerson(requireNotNull(repo.getPerson(id)))
        done()
    }
}
