package com.example.easylife.data.util

import android.content.Context
import com.example.easylife.data.entity.TransaktionEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

enum class ContractInterval(val label: String, val monthlyFactor: Double, val sortRank: Int) {
    MONTHLY("Monatlich", 1.0, 1),
    QUARTERLY("Vierteljährlich", 1.0 / 3.0, 2),
    SEMIANNUAL("Halbjährlich", 1.0 / 6.0, 3),
    YEARLY("Jährlich", 1.0 / 12.0, 4),
    BIWEEKLY("Alle 2 Wochen", 26.0 / 12.0, 5),
    WEEKLY("Wöchentlich", 52.0 / 12.0, 6),
    DAILY("Täglich", 30.4375, 7)
}

enum class FixedCostsFilter(val label: String) {
    ALL("Alle"),
    EXPENSES("Ausgaben"),
    INCOME("Einnahmen"),
    DUE_THIS_MONTH("Diesen Monat offen")
}

data class FixedCostContract(
    val orderPrefix: String,
    val sampleTransactionId: Int,
    val zweck: String,
    val notiz: String,
    val isExpense: Boolean,
    val singleAmountAbs: Double,
    val monthlyEquivalentAbs: Double,
    val yearlyEquivalentAbs: Double,
    val interval: ContractInterval,
    val nextDueDateMillis: Long?,
    val nextDueDateFormatted: String?,
    val remainingThisMonthAbs: Double,
    val occurrencesCount: Int,
    val isActive: Boolean
)

data class FixedCostsSummary(
    val contracts: List<FixedCostContract>,
    val monthlyFixedExpenses: Double,
    val yearlyFixedExpenses: Double,
    val monthlyFixedIncome: Double,
    val yearlyFixedIncome: Double,
    val remainingExpensesThisMonth: Double,
    val remainingIncomeThisMonth: Double,
    val currentMainSaldo: Double,
    val freeUntilMonthEnd: Double,
    val daysLeftInMonth: Int,
    val dailyFreeBudget: Double
)

data class ContractReminderMetadata(
    val orderPrefix: String,
    val cancelDateText: String,
    val note: String
)

/**
 * Schema-freie Speicherung optionaler Kündigungs-/Verlängerungs-Notizen pro Vertrag
 * in `EasyLifePreferences` (100 % SQLite-Backup-kompatibel).
 */
object ContractReminderPrefs {
    const val KEY_CONTRACT_REMINDERS = "Beta_Contract_Reminders_V1"

    fun loadAll(context: Context): Map<String, ContractReminderMetadata> {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return deserialize(prefs.getString(KEY_CONTRACT_REMINDERS, null))
    }

    fun upsert(context: Context, metadata: ContractReminderMetadata) {
        val map = loadAll(context).toMutableMap()
        val cleanDate = metadata.cancelDateText.trim()
        val cleanNote = metadata.note.trim()
        if (cleanDate.isEmpty() && cleanNote.isEmpty()) {
            map.remove(metadata.orderPrefix)
        } else {
            map[metadata.orderPrefix] = metadata.copy(cancelDateText = cleanDate, note = cleanNote)
        }
        saveMap(context, map)
    }

    fun remove(context: Context, orderPrefix: String) {
        val map = loadAll(context).toMutableMap()
        map.remove(orderPrefix)
        saveMap(context, map)
    }

    private fun saveMap(context: Context, map: Map<String, ContractReminderMetadata>) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_CONTRACT_REMINDERS, serialize(map)).apply()
    }

    fun serialize(map: Map<String, ContractReminderMetadata>): String {
        return map.values.joinToString("\n") { item ->
            listOf(
                URLEncoder.encode(item.orderPrefix, "UTF-8"),
                URLEncoder.encode(item.cancelDateText, "UTF-8"),
                URLEncoder.encode(item.note, "UTF-8")
            ).joinToString("|")
        }
    }

    fun deserialize(raw: String?): Map<String, ContractReminderMetadata> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, ContractReminderMetadata>()
        raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@forEach
            val prefix = decode(parts[0]).trim()
            val dateText = decode(parts[1]).trim()
            val note = decode(parts[2]).trim()
            if (prefix.isNotEmpty() && (dateText.isNotEmpty() || note.isNotEmpty())) {
                out[prefix] = ContractReminderMetadata(prefix, dateText, note)
            }
        }
        return out
    }

    private fun decode(v: String): String = try {
        URLDecoder.decode(v, "UTF-8")
    } catch (_: Exception) {
        v
    }
}

