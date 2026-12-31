package com.example.easylife

import com.example.easylife.data.util.AppLockTimeout
import com.example.easylife.data.util.PrivacyConfig
import com.example.easylife.data.util.PrivacySettingsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacySettingsUnitTest {

    @Test
    fun configSerialization_timeoutLogic_andAmountMasking_workCorrectly() {
        val cfg = PrivacyConfig(
            appLockEnabled = true,
            lockTimeout = AppLockTimeout.FIVE_MINUTES,
            discreteModeEnabled = true,
            secureScreenEnabled = true,
            strictFlagSecure = true
        )
        val restored = PrivacySettingsState.deserializeConfig(
            PrivacySettingsState.serializeConfig(cfg)
        )
        assertEquals(cfg, restored)

        // Abwärtskompatibilität für ältere 4-Felder-Strings (strictFlagSecure standardmäßig false)
        val legacyRestored = PrivacySettingsState.deserializeConfig("1|60|0|1")
        assertTrue(legacyRestored.secureScreenEnabled)
        assertFalse(legacyRestored.strictFlagSecure)

        // Lock timeout rules
        val base = 1_000_000L
        assertFalse(
            PrivacySettingsState.shouldLockAfterBackground(
                cfg.copy(appLockEnabled = false),
                base,
                base + 600_000L
            )
        )
        assertTrue(
            PrivacySettingsState.shouldLockAfterBackground(
                cfg.copy(lockTimeout = AppLockTimeout.IMMEDIATE),
                base,
                base
            )
        )
        assertFalse(
            PrivacySettingsState.shouldLockAfterBackground(
                cfg.copy(lockTimeout = AppLockTimeout.ONE_MINUTE),
                base,
                base + 59_000L
            )
        )
        assertTrue(
            PrivacySettingsState.shouldLockAfterBackground(
                cfg.copy(lockTimeout = AppLockTimeout.ONE_MINUTE),
                base,
                base + 60_000L
            )
        )
        assertFalse(
            PrivacySettingsState.shouldLockAfterBackground(
                cfg.copy(lockTimeout = AppLockTimeout.FIVE_MINUTES),
                base,
                base + 299_000L
            )
        )
        assertTrue(
            PrivacySettingsState.shouldLockAfterBackground(
                cfg.copy(lockTimeout = AppLockTimeout.FIVE_MINUTES),
                base,
                base + 300_000L
            )
        )

        // Amount masking
        assertEquals("•••,•• €", PrivacySettingsState.maskEuroText("142,50 €", true))
        assertEquals("142,50 €", PrivacySettingsState.maskEuroText("142,50 €", false))
        assertEquals("•••,•• €", PrivacySettingsState.formatEuro(987.65, true))
        assertTrue(PrivacySettingsState.formatEuro(987.65, false).contains("987,65"))
    }
}
