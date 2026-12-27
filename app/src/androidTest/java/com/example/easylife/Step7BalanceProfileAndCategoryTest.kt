package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.BalanceProfileRepository
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.BalanceBucket
import com.example.easylife.data.util.BalanceProfilePreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Step7BalanceProfileAndCategoryTest {

    private lateinit var context: Context
    private lateinit var database: EasyLifeDatabase
    private lateinit var txRepo: TransaktionRepository
    private lateinit var bpRepo: BalanceProfileRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = EasyLifeDatabase.getDatabase(context)
        txRepo = TransaktionRepository(database)
        bpRepo = BalanceProfileRepository(context, database)
    }

    @Test
    fun createSelectCheckForChangesAndSyncWithZweckLifecycle() {
        runBlocking {
        val previousSelectedId = bpRepo.getSelectedProfileId()
        val testZweckA = "Step7TestKategorieA"
        val testZweckB = "Step7TestKategorieB"
        val renamedZweckA = "Step7TestKategorieA_Umbenannt"

        var createdProfileId = 0
        try {
            assertTrue(txRepo.addZweck(testZweckA, isIncome = false))
            assertTrue(txRepo.addZweck(testZweckB, isIncome = true))

            val activeZwecke = txRepo.getAllZwecke()
            val fullA = "$testZweckA:Ausgaben"
            val fullB = "$testZweckB:Einnahmen"

            val assignments = activeZwecke.mapNotNull { it.benutzerdefinierterZweck }.associateWith { full ->
                when (full) {
                    fullA -> BalanceBucket.OUTCOME_CASH
                    fullB -> BalanceBucket.LETTER_INCOME
                    else -> if (full.endsWith(":Einnahmen")) BalanceBucket.INCOME_ACCOUNT else BalanceBucket.OUTCOME_ACCOUNT
                }
            }

            val created = bpRepo.createProfile(assignments, selectAfterCreate = true)
            createdProfileId = created.id
            assertTrue(createdProfileId > 0)

            // Verify SharedPreferences key "Blanceprofile" (without 'a')
            val rawPrefs = context.getSharedPreferences(BalanceProfilePreferences.PREFS_NAME, Context.MODE_PRIVATE)
            assertEquals(createdProfileId, rawPrefs.getInt("Blanceprofile", 0))

            // Verify DB #-serialization roundtrip
            val loaded = bpRepo.getProfileById(createdProfileId)
            assertNotNull(loaded)
            assertEquals(BalanceBucket.OUTCOME_CASH, loaded!!.bucketForReason(fullA))
            assertEquals(BalanceBucket.LETTER_INCOME, loaded.bucketForReason(fullB))

            // Rename Zweck A -> must propagate into Balanceprofile
            val entityA = database.zweckDao().findZweckByName(testZweckA)
            assertNotNull(entityA)
            txRepo.updateZweckCascading(entityA!!, renamedZweckA, isIncome = false)

            val afterRename = bpRepo.getProfileById(createdProfileId)!!
            assertNull(afterRename.bucketForReason(fullA))
            assertEquals(BalanceBucket.OUTCOME_CASH, afterRename.bucketForReason("$renamedZweckA:Ausgaben"))

            // Soft-delete Zweck B -> must be removed from Balanceprofile
            val entityB = database.zweckDao().findZweckByName(testZweckB)
            assertNotNull(entityB)
            txRepo.softDeleteZweckCascading(entityB!!)

            val afterDelete = bpRepo.getProfileById(createdProfileId)!!
            assertNull(afterDelete.bucketForReason(fullB))

            // Add another Zweck without assigning it -> Check_for_Changes must detect it!
            val unassignedZweck = "Step7UnassignedZweck"
            assertTrue(txRepo.addZweck(unassignedZweck, isIncome = false))
            val changeCheck = bpRepo.checkForChanges(createdProfileId)
            assertTrue(changeCheck.unassignedReasons.contains("$unassignedZweck:Ausgaben"))

            // Cleanup test Zwecke
            database.zweckDao().findZweckByName(renamedZweckA)?.let { txRepo.softDeleteZweckCascading(it) }
            database.zweckDao().findZweckByName(unassignedZweck)?.let { txRepo.softDeleteZweckCascading(it) }
        } finally {
            if (createdProfileId > 0) {
                assertTrue(bpRepo.deleteProfile(createdProfileId))
                assertNull(bpRepo.getProfileById(createdProfileId))
            }
            if (previousSelectedId > 0) {
                bpRepo.setSelectedProfileId(previousSelectedId)
            }
        }
        }
    }
}