/**
 * Reine, JVM-testbare Berechnungslogik für die Fixkosten- & Vertrags-Übersicht:
 * - Gruppiert alle aktiven Dauerauftrags-Buchungen über ihr `Auftrags_id`-Präfix
 * - Erkennt den Rhythmus (Monatlich, Vierteljährlich, Halbjährlich, Jährlich, Wöchentlich, Täglich)
 * - Rechnet Quartals-/Jahresverträge anteilig pro Monat um
 * - Berechnet offene Fixkosten bis Monatsende & „Frei verfügbar bis Monatsende“ (inkl. Tagesbudget)
 */
object FixedCostsCalculator {

    private const val DAY_MS = 86_400_000L

    fun calculate(
        recurringTransactions: List<TransaktionEntity>,
        currentMainSaldo: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): FixedCostsSummary {
        val calToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMillis = calToday.timeInMillis
        val todayDayOfMonth = calToday.get(Calendar.DAY_OF_MONTH)
        val maxDayInMonth = calToday.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysLeftInMonth = max(1, maxDayInMonth - todayDayOfMonth + 1)

        val calMonthEnd = (calToday.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, maxDayInMonth)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val monthEndMillis = calMonthEnd.timeInMillis

        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN)

        val grouped = recurringTransactions
            .filter { !it.auftragsId.isNullOrBlank() && (it.contentVisibility != false) }
            .groupBy { it.auftragsId!!.substringBefore('.').trim() }
            .filterKeys { it.isNotEmpty() }

        val contracts = mutableListOf<FixedCostContract>()

        for ((prefix, txList) in grouped) {
            val sorted = txList.sortedBy { it.datum ?: 0L }
            val millisList = sorted.mapNotNull { tx ->
                tx.datum?.takeIf { it > 0L }?.let { DateTimeUtils.ticksToDate(it).time }
            }
            if (millisList.isEmpty()) continue

            val interval = detectInterval(
                intervalLabel = sorted.lastNotNullOfOrNull { it.artAnWiederholungen?.takeIf { s -> s.isNotBlank() } },
                sortedMillis = millisList
            )

            // Repräsentative Buchung: nächster anstehender Termin ab heute, sonst letzter Termin
            val upcomingEntries = sorted.mapNotNull { tx ->
                val ms = tx.datum?.takeIf { it > 0L }?.let { DateTimeUtils.ticksToDate(it).time } ?: return@mapNotNull null
                if (ms >= todayStartMillis) tx to ms else null
            }
            val representative = upcomingEntries.firstOrNull()?.first ?: sorted.last()
            val signedAmount = SeriesDirtyFieldUpdater.parseGermanAmount(representative.betrag) ?: 0.0
            if (abs(signedAmount) < 0.005) continue

            val isExpense = signedAmount < 0.0
            val singleAbs = round2(abs(signedAmount))
            val monthlyAbs = round2(singleAbs * interval.monthlyFactor)
            val yearlyAbs = round2(monthlyAbs * 12.0)

            val nextDueMs = upcomingEntries.firstOrNull()?.second
            val remainingThisMonth = upcomingEntries
                .filter { (_, ms) -> ms in todayStartMillis..monthEndMillis }
                .sumOf { (tx, _) -> abs(SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: 0.0) }
                .let { round2(it) }

            val lastMs = millisList.last()
            val activeLookbackDays = when (interval) {
                ContractInterval.YEARLY -> 420L
                ContractInterval.SEMIANNUAL -> 220L
                ContractInterval.QUARTERLY -> 120L
                else -> 65L
            }
            val isActive = nextDueMs != null || (todayStartMillis - lastMs) <= activeLookbackDays * DAY_MS

            val cleanZweck = representative.zweck?.substringBefore(':')?.trim().orEmpty().ifBlank { "Ohne Zweck" }
            val cleanNotiz = representative.notiz?.trim().orEmpty()

            contracts.add(
                FixedCostContract(
                    orderPrefix = prefix,
                    sampleTransactionId = representative.id,
                    zweck = cleanZweck,
                    notiz = cleanNotiz,
                    isExpense = isExpense,
                    singleAmountAbs = singleAbs,
                    monthlyEquivalentAbs = monthlyAbs,
                    yearlyEquivalentAbs = yearlyAbs,
                    interval = interval,
                    nextDueDateMillis = nextDueMs,
                    nextDueDateFormatted = nextDueMs?.let { dateFormat.format(Date(it)) },
                    remainingThisMonthAbs = remainingThisMonth,
                    occurrencesCount = sorted.size,
                    isActive = isActive
                )
            )
        }

