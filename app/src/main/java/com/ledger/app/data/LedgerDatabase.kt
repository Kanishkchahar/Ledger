package com.ledger.app.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ledger.app.util.BackupUtil
import com.ledger.app.util.Formatting
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(entities=[Person::class, Transaction::class, Receipt::class], version=2, exportSchema=true)
@TypeConverters(Converters::class)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        val MIGRATION = object : Migration(1,2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.query("SELECT 1 FROM transactions WHERE amount<=0 OR round(amount*100) NOT BETWEEN 1 AND ${Formatting.MAX} LIMIT 1").use {
                    check(!it.moveToFirst()) { "Unsupported legacy amount" }
                }
                db.execSQL("ALTER TABLE people ADD COLUMN color INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE people ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE people ADD COLUMN due INTEGER")
                db.execSQL("""CREATE TABLE new_transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    personId INTEGER NOT NULL, type TEXT NOT NULL, amount INTEGER NOT NULL, date INTEGER NOT NULL,
                    note TEXT NOT NULL, createdAt INTEGER NOT NULL, account TEXT NOT NULL, category TEXT NOT NULL,
                    nextRepeat INTEGER, deleted INTEGER NOT NULL,
                    FOREIGN KEY(personId) REFERENCES people(id) ON DELETE CASCADE)""")
                db.execSQL("""INSERT INTO new_transactions SELECT id,personId,type,CAST(round(amount*100) AS INTEGER),
                    date,note,createdAt,'Cash','Other',NULL,0 FROM transactions""")
                db.execSQL("DROP TABLE transactions")
                db.execSQL("ALTER TABLE new_transactions RENAME TO transactions")
                db.execSQL("CREATE INDEX index_transactions_personId_deleted_date ON transactions(personId,deleted,date)")
                db.execSQL("""CREATE TABLE receipts (transactionId INTEGER PRIMARY KEY NOT NULL, jpeg BLOB NOT NULL,
                    FOREIGN KEY(transactionId) REFERENCES transactions(id) ON DELETE CASCADE)""")
            }
        }

        // Called on an IO thread, once per process. Staging uses a single file for atomic rename.
        fun open(context: Context, prefix: String = "ledger"): LedgerDatabase {
            System.loadLibrary("sqlcipher")
            val source = "$prefix.db"
            val dest = "$prefix.vault"
            val stage = "$dest.stage"
            val key = BackupUtil.databaseKey(context, prefix)
            fun encrypted(file: String) = Room.databaseBuilder(context, LedgerDatabase::class.java, file)
                .openHelperFactory(SupportOpenHelperFactory(key.copyOf()))
                .setJournalMode(JournalMode.TRUNCATE).build()
            if (!context.getDatabasePath(dest).exists() && context.getDatabasePath(source).exists()) {
                val legacy = Room.databaseBuilder(context, LedgerDatabase::class.java, source)
                    .addMigrations(MIGRATION).build()
                val snapshot = try { runBlocking { BackupUtil.snapshot(legacy) } } finally { legacy.close() }
                context.deleteDatabase(stage)
                val copy = encrypted(stage)
                try {
                    runBlocking {
                        BackupUtil.restore(copy, snapshot)
                        check(BackupUtil.snapshot(copy).contentEquals(snapshot))
                    }
                } finally { copy.close() }
                check(context.getDatabasePath(stage).renameTo(context.getDatabasePath(dest)))
            }
            val db = encrypted(dest)
            db.openHelper.writableDatabase.query("PRAGMA quick_check").use {
                check(it.moveToFirst() && it.getString(0) == "ok")
            }
            if (context.getDatabasePath(source).exists()) check(context.deleteDatabase(source))
            return db
        }
    }
}
