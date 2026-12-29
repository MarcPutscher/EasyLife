package com.example.easylife.data.dao

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.easylife.data.entity.*
import com.example.easylife.data.util.BackupPreviewInfo
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

@Database(
    entities = [
        TransaktionEntity::class,
        AuftragEntity::class,
        ZweckEntity::class,
        CategoryEntity::class,
        ToDoItemEntity::class,
        BudgetEntity::class,
        OvertimeItemEntity::class,
        NotificationEntity::class,
        HelperBalanceprofileEntity::class,
        SuggestionEntity::class,
        StylingprofileEntity::class,
        AppPreferencesEntity::class,
        ReceiptItemRuleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class EasyLifeDatabase : RoomDatabase() {

    abstract fun transaktionDao(): TransaktionDao
    abstract fun zweckDao(): ZweckDao
    abstract fun categoryDao(): CategoryDao
    abstract fun helperBalanceDao(): HelperBalanceDao
    abstract fun auftragDao(): AuftragDao
    abstract fun suggestionDao(): SuggestionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun notificationDao(): NotificationDao
    abstract fun stylingprofileDao(): StylingprofileDao
    abstract fun receiptItemRuleDao(): ReceiptItemRuleDao

    companion object {
        const val DATABASE_NAME = "EasyLife.db"

        /**
         * Verlustfreie Migration von Datenbank-Version 1 auf Version 2:
         * Legt die neue Tabelle `receipt_item_rules` für lernbare Artikel-Zweck-Zuordnungen an.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `receipt_item_rules` (
                        `keyword` TEXT NOT NULL,
                        `zweckName` TEXT NOT NULL,
                        PRIMARY KEY(`keyword`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: EasyLifeDatabase? = null

        private val _databaseVersion = MutableStateFlow(0)
        val databaseVersion: StateFlow<Int> = _databaseVersion.asStateFlow()

        fun getDatabase(context: Context): EasyLifeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val dbFile = context.getDatabasePath(DATABASE_NAME)
                    if (dbFile.exists() && dbFile.length() == 0L) {
                        dbFile.delete()
                    }

                    val instance = Room.databaseBuilder(
                        context.applicationContext,
                        EasyLifeDatabase::class.java,
                        DATABASE_NAME
                    )
                        .createFromAsset("database/EasyLife-Backup-26.12.2026.db")
                        .addMigrations(MIGRATION_1_2)
                        .build()
                    INSTANCE = instance
                    instance
                }
            }
        }

        fun closeInstance() {
            synchronized(this) {
                INSTANCE?.let {
                    if (it.isOpen) {
                        it.close()
                    }
                }
                INSTANCE = null
            }
        }

        /**
         * Führt einen SQLite WAL-Checkpoint (TRUNCATE) aus, sodass alle ausstehenden
         * Änderungen aus EasyLife.db-wal vollständig in EasyLife.db geschrieben sind.
         */
        fun checkpointWal(context: Context): Boolean {
            return synchronized(this) {
                try {
                    val db = getDatabase(context)
                    db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                        cursor.moveToFirst()
                    }
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    false
                }
            }
        }

        /**
         * Exportiert die konsistente SQLite-Datenbank (inkl. vorherigem WAL-Checkpoint)
         * in eine über SAF (CreateDocument) gewählte Ziel-URI.
         */
        fun exportDatabaseToUri(context: Context, uri: Uri): Boolean {
            return synchronized(this) {
                try {
                    checkpointWal(context)
                    val dbFile = context.getDatabasePath(DATABASE_NAME)
                    if (!dbFile.exists() || !DatabaseBackupHelper.isValidSqliteFile(dbFile)) {
                        return@synchronized false
                    }
                    val outputStream = context.contentResolver.openOutputStream(uri) ?: return@synchronized false
                    outputStream.use { out ->
                        FileInputStream(dbFile).use { input ->
                            input.copyTo(out)
                        }
                        out.flush()
                    }
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    false
                }
            }
        }

        /**
         * Importiert eine externe SQLite-Datei über SAF (OpenDocument):
         * 1. Kopiert zunächst in eine temporäre Datei und validiert den SQLite-Header.
         * 2. Schließt Room sauber und entfernt veraltete -wal/-shm/-journal Dateien.
         * 3. Überschreibt EasyLife.db sicher mit der validierten Backup-Datei.
         */
        fun importDatabaseFromUri(context: Context, uri: Uri): Boolean {
            return synchronized(this) {
                val tempFile = File(context.cacheDir, "easylife_import_tmp.db")
                try {
                    val inputStream = context.contentResolver.openInputStream(uri) ?: return@synchronized false
                    inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }

                    if (!DatabaseBackupHelper.isValidSqliteFile(tempFile)) {
                        tempFile.delete()
                        return@synchronized false
                    }

                    closeInstance()

                    val dbFile = context.getDatabasePath(DATABASE_NAME)
                    dbFile.parentFile?.mkdirs()

                    // Alte DB & WAL/SHM/Journal-Dateien sauber entfernen, damit ein frischer File-Inode entsteht
                    dbFile.delete()
                    File("${dbFile.absolutePath}-wal").delete()
                    File("${dbFile.absolutePath}-shm").delete()
                    File("${dbFile.absolutePath}-journal").delete()

                    FileInputStream(tempFile).use { input ->
                        FileOutputStream(dbFile, false).use { output ->
                            input.copyTo(output)
                            output.flush()
                            output.fd.sync()
                        }
                    }

                    tempFile.delete()
                    // Neue Datenbank-Instanz direkt öffnen und alle beobachtenden ViewModels benachrichtigen
                    getDatabase(context).openHelper.writableDatabase
                    _databaseVersion.value = _databaseVersion.value + 1
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    tempFile.delete()
                    false
                }
            }
        }

        /**
         * 1:1 Port von BackupService.Show_Content_of_Backup:
         * Inspiziert eine externe SQLite-Backup-Datei (über SAF-URI) komplett schreibgeschützt,
         * ohne die laufende EasyLife.db anzutasten.
         */
        fun inspectExternalBackup(
            context: Context,
            uri: Uri,
            displayName: String? = null
        ): BackupPreviewInfo? {
            val tempFile = File(context.cacheDir, "easylife_preview_tmp.db")
            return try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return null
                inputStream.use { input ->
                    FileOutputStream(tempFile, false).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
                if (!DatabaseBackupHelper.isValidSqliteFile(tempFile)) {
                    return null
                }

                val sizeKb = tempFile.length() / 1024L
                val fileName = displayName?.takeIf { it.isNotBlank() }
                    ?: uri.lastPathSegment?.substringAfterLast('/') ?: "EasyLife-Backup.db"

                var activeTx = 0
                var trashedTx = 0
                var saldoKontoBar = 0.0
                var saldoBriefumschlag = 0.0
                var activeZwecke = 0
                var deletedZwecke = 0
                var balanceProfiles = 0
                var budgets = 0
                var stylingProfiles = 0
                var oldestText = "-"
                var newestText = "-"

                val sqlite = SQLiteDatabase.openDatabase(
                    tempFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                )
                try {
                    fun queryInt(sql: String): Int {
                        return runCatching {
                            sqlite.rawQuery(sql, null).use { c ->
                                if (c.moveToFirst()) c.getInt(0) else 0
                            }
                        }.getOrDefault(0)
                    }

                    fun queryDouble(sql: String): Double {
                        return runCatching {
                            sqlite.rawQuery(sql, null).use { c ->
                                if (c.moveToFirst() && !c.isNull(0)) c.getDouble(0) else 0.0
                            }
                        }.getOrDefault(0.0)
                    }

                    activeTx = queryInt(
                        "SELECT COUNT(*) FROM Transaktion WHERE Content_Visibility IS NULL OR Content_Visibility != 0"
                    )
                    trashedTx = queryInt(
                        "SELECT COUNT(*) FROM Transaktion WHERE Content_Visibility = 0"
                    )
                    saldoKontoBar = queryDouble(
                        "SELECT SUM(CAST(REPLACE(Betrag, ',', '.') AS REAL)) FROM Transaktion " +
                            "WHERE (Content_Visibility IS NULL OR Content_Visibility != 0) " +
                            "AND (Saldo_Visibility IS NULL OR Saldo_Visibility != 0)"
                    )
                    saldoBriefumschlag = queryDouble(
                        "SELECT SUM(CAST(REPLACE(Betrag, ',', '.') AS REAL)) FROM Transaktion " +
                            "WHERE (Content_Visibility IS NULL OR Content_Visibility != 0) " +
                            "AND Saldo_Visibility = 0"
                    )

                    runCatching {
                        sqlite.rawQuery(
                            "SELECT Datum, Datumanzeige FROM Transaktion " +
                                "WHERE Content_Visibility IS NULL OR Content_Visibility != 0 " +
                                "ORDER BY Datum ASC LIMIT 1",
                            null
                        ).use { c ->
                            if (c.moveToFirst()) {
                                val ticks = if (!c.isNull(0)) c.getLong(0) else null
                                val display = if (!c.isNull(1)) c.getString(1) else null
                                oldestText = display?.takeIf { it.isNotBlank() }
                                    ?: DateTimeUtils.ticksToFormattedString(ticks)
                            }
                        }
                    }

                    runCatching {
                        sqlite.rawQuery(
                            "SELECT Datum, Datumanzeige FROM Transaktion " +
                                "WHERE Content_Visibility IS NULL OR Content_Visibility != 0 " +
                                "ORDER BY Datum DESC LIMIT 1",
                            null
                        ).use { c ->
                            if (c.moveToFirst()) {
                                val ticks = if (!c.isNull(0)) c.getLong(0) else null
                                val display = if (!c.isNull(1)) c.getString(1) else null
                                newestText = display?.takeIf { it.isNotBlank() }
                                    ?: DateTimeUtils.ticksToFormattedString(ticks)
                            }
                        }
                    }

                    activeZwecke = queryInt(
                        "SELECT COUNT(*) FROM Zweck WHERE Reason_Visibility IS NULL OR Reason_Visibility != 0"
                    )
                    deletedZwecke = queryInt(
                        "SELECT COUNT(*) FROM Zweck WHERE Reason_Visibility = 0"
                    )
                    balanceProfiles = queryInt("SELECT COUNT(*) FROM HelperBalanceprofile")
                    budgets = queryInt("SELECT COUNT(*) FROM Budget")
                    stylingProfiles = queryInt("SELECT COUNT(*) FROM Stylingprofile")
                } finally {
                    sqlite.close()
                }

                BackupPreviewInfo(
                    fileName = fileName,
                    fileSizeKb = sizeKb,
                    activeTransactions = activeTx,
                    trashedTransactions = trashedTx,
                    saldoKontoBar = saldoKontoBar,
                    saldoBriefumschlag = saldoBriefumschlag,
                    activeZwecke = activeZwecke,
                    deletedZwecke = deletedZwecke,
                    balanceProfileCount = balanceProfiles,
                    budgetCount = budgets,
                    stylingProfileCount = stylingProfiles,
                    oldestDateText = oldestText,
                    newestDateText = newestText
                )
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                tempFile.delete()
            }
        }

        /**
         * Erstellt eine WAL-konsistente Kopie von EasyLife.db im Cache-Verzeichnis `backups/`
         * zum sicheren Teilen über Android FileProvider (ACTION_SEND).
         */
        fun createShareableBackupFile(context: Context): File? {
            return synchronized(this) {
                try {
                    checkpointWal(context)
                    val dbFile = context.getDatabasePath(DATABASE_NAME)
                    if (!dbFile.exists() || !DatabaseBackupHelper.isValidSqliteFile(dbFile)) {
                        return@synchronized null
                    }
                    val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
                    backupDir.listFiles()?.forEach { it.delete() }
                    val targetFile = File(backupDir, DatabaseBackupHelper.buildBackupFileName())
                    FileInputStream(dbFile).use { input ->
                        FileOutputStream(targetFile, false).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    if (DatabaseBackupHelper.isValidSqliteFile(targetFile)) targetFile else null
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        }
    }
}