        val activeContracts = contracts
            .filter { it.isActive }
            .sortedWith(
                compareByDescending<FixedCostContract> { it.isExpense }
                    .thenByDescending { it.monthlyEquivalentAbs }
                    .thenBy { it.zweck.lowercase(Locale.GERMAN) }
            )

        val monthlyExp = round2(activeContracts.filter { it.isExpense }.sumOf { it.monthlyEquivalentAbs })
        val yearlyExp = round2(activeContracts.filter { it.isExpense }.sumOf { it.yearlyEquivalentAbs })
        val monthlyInc = round2(activeContracts.filter { !it.isExpense }.sumOf { it.monthlyEquivalentAbs })
        val yearlyInc = round2(activeContracts.filter { !it.isExpense }.sumOf { it.yearlyEquivalentAbs })
        val remExpMonth = round2(activeContracts.filter { it.isExpense }.sumOf { it.remainingThisMonthAbs })
        val remIncMonth = round2(activeContracts.filter { !it.isExpense }.sumOf { it.remainingThisMonthAbs })
        val freeMonthEnd = round2(currentMainSaldo - remExpMonth + remIncMonth)
        val dailyFree = round2(freeMonthEnd / daysLeftInMonth.toDouble())

        return FixedCostsSummary(
            contracts = activeContracts,
            monthlyFixedExpenses = monthlyExp,
            yearlyFixedExpenses = yearlyExp,
            monthlyFixedIncome = monthlyInc,
            yearlyFixedIncome = yearlyInc,
            remainingExpensesThisMonth = remExpMonth,
            remainingIncomeThisMonth = remIncMonth,
            currentMainSaldo = round2(currentMainSaldo),
            freeUntilMonthEnd = freeMonthEnd,
            daysLeftInMonth = daysLeftInMonth,
            dailyFreeBudget = dailyFree
        )
    }

    internal fun detectInterval(
        intervalLabel: String?,
        sortedMillis: List<Long>
    ): ContractInterval {
        val norm = intervalLabel?.trim()?.lowercase(Locale.GERMAN).orEmpty()
        when {
            norm.contains("viertelj") || norm.contains("quartal") || norm.contains("3 monat") ->
                return ContractInterval.QUARTERLY
            norm.contains("halbj") || norm.contains("6 monat") ->
                return ContractInterval.SEMIANNUAL
            norm.contains("jahr") || norm.contains("jähr") ->
                return ContractInterval.YEARLY
            norm.contains("2 woch") || norm.contains("vierzehnt") || norm.contains("14 tag") ->
                return ContractInterval.BIWEEKLY
            norm.contains("woch") ->
                return ContractInterval.WEEKLY
            norm.contains("tag") || norm.contains("tägl") ->
                return ContractInterval.DAILY
            norm.contains("monat") ->
                return ContractInterval.MONTHLY
        }

        // Fallback über Median-Abstand aufeinanderfolgender Termine
        if (sortedMillis.size >= 2) {
            val diffsDays = mutableListOf<Long>()
            for (i in 1 until sortedMillis.size) {
                val d = ((sortedMillis[i] - sortedMillis[i - 1]).toDouble() / DAY_MS).roundToLong()
                if (d > 0L) diffsDays.add(d)
            }
            if (diffsDays.isNotEmpty()) {
                diffsDays.sort()
                val median = diffsDays[diffsDays.size / 2]
                return when {
                    median <= 2L -> ContractInterval.DAILY
                    median in 5L..10L -> ContractInterval.WEEKLY
                    median in 11L..20L -> ContractInterval.BIWEEKLY
                    median in 21L..45L -> ContractInterval.MONTHLY
                    median in 70L..115L -> ContractInterval.QUARTERLY
                    median in 150L..215L -> ContractInterval.SEMIANNUAL
                    median >= 300L -> ContractInterval.YEARLY
                    else -> ContractInterval.MONTHLY
                }
            }
        }
        return ContractInterval.MONTHLY
    }

    private fun <T, R> List<T>.lastNotNullOfOrNull(transform: (T) -> R?): R? {
        for (i in lastIndex downTo 0) {
            val v = transform(this[i])
            if (v != null) return v
        }
        return null
    }

    fun formatEuro(amount: Double): String {
        return String.format(Locale.GERMAN, "%,.2f €", round2(amount))
    }

    private fun round2(value: Double): Double {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}
