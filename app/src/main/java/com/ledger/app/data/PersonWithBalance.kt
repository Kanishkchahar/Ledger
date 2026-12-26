package com.ledger.app.data

/**
 * Result of the aggregated Home-screen query: a person plus their
 * running totals, computed directly in SQL so the list stays fast
 * even with many people/transactions.
 */
data class PersonWithBalance(
    val id: Long,
    val name: String,
    val totalGiven: Double,
    val totalReceived: Double
) {
    // Positive balance = they owe ME. Negative = I owe THEM.
    val balance: Double get() = totalGiven - totalReceived
}
