package com.example.easylife

import com.example.easylife.data.util.BalanceBucket
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.BalanceprofileConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step7BalanceProfileUnitTest {

    @Test
    fun preferencesKey_matchesLegacyTypoBlanceprofileWithoutA() {
        assertEquals("Blanceprofile", BalanceProfilePreferences.KEY_BALANCE_PROFILE)
    }

    @Test
    fun hashSerializationAndDeserialization_preservesAllSevenBuckets() {
        val original = Balanceprofile(
            id = 7,
            outcomeAccount = listOf("Miete:Ausgaben", "Strom:Ausgaben"),
            incomeAccount = listOf("Gehalt:Einnahmen"),
            outcomeCash = listOf("Bäcker:Ausgaben"),
            incomeCash = listOf("Flohmarkt:Einnahmen"),
            letterOutcome = listOf("Urlaub:Ausgaben"),
            letterIncome = listOf("Sparen:Einnahmen"),
            ignore = listOf("Umbuchung:Ausgaben")
        )

        val entity = BalanceprofileConverter.serialize(original)

        assertEquals(7, entity.id)
        assertEquals("Miete:Ausgaben#Strom:Ausgaben#", entity.outcomeAccount)
        assertEquals("Gehalt:Einnahmen#", entity.incomeAccount)
        assertEquals("Bäcker:Ausgaben#", entity.outcomeCash)
        assertEquals("Flohmarkt:Einnahmen#", entity.incomeCash)
        assertEquals("Urlaub:Ausgaben#", entity.letterOutcome)
        assertEquals("Sparen:Einnahmen#", entity.letterIncome)
        assertEquals("Umbuchung:Ausgaben#", entity.ignore)

        val restored = BalanceprofileConverter.deserialize(entity)
        assertEquals(original, restored)
    }

    @Test
    fun emptyAndNullBuckets_deserializeToEmptyLists() {
        val entity = BalanceprofileConverter.serialize(Balanceprofile(id = 1))
        assertEquals("", entity.outcomeAccount)
        assertEquals("", entity.ignore)

        val restored = BalanceprofileConverter.deserialize(entity.copy(letterIncome = null))
        assertTrue(restored.outcomeAccount.isEmpty())
        assertTrue(restored.letterIncome.isEmpty())
    }

    @Test
    fun checkForChanges_removesDeletedReasonsAndDetectsUnassignedReasonsAcrossAllSevenBuckets() {
        val profile = Balanceprofile(
            id = 3,
            outcomeAccount = listOf("Miete:Ausgaben", "AltAusgabe:Ausgaben"),
            incomeAccount = listOf("Gehalt:Einnahmen"),
            outcomeCash = listOf("BarKaffee:Ausgaben"),
            incomeCash = listOf("BarVerkauf:Einnahmen"),
            letterOutcome = listOf("AltBrief:Ausgaben"),
            letterIncome = listOf("SparBrief:Einnahmen"),
            ignore = listOf("Intern:Ausgaben")
        )

        val activeReasons = listOf(
            "Miete:Ausgaben",
            "Gehalt:Einnahmen",
            "BarKaffee:Ausgaben",
            "BarVerkauf:Einnahmen",
            "SparBrief:Einnahmen",
            "Intern:Ausgaben",
            "NeuKategorie:Ausgaben"
        )

        val eval = BalanceprofileConverter.checkForChanges(profile, activeReasons)

        assertTrue(eval.wasModified)
        assertEquals(setOf("AltAusgabe:Ausgaben", "AltBrief:Ausgaben"), eval.removedStaleReasons.toSet())
        assertEquals(listOf("NeuKategorie:Ausgaben"), eval.unassignedReasons)
        assertNull(eval.cleanedProfile.bucketForReason("AltAusgabe:Ausgaben"))
        assertNull(eval.cleanedProfile.bucketForReason("AltBrief:Ausgaben"))
        assertEquals(BalanceBucket.INCOME_CASH, eval.cleanedProfile.bucketForReason("BarVerkauf:Einnahmen"))
    }

    @Test
    fun withReasonInBucket_movesReasonBetweenBucketsWithoutDuplicates() {
        val initial = Balanceprofile(
            id = 1,
            outcomeAccount = listOf("Supermarkt:Ausgaben")
        )

        val moved = initial.withReasonInBucket("Supermarkt:Ausgaben", BalanceBucket.OUTCOME_CASH)

        assertFalse(moved.outcomeAccount.contains("Supermarkt:Ausgaben"))
        assertEquals(listOf("Supermarkt:Ausgaben"), moved.outcomeCash)
        assertEquals(BalanceBucket.OUTCOME_CASH, moved.bucketForReason("Supermarkt:Ausgaben"))
    }
}
