package com.example.easylife.data.dao

import android.content.Context
import android.net.Uri
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.easylife.data.entity.*
import com.example.easylife.data.util.DatabaseBackupHelper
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
        AppPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EasyLifeDatabase : RoomDatabase() {

    abstract fun transaktionDao(): TransaktionDao
    abstract fun zweckDao(): ZweckDao
    abstract fun categoryDao(): CategoryDao
    abstract fun helperBalanceDao(): HelperBalanceDao
    abstract fun auftragDao(): AuftragDao
    abstract fun toDoDao(): ToDoDao

    companion object {
        const val DATABASE_NAME = "EasyLife.db"

        @Volatile
        private var INSTANCE: EasyLifeDatabase? = null

        fun getDatabase(context: Context): EasyLifeDatabase {
            return INSTANCE ?: synchronized(this) {
                val dbFile = context.getDatabasePath(DATABASE_NAME)
                // Falls die DB auf dem Gerät bereits existiert, aber durch eine alte destruktive Migration geleert wurde (<100KB), löschen wir sie, damit createFromAsset neu kopiert.
                if (dbFile.exists() && dbFile.length() < 100000L) {
                    dbFile.delete()
                }

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EasyLifeDatabase::class.java,
                    DATABASE_NAME
                )
                    .createFromAsset("database/EasyLife-Backup-26.12.2026.db")
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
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

                    // Alte WAL/SHM/Journal-Dateien zwingend entfernen, damit SQLite kein altes WAL über das neue Backup abspielt
                    File("${dbFile.absolutePath}-wal").delete()
                    File("${dbFile.absolutePath}-shm").delete()
                    File("${dbFile.absolutePath}-journal").delete()

                    FileInputStream(tempFile).use { input ->
                        FileOutputStream(dbFile, false).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }

                    tempFile.delete()
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    tempFile.delete()
                    false
                }
            }
        }
    }
}
