package com.ledger.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Full backup/restore = copying the raw Room/SQLite database file.
 * Simplest possible approach for a no-account, no-cloud app: the
 * exported file IS the entire app's data, byte for byte.
 */
object BackupUtil {

    private const val DB_NAME = "ledger.db"

    fun exportBackup(context: Context): Intent {
        val dbFile = context.getDatabasePath(DB_NAME)
        val dir = File(context.getExternalFilesDir(null), "backups").apply { mkdirs() }
        val backupFile = File(dir, "ledger_backup_${System.currentTimeMillis()}.db")
        dbFile.copyTo(backupFile, overwrite = true)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", backupFile)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Restores from a backup .db file the user picked. Caller MUST close
     * the existing Room database instance and restart the app/process
     * after this, since SQLite connections can't be swapped live.
     */
    fun restoreBackup(context: Context, sourceUri: Uri): Boolean {
        return try {
            val dbFile = context.getDatabasePath(DB_NAME)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dbFile.outputStream().use { output -> input.copyTo(output) }
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
