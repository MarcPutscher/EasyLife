package com.example.easylife.data.util

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class BackupReminderInterval(val days: Int, val label: String) {
    OFF(0, "Aus"),
    WEEKLY(7, "Wöchentlich"),
    BIWEEKLY(14, "Alle 14 Tage"),
    MONTHLY(30, "Monatlich");

    companion object {
        fun fromDays(days: Int): BackupReminderInterval =
            entries.firstOrNull { it.days == days } ?: OFF
    }
}

data class AutomationConfig(
    val backupInterval: BackupReminderInterval = BackupReminderInterval.OFF,
    val autoBackupFolderUri: String = "",
    val autoBackupKeepCount: Int = 5,
    val budgetAlertsEnabled: Boolean = true,
    val warnAt80Percent: Boolean = true,
    val warnAt100Percent: Boolean = true,
    val budgetRolloverEnabled: Boolean = false,
    val lastAutoBackupMillis: Long = 0L,
    val lastBackupReminderMillis: Long = 0L
)

enum class BudgetAlertLevel(val thresholdCode: Int) {
    WARNING_80(80),
    EXCEEDED_100(100)
}

data class BudgetAlertEvent(
    val budgetId: Int,
    val budgetName: String,
    val level: BudgetAlertLevel,
    val percentInt: Int,
    val spent: Double,
    val goal: Double,
    val dedupKey: String,
    val title: String,
    val message: String
)

data class BudgetRolloverResult(
    val budgetName: String,
    val baseGoal: Double,
    val previousMonthRemaining: Double,
    val rolloverAmount: Double,
    val effectiveGoal: Double
)

/**
 * Reine, JVM-testbare Logik für Phase 8.6:
 * - Budget-Schwellenwarnungen bei 80 % (Vorwarnung) & 100 % (überschritten) mit Monats-Dedup
 * - Fälligkeitsprüfung für Backup-Erinnerung & automatisches Ordner-Backup
 * - Optionaler Restbudget-Übertrag (Rollover) in den Folgemonat
 */
object BudgetAlertEvaluator {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun buildDedupKey(year: Int, monthOneBased: Int, budgetId: Int, level: BudgetAlertLevel): String {
        return String.format(Locale.ROOT, "%04d-%02d|%d|%d", year, monthOneBased, budgetId, level.thresholdCode)
    }

    fun evaluateNewAlerts(
        budgets: List<EvaluatedBudget>,
        config: AutomationConfig,
        year: Int,
        monthOneBased: Int,
        alreadyFiredKeys: Set<String>
    ): List<BudgetAlertEvent> {
        if (!config.budgetAlertsEnabled) return emptyList()
        val events = mutableListOf<BudgetAlertEvent>()

        for (budget in budgets) {
            if (budget.goal <= 0.0) continue
            val budgetId = budget.entity.id
            val isExceeded = budget.spent > budget.goal || budget.percentInt >= 100
            val isWarning = !isExceeded && budget.percentInt >= 80

            if (isExceeded && config.warnAt100Percent) {
                val key = buildDedupKey(year, monthOneBased, budgetId, BudgetAlertLevel.EXCEEDED_100)
                if (key !in alreadyFiredKeys) {
                    val over = round2((budget.spent - budget.goal).coerceAtLeast(0.0))
                    val msg = if (over > 0.0) {
                        "Budget „${budget.name}“ ist zu ${budget.percentInt} % ausgeschöpft (${formatEuroPlain(budget.spent)} / ${formatEuroPlain(budget.goal)}, +${formatEuroPlain(over)} darüber)."
                    } else {
                        "Budget „${budget.name}“ hat 100 % erreicht (${formatEuroPlain(budget.spent)} / ${formatEuroPlain(budget.goal)})."
                    }
                    events += BudgetAlertEvent(
                        budgetId = budgetId,
                        budgetName = budget.name,
                        level = BudgetAlertLevel.EXCEEDED_100,
                        percentInt = budget.percentInt,
                        spent = budget.spent,
                        goal = budget.goal,
                        dedupKey = key,
                        title = "Budget überschritten: ${budget.name}",
                        message = msg
                    )
                }
            } else if (isWarning && config.warnAt80Percent) {
                val key = buildDedupKey(year, monthOneBased, budgetId, BudgetAlertLevel.WARNING_80)
                if (key !in alreadyFiredKeys) {
                    val remaining = round2(budget.remaining.coerceAtLeast(0.0))
                    events += BudgetAlertEvent(
                        budgetId = budgetId,
                        budgetName = budget.name,
                        level = BudgetAlertLevel.WARNING_80,
                        percentInt = budget.percentInt,
                        spent = budget.spent,
                        goal = budget.goal,
                        dedupKey = key,
                        title = "Budget-Vorwarnung (${budget.percentInt} %): ${budget.name}",
                        message = "Bereits ${formatEuroPlain(budget.spent)} von ${formatEuroPlain(budget.goal)} verbraucht (noch ${formatEuroPlain(remaining)} frei)."
                    )
                }
            }
        }
        return events
    }

