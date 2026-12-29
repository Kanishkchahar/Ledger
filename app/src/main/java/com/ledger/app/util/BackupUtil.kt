package com.ledger.app.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.room.withTransaction
import com.ledger.app.data.*
import java.io.*
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.*
import javax.crypto.spec.*

object BackupUtil {
    const val LIMIT = 48 * 1024 * 1024
    private val random = SecureRandom()
    private const val CIPHER = "AES/GCM/NoPadding"
    private const val MAGIC = 0x4c475232

    @Synchronized private fun deviceKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "ledger-vault-v2"
        return (store.getKey(alias,null) as? SecretKey) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }
    private fun seal(bytes: ByteArray, key: SecretKey): ByteArray = Cipher.getInstance(CIPHER).run {
        init(Cipher.ENCRYPT_MODE, key)
        iv + doFinal(bytes)
    }
    private fun open(bytes: ByteArray, key: SecretKey): ByteArray = Cipher.getInstance(CIPHER).run {
        init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128,bytes,0,12))
        doFinal(bytes,12,bytes.size-12)
    }
    private fun atomic(file: File, bytes: ByteArray) {
        val target = AtomicFile(file)
        val stream = target.startWrite()
        try { stream.write(bytes); target.finishWrite(stream) }
        catch (e: Exception) { target.failWrite(stream); throw e }
    }
    fun databaseKey(context: Context, prefix: String): ByteArray {
        val file = File(context.noBackupFilesDir, "$prefix.key")
        if (!file.exists()) {
            check(!context.getDatabasePath("$prefix.vault").exists())
            atomic(file, seal(ByteArray(32).also(random::nextBytes), deviceKey()))
        }
        return open(AtomicFile(file).readFully(), deviceKey())
    }

    private fun portableKey(password: CharArray, salt: ByteArray, sha256: Boolean): SecretKey {
        val spec = PBEKeySpec(password,salt,if(sha256) 600000 else 1300000,256)
        val algorithm = if(sha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        return try { SecretKeySpec(SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded,"AES") }
        finally { spec.clearPassword() }
    }
    fun export(bytes: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 10)
        val salt = ByteArray(16).also(random::nextBytes)
        val modern = android.os.Build.VERSION.SDK_INT >= 26
        return byteArrayOf(if(modern) 2 else 1) + salt + seal(bytes, portableKey(password,salt,modern))
    }
    fun decrypt(bytes: ByteArray, password: CharArray): ByteArray {
        require(bytes.size in 45..LIMIT+45 && bytes[0].toInt() in 1..2)
        return open(bytes.copyOfRange(17,bytes.size),portableKey(password,bytes.copyOfRange(1,17),bytes[0].toInt()==2))
    }
    fun local(context: Context) = File(context.noBackupFilesDir, "daily.ledger")
    fun saveLocal(context: Context, bytes: ByteArray) = atomic(local(context), seal(bytes,deviceKey()))
    fun readLocal(context: Context) = open(AtomicFile(local(context)).readFully(),deviceKey())

    private fun DataOutputStream.text(value: String) {
        val bytes = value.toByteArray()
        writeInt(bytes.size)
        write(bytes)
    }
    private fun DataInputStream.blob(): ByteArray {
        val length = readInt()
        require(length in 0..available())
        return ByteArray(length).also { readFully(it) }
    }
    private fun DataInputStream.text() = String(blob(), Charsets.UTF_8)
    private fun DataInputStream.count() = readInt().also { require(it in 0..minOf(1000000,available())) }

    suspend fun snapshot(db: LedgerDatabase): ByteArray = db.withTransaction {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            out.writeInt(MAGIC)
            val people = db.personDao().all()
            out.writeInt(people.size)
            for (p in people) with(out) {
                writeLong(p.id); text(p.name); writeLong(p.createdAt); writeInt(p.color)
                writeBoolean(p.deleted); writeLong(p.due ?: Long.MIN_VALUE)
            }
            val txns = db.transactionDao().all()
            out.writeInt(txns.size)
            for (t in txns) with(out) {
                writeLong(t.id); writeLong(t.personId); text(t.type.name); writeLong(t.amount)
                writeLong(t.date); text(t.note); writeLong(t.createdAt); text(t.account); text(t.category)
                writeLong(t.nextRepeat ?: Long.MIN_VALUE); writeBoolean(t.deleted)
                val photo = db.transactionDao().receipt(t.id)?.jpeg
                writeInt(photo?.size ?: 0)
                if (photo != null) write(photo)
                require(size() <= LIMIT)
            }
        }
        require(buffer.size() <= LIMIT)
        buffer.toByteArray()
    }
    suspend fun restore(db: LedgerDatabase, bytes: ByteArray) = db.withTransaction {
        require(bytes.size <= LIMIT)
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            with(input) {
                require(readInt() == MAGIC)
                db.personDao().clear()
                repeat(count()) {
                    val p = Person(readLong(),text(),readLong(),readInt(),readBoolean(), readLong().takeUnless { it==Long.MIN_VALUE })
                    require(p.id > 0 && p.name.isNotBlank() && p.color in 0..5)
                    db.personDao().insert(p)
                }
                repeat(count()) {
                    val t = Transaction(readLong(),readLong(),TransactionType.valueOf(text()),readLong(),readLong(),
                        text(),readLong(),text(),text(),readLong().takeUnless { it==Long.MIN_VALUE },readBoolean())
                    require(t.id > 0 && t.amount in 1..Formatting.MAX && t.account.isNotBlank())
                    db.transactionDao().insert(t)
                    val photo = blob()
                    require(photo.size <= 1024*1024)
                    if (photo.isNotEmpty()) db.transactionDao().attach(Receipt(t.id, photo))
                }
                require(available()==0)
            }
        }
    }
}
