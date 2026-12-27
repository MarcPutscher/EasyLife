package com.example.easylife

import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class Step12ReleaseReadinessUnitTest {

    @Test
    fun legacyCompatibilityConstants_remainIntactForRelease() {
        assertEquals("Blanceprofile", BalanceProfilePreferences.KEY_BALANCE_PROFILE)
        assertEquals(621_355_968_000_000_000L, DateTimeUtils.TICKS_AT_EPOCH)
        assertEquals(10_000L, DateTimeUtils.TICKS_PER_MILLISECOND)
        assertTrue(DatabaseBackupHelper.buildBackupFileName(Date()).startsWith("EasyLife-Backup-"))
        assertTrue(DatabaseBackupHelper.buildBackupFileName(Date()).endsWith(".db"))
    }
}
