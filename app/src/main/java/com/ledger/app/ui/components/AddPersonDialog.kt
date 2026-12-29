package com.ledger.app.ui.components

import com.ledger.app.data.tr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
fun AddPersonDialog(
    initialName: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(if(initialName.isEmpty()) Icons.Outlined.PersonAdd else Icons.Outlined.Edit,null) },
        title = { Text(if (initialName.isEmpty()) tr("Add person","व्यक्ति जोड़ें") else tr("Rename person","नाम बदलें")) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Name","नाम")) },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank()
            ) { Text(if (initialName.isEmpty()) tr("Add","जोड़ें") else tr("Save","सहेजें")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel","रद्द करें")) }
        }
    )
}
