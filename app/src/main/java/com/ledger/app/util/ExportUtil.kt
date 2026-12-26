package com.ledger.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ledger.app.data.Person
import com.ledger.app.data.Transaction
import com.ledger.app.data.TransactionType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportUtil {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    /**
     * Writes all transactions to a CSV file in app-external storage and
     * returns a share Intent (via FileProvider) so the user can save it
     * to Drive, email it, etc. This IS the backup/export feature —
     * there's no cloud account, so this file is the only copy.
     */
    fun exportCsv(context: Context, rows: List<Pair<Person, Transaction>>): Intent {
        val dir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val file = File(dir, "ledger_export_${System.currentTimeMillis()}.csv")

        file.bufferedWriter().use { writer ->
            writer.appendLine("Person,Type,Amount,Date,Note")
            rows.forEach { (person, t) ->
                val type = if (t.type == TransactionType.GAVE) "I Gave" else "I Received"
                val date = dateFormat.format(Date(t.date))
                val note = t.note.replace("\"", "'").replace(",", ";")
                writer.appendLine("\"${person.name}\",$type,${t.amount},$date,\"$note\"")
            }
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
