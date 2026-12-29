package com.ledger.app

import com.ledger.app.util.Formatting
import com.ledger.app.util.SmartEntry
import com.ledger.app.data.TransactionType
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class MoneyTest {
    @Test fun amounts() {
        assertEquals(10L,Formatting.paise(".1"))
        assertEquals(101L,Formatting.paise("1.01"))
        for(bad in listOf("0","NaN","Infinity","1e8","1.111","-4","900000000000")) assertNull(Formatting.paise(bad))
        assertEquals("100.01",Formatting.decimal(10001))
    }
    @Test fun splitsAndInterest() {
        assertEquals(listOf(34L,33L,33L),Formatting.split(100,3))
        assertEquals(6000L,Formatting.interest(100000,"12".toBigDecimal(),6))
    }
    @Test fun monthEnd() {
        val jan=Calendar.getInstance().apply { set(2024,0,31) }.timeInMillis
        val feb=Formatting.nextMonth(jan,jan)
        assertEquals("29",Formatting.date(feb,"dd"))
        assertEquals("31",Formatting.date(Formatting.nextMonth(feb,jan),"dd"))
    }
    @Test fun parseAndScan() {
        val gave=SmartEntry.parse("Gave Rahul ₹500 yesterday for dinner")!!
        assertEquals(50000L,gave.amount)
        assertEquals("Rahul",gave.name)
        assertEquals("dinner",gave.note)
        val got=SmartEntry.parse("Received 200 from Asha")!!
        assertEquals("Asha",got.name)
        assertEquals(TransactionType.RECEIVED,got.type)
        assertNull(SmartEntry.parse("pay later"))
        assertEquals(120025L,SmartEntry.receiptAmount("Subtotal 1000\nTotal ₹1,200.25"))
    }
}
