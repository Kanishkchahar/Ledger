package com.ledger.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ledger.app.data.TransactionType
import com.ledger.app.util.Formatting
import com.ledger.app.viewmodel.LedgerViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: LedgerViewModel,
    personId: Long,
    editingTransactionId: Long?,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var amountText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.GAVE) }
    var note by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var loaded by remember { mutableStateOf(editingTransactionId == null) }

    // Load existing transaction when editing
    LaunchedEffect(editingTransactionId) {
        if (editingTransactionId != null) {
            viewModel.getTransaction(editingTransactionId)?.let { txn ->
                amountText = if (txn.amount == txn.amount.toLong().toDouble()) txn.amount.toLong().toString() else txn.amount.toString()
                type = txn.type
                note = txn.note
                dateMillis = txn.date
            }
            loaded = true
        }
    }

    val calendar = remember { Calendar.getInstance() }

    fun openDatePicker() {
        calendar.timeInMillis = dateMillis
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val newCal = Calendar.getInstance()
                newCal.set(year, month, day)
                dateMillis = newCal.timeInMillis
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val amountValue = amountText.toDoubleOrNull()
    val isValid = amountValue != null && amountValue > 0.0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editingTransactionId == null) "Add Transaction" else "Edit Transaction") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (!loaded) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            // Type selector: I Gave / I Received
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TypeOption(
                    label = "I Gave",
                    selected = type == TransactionType.GAVE,
                    onSelect = { type = TransactionType.GAVE },
                    modifier = Modifier.weight(1f)
                )
                TypeOption(
                    label = "I Received",
                    selected = type == TransactionType.RECEIVED,
                    onSelect = { type = TransactionType.RECEIVED },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input -> if (input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = input },
                label = { Text("Amount (₹)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                )
            )

            TextButton(
                onClick = ::openDatePicker,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text("Date: ${Formatting.date(dateMillis)}")
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g. Lunch, Movie tickets, Loan") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )

            Button(
                onClick = {
                    val amt = amountValue ?: return@Button
                    if (editingTransactionId == null) {
                        viewModel.addTransaction(personId, type, amt, dateMillis, note) { onDone() }
                    } else {
                        // Reconstruct with same id/personId, updated fields
                        val updated = com.ledger.app.data.Transaction(
                            id = editingTransactionId,
                            personId = personId,
                            type = type,
                            amount = amt,
                            date = dateMillis,
                            note = note.trim()
                        )
                        viewModel.updateTransaction(updated) { onDone() }
                    }
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
                    .height(52.dp)
            ) {
                Text(if (editingTransactionId == null) "Save Transaction" else "Update Transaction")
            }
        }
    }
}

@Composable
private fun TypeOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .selectable(selected = selected, onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