    fun isBackupDue(
        interval: BackupReminderInterval,
        lastBackupMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (interval == BackupReminderInterval.OFF) return false
        if (lastBackupMillis <= 0L) return true
        val elapsed = (nowMillis - lastBackupMillis).coerceAtLeast(0L)
        return elapsed >= interval.days * MILLIS_PER_DAY
    }

    fun isBackupReminderDue(
        config: AutomationConfig,
        lastKnownBackupMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (!isBackupDue(config.backupInterval, lastKnownBackupMillis, nowMillis)) return false
        if (config.lastBackupReminderMillis > 0L) {
            val sinceReminder = (nowMillis - config.lastBackupReminderMillis).coerceAtLeast(0L)
            if (sinceReminder < MILLIS_PER_DAY) return false
        }
        return true
    }

    /**
     * Berechnet den optionalen Budget-Übertrag (Rollover) aus dem Vormonat:
     * Nur positives Restbudget wird übertragen (keine negativen Schulden).
     */
    fun calculateRollover(
        budgetName: String,
        baseGoal: Double,
        previousMonthGoal: Double,
        previousMonthSpent: Double,
        rolloverEnabled: Boolean
    ): BudgetRolloverResult {
        val prevRemaining = round2(previousMonthGoal - previousMonthSpent)
        val rollover = if (rolloverEnabled && prevRemaining > 0.0) prevRemaining else 0.0
        val effective = round2(baseGoal + rollover)
        return BudgetRolloverResult(
            budgetName = budgetName,
            baseGoal = round2(baseGoal),
            previousMonthRemaining = prevRemaining,
            rolloverAmount = rollover,
            effectiveGoal = effective
        )
    }

    fun serializeConfig(config: AutomationConfig): String {
        return listOf(
            config.backupInterval.days.toString(),
            enc(config.autoBackupFolderUri),
            config.autoBackupKeepCount.coerceIn(1, 20).toString(),
            if (config.budgetAlertsEnabled) "1" else "0",
            if (config.warnAt80Percent) "1" else "0",
            if (config.warnAt100Percent) "1" else "0",
            if (config.budgetRolloverEnabled) "1" else "0",
            config.lastAutoBackupMillis.toString(),
            config.lastBackupReminderMillis.toString()
        ).joinToString("|")
    }

    fun deserializeConfig(raw: String?): AutomationConfig {
        if (raw.isNullOrBlank()) return AutomationConfig()
        val p = raw.split("|")
        return AutomationConfig(
            backupInterval = BackupReminderInterval.fromDays(p.getOrNull(0)?.toIntOrNull() ?: 0),
            autoBackupFolderUri = p.getOrNull(1)?.let(::dec).orEmpty(),
            autoBackupKeepCount = (p.getOrNull(2)?.toIntOrNull() ?: 5).coerceIn(1, 20),
            budgetAlertsEnabled = p.getOrNull(3) != "0",
            warnAt80Percent = p.getOrNull(4) != "0",
            warnAt100Percent = p.getOrNull(5) != "0",
            budgetRolloverEnabled = p.getOrNull(6) == "1",
            lastAutoBackupMillis = p.getOrNull(7)?.toLongOrNull() ?: 0L,
            lastBackupReminderMillis = p.getOrNull(8)?.toLongOrNull() ?: 0L
        )
    }

    private fun round2(v: Double): Double {
        val r = (v * 100.0).roundToLong() / 100.0
        return if (abs(r) < 0.0001) 0.0 else r
    }

    private fun formatEuroPlain(v: Double): String = String.format(Locale.GERMANY, "%.2f €", v)
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
    private fun dec(v: String): String = runCatching { URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)
}
