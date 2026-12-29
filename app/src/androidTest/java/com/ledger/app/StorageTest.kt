package com.ledger.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ledger.app.data.*
import com.ledger.app.util.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class StorageTest {
    private val context=ApplicationProvider.getApplicationContext<Context>()

    @Test fun legacyToEncryptedReopen() {
        val name="upgrade-test-"+System.nanoTime()
        try {
            context.openOrCreateDatabase("$name.db",0,null).use {
                it.execSQL("CREATE TABLE people(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,name TEXT NOT NULL,createdAt INTEGER NOT NULL)")
                it.execSQL("CREATE TABLE transactions(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,personId INTEGER NOT NULL,type TEXT NOT NULL,amount REAL NOT NULL,date INTEGER NOT NULL,note TEXT NOT NULL,createdAt INTEGER NOT NULL,FOREIGN KEY(personId) REFERENCES people(id) ON DELETE CASCADE)")
                it.execSQL("INSERT INTO people VALUES(7,'Sample',1)")
                it.execSQL("INSERT INTO transactions VALUES(8,7,'GAVE',1000.25,1,'test',2)")
                it.version=1
            }
            repeat(2) {
                val db=LedgerDatabase.open(context,name)
                try {
                    runBlocking {
                        assertEquals(100025L,db.personDao().totals().single().balance)
                        assertEquals("test",db.transactionDao().getById(8)?.note)
                    }
                } finally { db.close() }
            }
            assertFalse(context.getDatabasePath("$name.db").exists())
            val header=context.getDatabasePath("$name.vault").inputStream().use {
                val bytes=ByteArray(16); it.read(bytes); String(bytes)
            }
            assertFalse(header.startsWith("SQLite format"))
        } finally {
            listOf(".db",".vault",".vault.stage").forEach { context.deleteDatabase(name+it) }
            File(context.noBackupFilesDir,"$name.key").delete()
        }
    }

    @Test fun receiptRecognition() = runBlocking {
        val image = Bitmap.createBitmap(1000,380,Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=62f; color=Color.BLACK }
        canvas.drawText("Coffee   120.00",40f,90f,paint)
        canvas.drawText("Cake      45.50",40f,175f,paint)
        canvas.drawText("TOTAL   165.50",40f,295f,paint)
        val data = ByteArrayOutputStream()
        image.compress(Bitmap.CompressFormat.JPEG,95,data)
        assertEquals(16550L,SmartEntry.scan(data.toByteArray()))
    }

    @Test fun dataAndReports() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,LedgerDatabase::class.java).build()
        val repo=LedgerRepository(db)
        try {
            val a=repo.addPerson("A")
            val b=repo.addPerson("B")
            repo.split(listOf(a,b),100,"shared","Bank")
            assertEquals(66L,repo.people.totals().sumOf { it.balance })
            val now=System.currentTimeMillis()
            val t=Transaction(personId=a,type=TransactionType.RECEIVED,amount=33,date=now,nextRepeat=now)
            val id=repo.save(t,byteArrayOf(1,2,3))
            assertEquals(0L,repo.observePerson(a).first()!!.balance)
            repeat(2) { repo.repeatDue(now) }
            assertEquals(4,repo.txns.entries().size)
            val bytes=BackupUtil.snapshot(db)
            val password="sample-password".toCharArray()
            val file=BackupUtil.export(bytes,password)
            val restored=BackupUtil.decrypt(file,password)
            file[file.lastIndex]=(file.last().toInt() xor 0x40).toByte()
            assertTrue(runCatching { BackupUtil.decrypt(file,password) }.isFailure)
            assertTrue(runCatching { BackupUtil.restore(db,bytes.copyOf(bytes.size-1)) }.isFailure)
            assertArrayEquals(bytes,BackupUtil.snapshot(db))
            repo.deletePerson(repo.getPerson(a)!!)
            assertEquals(1,repo.people.trash().first().size)
            repo.people.purge(a)
            assertNull(repo.txns.receipt(id))
            BackupUtil.restore(db,restored)
            assertArrayEquals(bytes,BackupUtil.snapshot(db))
            assertEquals(3,repo.txns.receipt(id)!!.jpeg.size)
            for(format in listOf("PDF","XLSX")) {
                val intent=ExportUtil.export(context,repo.txns.entries(),format,"Sample")
                @Suppress("DEPRECATION")
                val uri=intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    if(format=="PDF") {
                        val signature=ByteArray(4); input.read(signature)
                        assertEquals("%PDF",String(signature))
                    } else {
                        ZipInputStream(input).use { zip ->
                            val files=generateSequence { zip.nextEntry }.map { it.name }.toList()
                            assertTrue("xl/worksheets/sheet1.xml" in files)
                        }
                    }
                }
            }
        } finally { db.close() }
    }
}
