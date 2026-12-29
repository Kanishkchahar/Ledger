package com.ledger.app.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

object Formatting {
    const val MAX = 999_999_999_999L
    fun paise(value: String): Long? {
        val text = value.trim()
        if (!Regex("""(?:\d{1,10}(?:\.\d{0,2})?|\.\d{1,2})""").matches(text)) return null
        return text.toBigDecimalOrNull()?.movePointRight(2)?.longValueExact()?.takeIf { it in 1..MAX }
    }
    fun decimal(value: Long) = BigDecimal.valueOf(value, 2).toPlainString()
    fun amount(value: Long): String = (if(value<0) "−₹" else "₹") + NumberFormat.getNumberInstance(Locale("en","IN")).apply {
        maximumFractionDigits = 2
    }.format(BigDecimal.valueOf(value, 2).abs())
    fun date(epoch: Long, pattern: String = "d MMM yyyy") =
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epoch))
    fun shift(epoch: Long, unit: Int, count: Int): Long = Calendar.getInstance().apply {
        timeInMillis = epoch
        add(unit, count)
    }.timeInMillis
    fun day(epoch: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = epoch
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    fun nextMonth(epoch: Long, anchor: Long): Long = Calendar.getInstance().apply {
        timeInMillis = epoch
        add(Calendar.MONTH, 1)
        val original = Calendar.getInstance().apply { timeInMillis = anchor }
        set(Calendar.DAY_OF_MONTH, minOf(original.get(Calendar.DAY_OF_MONTH), getActualMaximum(Calendar.DAY_OF_MONTH)))
    }.timeInMillis
    fun split(amount: Long, count: Int): List<Long> {
        require(count > 0 && amount >= count)
        return List(count) { amount / count + if (it < amount % count) 1 else 0 }
    }
    fun interest(principal: Long, annualRate: BigDecimal, months: Int): Long =
        principal.toBigDecimal().multiply(annualRate).multiply(months.toBigDecimal())
            .divide(1200.toBigDecimal(), 0, RoundingMode.HALF_UP).longValueExact()
}
