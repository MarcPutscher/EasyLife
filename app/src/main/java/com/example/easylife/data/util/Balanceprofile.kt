package com.example.easylife.data.util

import com.example.easylife.data.entity.HelperBalanceprofileEntity

enum class BalanceBucket(val label: String) {
    OUTCOME_ACCOUNT("Ausgaben Konto"),
    INCOME_ACCOUNT("Einnahmen Konto"),
    OUTCOME_CASH("Barausgaben"),
    INCOME_CASH("Bareinnahmen"),
    LETTER_OUTCOME("Ausgaben Briefumschlag"),
    LETTER_INCOME("Einnahmen Briefumschlag"),
    IGNORE("ignorieren");

    companion object {
        fun fromLabel(label: String): BalanceBucket? =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) }
    }
}

data class Balanceprofile(
    val id: Int = 0,
    val outcomeAccount: List<String> = emptyList(),
    val incomeAccount: List<String> = emptyList(),
    val outcomeCash: List<String> = emptyList(),
    val incomeCash: List<String> = emptyList(),
    val letterOutcome: List<String> = emptyList(),
    val letterIncome: List<String> = emptyList(),
    val ignore: List<String> = emptyList()
) {
    fun allAssignedReasons(): Set<String> = buildSet {
        addAll(outcomeAccount)
        addAll(incomeAccount)
        addAll(outcomeCash)
        addAll(incomeCash)
        addAll(letterOutcome)
        addAll(letterIncome)
        addAll(ignore)
    }

    fun reasonsForBucket(bucket: BalanceBucket): List<String> = when (bucket) {
        BalanceBucket.OUTCOME_ACCOUNT -> outcomeAccount
        BalanceBucket.INCOME_ACCOUNT -> incomeAccount
        BalanceBucket.OUTCOME_CASH -> outcomeCash
        BalanceBucket.INCOME_CASH -> incomeCash
        BalanceBucket.LETTER_OUTCOME -> letterOutcome
        BalanceBucket.LETTER_INCOME -> letterIncome
        BalanceBucket.IGNORE -> ignore
    }

    fun bucketForReason(reason: String): BalanceBucket? = when {
        outcomeAccount.contains(reason) -> BalanceBucket.OUTCOME_ACCOUNT
        incomeAccount.contains(reason) -> BalanceBucket.INCOME_ACCOUNT
        outcomeCash.contains(reason) -> BalanceBucket.OUTCOME_CASH
        incomeCash.contains(reason) -> BalanceBucket.INCOME_CASH
        letterOutcome.contains(reason) -> BalanceBucket.LETTER_OUTCOME
        letterIncome.contains(reason) -> BalanceBucket.LETTER_INCOME
        ignore.contains(reason) -> BalanceBucket.IGNORE
        else -> null
    }

    fun withoutReason(reason: String): Balanceprofile = copy(
        outcomeAccount = outcomeAccount.filterNot { it == reason },
        incomeAccount = incomeAccount.filterNot { it == reason },
        outcomeCash = outcomeCash.filterNot { it == reason },
        incomeCash = incomeCash.filterNot { it == reason },
        letterOutcome = letterOutcome.filterNot { it == reason },
        letterIncome = letterIncome.filterNot { it == reason },
        ignore = ignore.filterNot { it == reason }
    )

    fun withReasonInBucket(reason: String, bucket: BalanceBucket): Balanceprofile {
        val cleaned = withoutReason(reason)
        return when (bucket) {
            BalanceBucket.OUTCOME_ACCOUNT -> cleaned.copy(outcomeAccount = cleaned.outcomeAccount + reason)
            BalanceBucket.INCOME_ACCOUNT -> cleaned.copy(incomeAccount = cleaned.incomeAccount + reason)
            BalanceBucket.OUTCOME_CASH -> cleaned.copy(outcomeCash = cleaned.outcomeCash + reason)
            BalanceBucket.INCOME_CASH -> cleaned.copy(incomeCash = cleaned.incomeCash + reason)
            BalanceBucket.LETTER_OUTCOME -> cleaned.copy(letterOutcome = cleaned.letterOutcome + reason)
            BalanceBucket.LETTER_INCOME -> cleaned.copy(letterIncome = cleaned.letterIncome + reason)
            BalanceBucket.IGNORE -> cleaned.copy(ignore = cleaned.ignore + reason)
        }
    }

    fun replacingReason(oldReason: String, newReason: String): Balanceprofile = copy(
        outcomeAccount = outcomeAccount.map { if (it == oldReason) newReason else it }.distinct(),
        incomeAccount = incomeAccount.map { if (it == oldReason) newReason else it }.distinct(),
        outcomeCash = outcomeCash.map { if (it == oldReason) newReason else it }.distinct(),
        incomeCash = incomeCash.map { if (it == oldReason) newReason else it }.distinct(),
        letterOutcome = letterOutcome.map { if (it == oldReason) newReason else it }.distinct(),
        letterIncome = letterIncome.map { if (it == oldReason) newReason else it }.distinct(),
        ignore = ignore.map { if (it == oldReason) newReason else it }.distinct()
    )
}

