package com.example.easylife

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Date

@RunWith(AndroidJUnit4::class)
class Step11BackupExportImportTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun exportWithWalCheckpointAndImportExternalDatabase_roundtripAndRejectInvalidFile() {
        runBlocking {
            val backupFile = File(context.cacheDir, "step11_test_export.db")
            val corruptFile = File(context.cacheDir, "step11_corrupt.txt")
            var sentinelId = 0

            try {
                // 1. Insert sentinel transaction (lives in WAL before checkpoint)
                val dbBefore = EasyLifeDatabase.getDatabase(context)
                val sentinelNote = "STEP11_WAL_SENTINEL_${System.currentTimeMillis()}"
                sentinelId = dbBefore.transaktionDao().insert(
                    TransaktionEntity(
                        zweck = "Step11BackupTest",
                        betrag = "-12,34",
                        datum = DateTimeUtils.dateToTicks(Date()),
                        datumanzeige = DateTimeUtils.formatDatumanzeige(Date()),
                        notiz = sentinelNote,
                        contentVisibility = true,
                        saldoVisibility = true,
                        balanceVisibility = true
                    )
                ).toInt()
                assertTrue(sentinelId > 0)

                // 2. Export backup (runs PRAGMA wal_checkpoint(TRUNCATE) + copies DB)
                val repoBefore = TransaktionRepository(dbBefore)
                val exported = repoBefore.exportDatabaseBackup(context, Uri.fromFile(backupFile))
                assertTrue(exported)
                assertTrue(DatabaseBackupHelper.isValidSqliteFile(backupFile))
                assertTrue(backupFile.length() > 10000L)

                // 3. Reject invalid/corrupt file during import without destroying live DB
                corruptFile.writeText("NOT_A_VALID_SQLITE_DATABASE")
                val corruptImportResult = repoBefore.importExternalDatabase(context, Uri.fromFile(corruptFile))
                assertFalse(corruptImportResult)
                assertNotNull(EasyLifeDatabase.getDatabase(context).transaktionDao().getById(sentinelId))

                // 4. Delete sentinel from live DB, then restore from exported backup
                EasyLifeDatabase.getDatabase(context).transaktionDao().deleteById(sentinelId)
                assertNull(EasyLifeDatabase.getDatabase(context).transaktionDao().getById(sentinelId))

                val imported = TransaktionRepository(EasyLifeDatabase.getDatabase(context))
                    .importExternalDatabase(context, Uri.fromFile(backupFile))
                assertTrue(imported)

                // 5. Re-open DB and verify sentinel was restored intact from the WAL-checkpointed export!
                val restoredTx = EasyLifeDatabase.getDatabase(context).transaktionDao().getById(sentinelId)
                assertNotNull(restoredTx)
                assertEquals(sentinelNote, restoredTx?.notiz)
                assertEquals("-12,34", restoredTx?.betrag)
            } finally {
                if (sentinelId > 0) {
                    EasyLifeDatabase.getDatabase(context).transaktionDao().deleteById(sentinelId)
                }
                backupFile.delete()
                corruptFile.delete()
            }
        }
    }
}
