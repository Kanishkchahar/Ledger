package com.ledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ledger.app.data.PersonWithBalance
import com.ledger.app.ui.theme.IOweRed
import com.ledger.app.ui.theme.OwesMeGreen
import com.ledger.app.ui.theme.SettledGray
import com.ledger.app.util.Formatting
import kotlin.math.abs

@Composable
fun PersonRow(person: PersonWithBalance, onClick: () -> Unit) {
    val statusColor = when {
        person.balance > 0.005 -> OwesMeGreen
        person.balance < -0.005 -> IOweRed
        else -> SettledGray
    }
    val statusText = when {
        person.balance > 0.005 -> "Owes you"
        person.balance < -0.005 -> "You owe"
        else -> "Settled"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar circle with initial
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(statusColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = person.name.firstOrNull()?.uppercase() ?: "?",
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
            ) {
                Text(text = person.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor
                )
            }

            Text(
                text = if (abs(person.balance) < 0.005) "—" else Formatting.amount(abs(person.balance)),
                style = MaterialTheme.typography.titleMedium,
                color = statusColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