/**
 * 1:1 Port von Balanceprofile_Konverter (Services/Financial_Book/BalanceService.cs).
 * Serialisiert jede der 7 Listen mit nachgestelltem '#' pro Eintrag ("Zweck1:Ausgaben#Zweck2:Ausgaben#").
 */
object BalanceprofileConverter {

    fun serializeBucket(items: List<String>): String {
        if (items.isEmpty()) return ""
        return buildString {
            for (item in items) {
                append(item)
                append('#')
            }
        }
    }

    fun deserializeBucket(raw: String?): List<String> {
        if (raw.isNullOrEmpty()) return emptyList()
        return raw.split('#').filter { it.isNotEmpty() }
    }

    fun serialize(profile: Balanceprofile): HelperBalanceprofileEntity {
        return HelperBalanceprofileEntity(
            id = profile.id,
            outcomeAccount = serializeBucket(profile.outcomeAccount),
            incomeAccount = serializeBucket(profile.incomeAccount),
            outcomeCash = serializeBucket(profile.outcomeCash),
            incomeCash = serializeBucket(profile.incomeCash),
            letterOutcome = serializeBucket(profile.letterOutcome),
            letterIncome = serializeBucket(profile.letterIncome),
            ignore = serializeBucket(profile.ignore)
        )
    }

    fun deserialize(entity: HelperBalanceprofileEntity): Balanceprofile {
        return Balanceprofile(
            id = entity.id,
            outcomeAccount = deserializeBucket(entity.outcomeAccount),
            incomeAccount = deserializeBucket(entity.incomeAccount),
            outcomeCash = deserializeBucket(entity.outcomeCash),
            incomeCash = deserializeBucket(entity.incomeCash),
            letterOutcome = deserializeBucket(entity.letterOutcome),
            letterIncome = deserializeBucket(entity.letterIncome),
            ignore = deserializeBucket(entity.ignore)
        )
    }

    /**
     * Reine Logik-Funktion für Check_for_Changes (Balance_PageModel.cs):
     * - Entfernt gelöschte / inaktive Zwecke aus allen 7 Eimern
     * - Liefert fehlende aktive Zwecke als unassignedReasons zurück
     */
    fun checkForChanges(
        profile: Balanceprofile,
        activeFullReasons: List<String>
    ): CheckForChangesEvaluation {
        val activeSet = activeFullReasons.toSet()
        val removed = mutableListOf<String>()
        var cleaned = profile

        for (existing in profile.allAssignedReasons()) {
            if (!activeSet.contains(existing)) {
                cleaned = cleaned.withoutReason(existing)
                removed.add(existing)
            }
        }

        val assignedAfterCleanup = cleaned.allAssignedReasons()
        val unassigned = activeFullReasons.filter { !assignedAfterCleanup.contains(it) }

        return CheckForChangesEvaluation(
            cleanedProfile = cleaned,
            removedStaleReasons = removed,
            unassignedReasons = unassigned,
            wasModified = removed.isNotEmpty()
        )
    }
}

data class CheckForChangesEvaluation(
    val cleanedProfile: Balanceprofile,
    val removedStaleReasons: List<String>,
    val unassignedReasons: List<String>,
    val wasModified: Boolean
)
