package com.example.easylife

import com.example.easylife.data.util.DatabaseBackupHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

class Step11DatabaseBackupUnitTest {

    @Test
    fun backupFileNameAndDates_followLegacyGermanFormat() {
        val cal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 27, 10, 0, 0)
        }
        assertEquals("EasyLife-Backup-27.12.2026.db", DatabaseBackupHelper.buildBackupFileName(cal.time))
        assertEquals("27.12.2026", DatabaseBackupHelper.formatBackupDate(cal.time))
        assertEquals("27.01.2027", DatabaseBackupHelper.formatNextBackupDate(cal.time))
    }

    @Test
    fun sqliteHeaderValidation_acceptsValidHeaderAndRejectsInvalidBytes() {
        val validHeader = "SQLite format 3\u0000extra_payload".toByteArray(Charsets.US_ASCII)
        val invalidHeader = "Not a sqlite file at all".toByteArray(Charsets.US_ASCII)
        val tooShort = "SQLite".toByteArray(Charsets.US_ASCII)

        assertTrue(DatabaseBackupHelper.isValidSqliteHeader(validHeader))
        assertFalse(DatabaseBackupHelper.isValidSqliteHeader(invalidHeader))
        assertFalse(DatabaseBackupHelper.isValidSqliteHeader(tooShort))

        val tempValid = File.createTempFile("sqlite_valid_", ".db")
        val tempInvalid = File.createTempFile("sqlite_invalid_", ".txt")
        try {
            tempValid.writeBytes(validHeader)
            tempInvalid.writeBytes(invalidHeader)

            assertTrue(DatabaseBackupHelper.isValidSqliteFile(tempValid))
            assertFalse(DatabaseBackupHelper.isValidSqliteFile(tempInvalid))
        } finally {
            tempValid.delete()
            tempInvalid.delete()
        }
    }
}
