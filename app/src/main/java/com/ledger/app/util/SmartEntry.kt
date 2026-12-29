package com.ledger.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.ledger.app.data.TransactionType
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.Calendar

data class Draft(val name:String,val type:TransactionType,val amount:Long,val date:Long,val note:String)

object SmartEntry {
    private val money = Regex("""(?:₹|rs\.?|inr)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)(?![\d.])""",RegexOption.IGNORE_CASE)
    fun parse(input:String,now:Long=System.currentTimeMillis()):Draft? {
        val match=Regex("""^(?:i\s+)?(gave|paid|lent|received|got|borrowed)\s+(.+)$""",RegexOption.IGNORE_CASE)
            .matchEntire(input.trim()) ?: return null
        val gave=match.groupValues[1].lowercase() in listOf("gave","paid","lent")
        val parts=match.groupValues[2].split(Regex("""\s+for\s+""",RegexOption.IGNORE_CASE),limit=2)
        val text=parts.first()
        val value=money.find(text) ?: return null
        val amount=Formatting.paise(value.groupValues[1].replace(",","")) ?: return null
        val name=text.removeRange(value.range).replace(Regex("""\b(to|from|today|yesterday)\b""",RegexOption.IGNORE_CASE)," ")
            .trim().replace(Regex("""\s+""")," ")
        if(name.isBlank() || name.any { it.isDigit() }) return null
        return Draft(name,if(gave) TransactionType.GAVE else TransactionType.RECEIVED,amount,
            if(text.contains("yesterday",true)) Formatting.shift(now,Calendar.DAY_OF_MONTH,-1) else now,parts.getOrElse(1){""})
    }

    fun receiptAmount(text:String):Long? {
        val lines=text.lines()
        val index=lines.indexOfLast { it.contains(Regex("""\b(total|amount due|amount paid|net payable)\b""",RegexOption.IGNORE_CASE))
            && !it.contains("sub",true) }
        if(index<0) return null
        return lines.drop(index).take(2).firstNotNullOfOrNull { line ->
            money.findAll(line).lastOrNull()?.let { Formatting.paise(it.groupValues[1].replace(",","")) }
        }
    }

    fun compress(context:Context,uri:Uri):ByteArray {
        val options=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it,null,options) }
        require(options.outHeight>0 && options.outWidth>0)
        options.inJustDecodeBounds=false
        while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1)>1800)
            options.inSampleSize=options.inSampleSize.coerceAtLeast(1)*2
        val bitmap=context.contentResolver.openInputStream(uri)!!.use { requireNotNull(BitmapFactory.decodeStream(it,null,options)) }
        return ByteArrayOutputStream().use {
            bitmap.compress(Bitmap.CompressFormat.JPEG,85,it)
            bitmap.recycle()
            require(it.size()<=1024*1024)
            it.toByteArray()
        }
    }
    suspend fun scan(bytes:ByteArray):Long? {
        val bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.size)
        val client=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try { receiptAmount(client.process(InputImage.fromBitmap(bitmap,0)).await().text) }
        finally { client.close() }
    }
}
