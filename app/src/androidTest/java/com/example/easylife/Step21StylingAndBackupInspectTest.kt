package com.example.easylife

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.StylingProfileRepository
import com.example.easylife.data.repository.StylingThemeState
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.StylingProfileConverter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Step21StylingAndBackupInspectTest {

    private lateinit var context: Context
    private lateinit var database: EasyLifeDatabase
    private lateinit var stylingRepo: StylingProfileRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = EasyLifeDatabase.getDatabase(context)
        stylingRepo = StylingProfileRepository(context, database)
    }

    @Test
    fun stylingProfileRepository_crudAndPreferences_workEndToEnd() {
        runBlocking {
            val prefs = context.getSharedPreferences(BalanceProfilePreferences.PREFS_NAME, Context.MODE_PRIVATE)
            val previousActiveId = prefs.getInt(StylingProfileConverter.KEY_ACTIVE_STYLING_PROFILE, -1)
            var createdId = -1
            try {
                val testColors = mapOf(
                    StylingProfileConverter.KEY_PRIMARY_ACCENT to "#1565C0",
                    StylingProfileConverter.KEY_SECONDARY_ACCENT to "#00838F"
                )
                createdId = stylingRepo.saveProfile(testColors)
                assertTrue("Erstellte Stylingprofil-ID muss > 0 sein", createdId > 0)
                assertEquals(createdId, prefs.getInt(StylingProfileConverter.KEY_ACTIVE_STYLING_PROFILE, -1))
                assertEquals("#1565C0", StylingThemeState.activeColors.value[StylingProfileConverter.KEY_PRIMARY_ACCENT])

                val loaded = stylingRepo.selectProfile(createdId)
                assertNotNull(loaded)
                assertEquals("#1565C0", loaded!![StylingProfileConverter.KEY_PRIMARY_ACCENT])
                assertEquals("#00838F", loaded[StylingProfileConverter.KEY_SECONDARY_ACCENT])

                // Update bestehendes Profil
                val updatedColors = testColors + (StylingProfileConverter.KEY_PRIMARY_ACCENT to "#2E7D32")
                val updatedId = stylingRepo.saveProfile(updatedColors, updateProfileId = createdId)
                assertEquals(createdId, updatedId)

                val reloaded = stylingRepo.getProfileById(createdId)
                assertNotNull(reloaded)
                val parsed = StylingProfileConverter.deserialize(reloaded!!.colors)
                assertEquals("#2E7D32", parsed[StylingProfileConverter.KEY_PRIMARY_ACCENT])
            } finally {
                if (createdId > 0) {
                    stylingRepo.deleteProfile(createdId)
                }
                if (previousActiveId <= 0) {
                    stylingRepo.resetToMaterialDefault()
                } else {
                    stylingRepo.selectProfile(previousActiveId)
                }
            }
        }
    }

    @Test
    fun createShareableBackupAndInspectReadOnly_returnsAccurateCountsWithoutMutatingDb() {
        runBlocking {
            val shareFile = EasyLifeDatabase.createShareableBackupFile(context)
            assertNotNull("Share-Backup-Datei muss erzeugt werden", shareFile)
            try {
                assertTrue("Erzeugte Backup-Datei muss gültige SQLite-Datei sein", DatabaseBackupHelper.isValidSqliteFile(shareFile!!))

                val expectedActiveTx = database.transaktionDao().getActiveCount()
                val expectedBalanceProfiles = database.helperBalanceDao().getCount()
                val expectedActiveZwecke = database.zweckDao().getActiveZwecke().size

                val preview = EasyLifeDatabase.inspectExternalBackup(
                    context = context,
                    uri = Uri.fromFile(shareFile),
                    displayName = shareFile.name
                )
                assertNotNull("Backup-Vorschau darf nicht null sein", preview)
                assertEquals(shareFile.name, preview!!.fileName)
                assertEquals(expectedActiveTx, preview.activeTransactions)
                assertEquals(expectedBalanceProfiles, preview.balanceProfileCount)
                assertEquals(expectedActiveZwecke, preview.activeZwecke)
                assertTrue("Dateigröße muss > 0 KB sein", preview.fileSizeKb > 0L)
            } finally {
                shareFile?.delete()
            }
        }
    }
}
