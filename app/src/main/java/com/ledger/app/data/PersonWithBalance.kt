package com.ledger.app.data

data class PersonWithBalance(
    val id: Long,
    val name: String,
    val color: Int,
    val due: Long?,
    val totalGiven: Long,
    val totalReceived: Long
) {
    val balance: Long get() = totalGiven - totalReceived
}
