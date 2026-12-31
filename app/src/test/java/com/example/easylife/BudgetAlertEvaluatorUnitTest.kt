package com.example.easylife

import com.example.easylife.data.entity.BudgetEntity
import com.example.easylife.data.util.AutomationConfig
import com.example.easylife.data.util.BackupReminderInterval
import com.example.easylife.data.util.BudgetAlertEvaluator
import com.example.easylife.data.util.BudgetAlertLevel
import com.example.easylife.data.util.BudgetHealth
import com.example.easylife.data.util.EvaluatedBudget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetAlertEvaluatorUnitTest {

    private fun evalBudget(id: Int, name: String, goal: Double, spent: Double): EvaluatedBudget {
        val ratio = spent / goal
        return EvaluatedBudget(
            entity = BudgetEntity(id = id, name = name, goal = goal, current = spent, nameOfEnabledReasons = null),
            name = name,
            goal = goal,
            spent = spent,
            remaining = goal - spent,
            progressFraction = ratio.toFloat().coerceIn(0f, 1f),
            percentInt = (ratio * 100.0).toInt(),
            excludedReasons = emptyList(),
            health = when {
                spent > goal -> BudgetHealth.EXCEEDED
                ratio >= 0.8 -> BudgetHealth.WARNING
                else -> BudgetHealth.OK
            }
        )
    }

    @Test
    fun budgetAlerts_deduplication_backupIntervals_andRollover_workReliably() {
        val cfg = AutomationConfig(
            backupInterval = BackupReminderInterval.WEEKLY,
            autoBackupFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ABackups",
            autoBackupKeepCount = 5,
            budgetAlertsEnabled = true,
            warnAt80Percent = true,
            warnAt100Percent = true,
            budgetRolloverEnabled = true,
            lastAutoBackupMillis = 1_000_000L,
            lastBackupReminderMillis = 2_000_000L
        )
        val restored = BudgetAlertEvaluator.deserializeConfig(
            BudgetAlertEvaluator.serializeConfig(cfg)
        )
        assertEquals(cfg, restored)

        val budgets = listOf(
            evalBudget(1, "Einkauf", 400.0, 200.0),  // 50 % -> no alert
            evalBudget(2, "Tanken", 200.0, 170.0),   // 85 % -> WARNING_80
            evalBudget(3, "Freizeit", 100.0, 115.0)  // 115 % -> EXCEEDED_100
        )

        val firstRun = BudgetAlertEvaluator.evaluateNewAlerts(budgets, cfg, 2026, 6, emptySet())
        assertEquals(2, firstRun.size)
        assertEquals(BudgetAlertLevel.WARNING_80, firstRun[0].level)
        assertEquals("Tanken", firstRun[0].budgetName)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, firstRun[1].level)
        assertEquals("Freizeit", firstRun[1].budgetName)

        // Dedup: same month & same thresholds must not fire again!
        val firedKeys = firstRun.map { it.dedupKey }.toSet()
        val secondRun = BudgetAlertEvaluator.evaluateNewAlerts(budgets, cfg, 2026, 6, firedKeys)
        assertTrue(secondRun.isEmpty())

        // Next month: same budgets MAY alert again
        val nextMonthRun = BudgetAlertEvaluator.evaluateNewAlerts(budgets, cfg, 2026, 7, firedKeys)
        assertEquals(2, nextMonthRun.size)

        // Backup interval checks
        val dayMs = 86_400_000L
        val t0 = 10_000_000_000L
        assertFalse(BudgetAlertEvaluator.isBackupDue(BackupReminderInterval.OFF, t0, t0 + 100 * dayMs))
        assertFalse(BudgetAlertEvaluator.isBackupDue(BackupReminderInterval.WEEKLY, t0, t0 + 6 * dayMs))
        assertTrue(BudgetAlertEvaluator.isBackupDue(BackupReminderInterval.WEEKLY, t0, t0 + 7 * dayMs))

        // Reminder 24h cooldown
        assertFalse(
            BudgetAlertEvaluator.isBackupReminderDue(
                cfg.copy(lastBackupReminderMillis = t0 + 7 * dayMs),
                lastKnownBackupMillis = t0,
                nowMillis = t0 + 7 * dayMs + 3_600_000L
            )
        )
        assertTrue(
            BudgetAlertEvaluator.isBackupReminderDue(
                cfg.copy(lastBackupReminderMillis = t0 + 7 * dayMs),
                lastKnownBackupMillis = t0,
                nowMillis = t0 + 8 * dayMs
            )
        )

        // Rollover math: positive remainder carries over, overspend does NOT reduce base goal
        val positiveRollover = BudgetAlertEvaluator.calculateRollover("Einkauf", 400.0, 400.0, 345.50, true)
        assertEquals(54.50, positiveRollover.rolloverAmount, 0.001)
        assertEquals(454.50, positiveRollover.effectiveGoal, 0.001)

        val negativePrev = BudgetAlertEvaluator.calculateRollover("Freizeit", 100.0, 100.0, 130.0, true)
        assertEquals(0.0, negativePrev.rolloverAmount, 0.001)
        assertEquals(100.0, negativePrev.effectiveGoal, 0.001)

        val disabledRollover = BudgetAlertEvaluator.calculateRollover("Einkauf", 400.0, 400.0, 345.50, false)
        assertEquals(0.0, disabledRollover.rolloverAmount, 0.001)
        assertEquals(400.0, disabledRollover.effectiveGoal, 0.001)
    }
}
