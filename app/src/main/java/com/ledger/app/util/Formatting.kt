package com.ledger.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatting {
    private val currencyFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    private val dateDisplayFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

    fun amount(value: Double): String = "₹${currencyFormat.format(value)}"

    fun date(epochMillis: Long): String = dateDisplayFormat.format(Date(epochMillis))
}
