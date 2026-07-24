package com.ledger.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ledger.app.data.Transaction
import com.ledger.app.data.TransactionType
import com.ledger.app.ui.theme.IOweRed
import com.ledger.app.ui.theme.OwesMeGreen
import com.ledger.app.ui.theme.SettledGray
import com.ledger.app.util.Formatting
import com.ledger.app.viewmodel.LedgerViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonProfileScreen(
    viewModel: LedgerViewModel,
    personId: Long,
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit
) {
    val person by remember(personId) { viewModel.personState(personId) }.collectAsState()
    val transactions by remember(personId) { viewModel.transactionsState(personId) }.collectAsState()
    var transactionToDelete by remember { mutableStateOf<Transaction?>(null) }

    val balance = person?.balance ?: 0.0
    val statusColor = when {
        balance > 0.005 -> OwesMeGreen
        balance < -0.005 -> IOweRed
        else -> SettledGray
    }
    val statusLabel = when {
        balance > 0.005 -> "Owes you"
        balance < -0.005 -> "You owe"
        else -> "Settled up"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(person?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTransaction) {
                Icon(Icons.Filled.Add, contentDescription = "Add transaction")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

            // Balance summary card
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(statusLabel, color = statusColor, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (abs(balance) < 0.005) Formatting.amount(0.0) else Formatting.amount(abs(balance)),
                        style = MaterialTheme.typography.headlineMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Given", style = MaterialTheme.typography.bodyMedium, color = SettledGray)
                            Text(Formatting.amount(person?.totalGiven ?: 0.0), style = MaterialTheme.typography.titleMedium)
                        }
                        Column {
                            Text("Total Received", style = MaterialTheme.typography.bodyMedium, color = SettledGray)
                            Text(Formatting.amount(person?.totalReceived ?: 0.0), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            Text(
                "History",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            if (transactions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("No transactions yet", color = SettledGray)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(transactions, key = { it.id }) { txn ->
                        TransactionRow(
                            transaction = txn,
                            onEdit = { onEditTransaction(txn.id) },
                            onDeleteRequest = { transactionToDelete = txn }
                        )
                    }
                }
            }
        }
    }

    transactionToDelete?.let { txn ->
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("Delete transaction?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTransaction(txn)
                    transactionToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransactionRow(
    transaction: Transaction,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val isGave = transaction.type == TransactionType.GAVE
    val amountColor = if (isGave) IOweRed else OwesMeGreen
    val sign = if (isGave) "-" else "+"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .combinedClickable(onClick = { showMenu = true }, onLongClick = { showMenu = true }),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isGave) "I Gave" else "I Received",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (transaction.note.isNotBlank()) {
                    Text(transaction.note, style = MaterialTheme.typography.bodyMedium, color = SettledGray)
                }
                Text(Formatting.date(transaction.date), style = MaterialTheme.typography.bodyMedium, color = SettledGray)
            }
            Text(
                text = "$sign${Formatting.amount(transaction.amount)}",
                color = amountColor,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    Box {
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("Edit") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = { showMenu = false; onEdit() }
            )
            DropdownMenuItem(
                text = { Text("Delete") },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = { showMenu = false; onDeleteRequest() }
            )
        }
    }
}
