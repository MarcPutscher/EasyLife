package com.example.easylife.data.util

import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DatabaseBackupHelper {

    private val SQLITE_MAGIC_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val backupDateFormatter = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)

    const val KEY_LAST_BACKUP_DATE = "Last_Backup_Date"
    const val KEY_NEXT_BACKUP_DATE = "Next_Backup_Date"
    const val KEY_RESTORED_BACKUP_DATE = "Restored_Backup_Date"
    const val KEY_MORE_DETAIL_TRANSAKTION = "More_Detail_Transaktion"
    const val KEY_MORE_DETAIL_CHART = "More_Detail_Chart"

    fun buildBackupFileName(date: Date = Date()): String {
        return "EasyLife-Backup-${formatBackupDate(date)}.db"
    }

    fun formatBackupDate(date: Date = Date()): String {
        return backupDateFormatter.format(date)
    }

    fun formatNextBackupDate(fromDate: Date = Date()): String {
        val cal = Calendar.getInstance().apply {
            time = fromDate
            add(Calendar.MONTH, 1)
        }
        return backupDateFormatter.format(cal.time)
    }

    fun isValidSqliteHeader(bytes: ByteArray): Boolean {
        if (bytes.size < SQLITE_MAGIC_HEADER.size) return false
        for (i in SQLITE_MAGIC_HEADER.indices) {
            if (bytes[i] != SQLITE_MAGIC_HEADER[i]) return false
        }
        return true
    }

    fun isValidSqliteFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < SQLITE_MAGIC_HEADER.size) {
            return false
        }
        val header = ByteArray(SQLITE_MAGIC_HEADER.size)
        return try {
            FileInputStream(file).use { input ->
                val read = input.read(header)
                read == SQLITE_MAGIC_HEADER.size && isValidSqliteHeader(header)
            }
        } catch (_: Exception) {
            false
        }
    }
}
