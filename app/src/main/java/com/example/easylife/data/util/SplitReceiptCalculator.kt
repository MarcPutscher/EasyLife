package com.example.easylife.data.util

import com.example.easylife.data.entity.ReceiptItemRuleEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * UI- und Berechnungsmodell für einen einzelnen Artikel im Split-Kassenzettel-Dialog.
 */
data class SplitReceiptItemSelection(
    val id: Int,
    val name: String,
    val quantity: Int,
    val totalPrice: Double,
    val isSelected: Boolean = true,
    val includeInNote: Boolean = true,
    val assignedZweck: String,
    val isCustomZweck: Boolean = false,
    val rememberRule: Boolean = false,
    val matchedRuleKeyword: String? = null,
    val isDiscountOrDeposit: Boolean = false,
    val confidence: ReceiptItemConfidence = ReceiptItemConfidence.HIGH,
    val warningReason: String? = null
) {
    val hasRecognitionWarning: Boolean
        get() = confidence != ReceiptItemConfidence.HIGH
}

/**
 * Eine nach Zweck gruppierte Transaktion, die aus dem Split-Kassenzettel erzeugt wird.
 */
data class SplitReceiptGroup(
    val zweckName: String,
    val totalAmount: Double,
    val formattedAmount: String,
    val items: List<SplitReceiptItemSelection>,
    val generatedNote: String
)

/**
 * Einzelner Eintrag in der schrittweisen Prüf-Warteschlange (Queue) für das reguläre
 * Transaktion-hinzufügen-Formular.
 */
data class ReceiptQueueEntry(
    val zweckName: String?,
    val amountText: String?,
    val detectedDate: Date?,
    val noteText: String?
)

/**
 * Zustand der Prüf-Warteschlange bei aufgeteilten Kassenzetteln (z. B. Buchung 1 von 2 -> 2 von 2).
 */
data class ReceiptReviewQueueState(
    val entries: List<ReceiptQueueEntry> = emptyList(),
    val currentIndex: Int = 0
) {
    val totalCount: Int get() = entries.size
    val currentNumber: Int get() = currentIndex + 1
    val currentEntry: ReceiptQueueEntry? get() = entries.getOrNull(currentIndex)
    val hasActiveEntry: Boolean get() = currentEntry != null
    val isMultiStep: Boolean get() = entries.size > 1
    val hasNextEntry: Boolean get() = currentIndex + 1 < entries.size

    fun advance(): ReceiptReviewQueueState {
        val nextIndex = currentIndex + 1
        return if (nextIndex < entries.size) {
            copy(currentIndex = nextIndex)
        } else {
            ReceiptReviewQueueState()
        }
    }
}

/**
 * Reine, isoliert testbare Geschäftslogik für den Split-Kassenzettel-Scanner:
 * - Normalisierung & Validierung von Artikel-Schlüsselwörtern für Lern-Regeln
 * - Automatisches Matchen gespeicherter Regeln (`ReceiptItemRuleEntity`, z. B. "katzenstreu" -> "Tiere")
 * - Globale & individuelle "In Notiz"-Steuerung pro Artikel
 * - Gruppierung ausgewählter Artikel nach Zweck inkl. exakter BigDecimal-Summenbildung
 * - Aufbau der Prüf-Warteschlange (Queue) für das reguläre Hinzufügen-Formular
 */
object SplitReceiptCalculator {

    const val MERCHANT_RULE_PREFIX = "merchant:"

    private val trailingUnitSuffixRegex = Regex(
        "\\s+\\d+(?:[.,]\\d+)?\\s*(?:kg|g|mg|l|ml|cl|stk\\.?|st\\.?|%|er)\\b.*$",
        RegexOption.IGNORE_CASE
    )

    fun isMerchantRule(rule: ReceiptItemRuleEntity): Boolean {
        return rule.keyword.startsWith(MERCHANT_RULE_PREFIX, ignoreCase = true)
    }

    fun getDisplayKeyword(rule: ReceiptItemRuleEntity): String {
        return if (isMerchantRule(rule)) {
            rule.keyword.substring(MERCHANT_RULE_PREFIX.length).trim()
        } else {
            rule.keyword
        }
    }

    /**
     * Normalisiert einen Artikelnamen in ein wiederverwendbares Schlüsselwort
     * (lowercase, getrimmt, optionale Packungsgrößen am Ende entfernt, z. B. "Katzenstreu 10L" -> "katzenstreu").
     */
    fun extractRuleKeyword(itemName: String): String {
        val base = itemName
            .trim()
            .lowercase(Locale.GERMAN)
            .replace(Regex("\\s+"), " ")
        if (base.isEmpty()) return ""

        val stripped = base.replace(trailingUnitSuffixRegex, "").trim()
        return if (stripped.count { it.isLetter() } >= 3) stripped else base
    }

    /**
     * Erstellt eine bereinigte Regel aus Nutzereingabe (Stichwort lowercase getrimmt + gewählter Zweck).
     * Bei `isMerchantRule = true` wird das Stichwort mit `merchant:` gespeichert (z. B. `merchant:deutsche post`).
     * Gibt null zurück, falls Stichwort (< 2 Zeichen) oder Zweck leer ist.
     */
    fun buildNormalizedRule(
        rawKeyword: String,
        zweckName: String,
        isMerchantRule: Boolean = false
    ): ReceiptItemRuleEntity? {
        val strippedPrefix = if (rawKeyword.trim().startsWith(MERCHANT_RULE_PREFIX, ignoreCase = true)) {
            rawKeyword.trim().substring(MERCHANT_RULE_PREFIX.length)
        } else {
            rawKeyword
        }
        val normalizedKeyword = strippedPrefix
            .trim()
            .lowercase(Locale.GERMAN)
            .replace(Regex("\\s+"), " ")
        val cleanZweck = zweckName.substringBefore(':').trim()
        if (normalizedKeyword.length < 2 || cleanZweck.isBlank()) return null
        val storedKey = if (isMerchantRule) "$MERCHANT_RULE_PREFIX$normalizedKeyword" else normalizedKeyword
        return ReceiptItemRuleEntity(keyword = storedKey, zweckName = cleanZweck)
    }

    /**
     * Aktualisiert eine In-Memory-Regelliste (inkl. Umbenennung des Stichworts) deterministisch.
     */
    fun applyRuleEdit(
        existingRules: List<ReceiptItemRuleEntity>,
        oldKeyword: String?,
        rawNewKeyword: String,
        newZweckName: String,
        isMerchantRule: Boolean = false
    ): List<ReceiptItemRuleEntity> {
        val normalized = buildNormalizedRule(rawNewKeyword, newZweckName, isMerchantRule) ?: return existingRules
        val filtered = existingRules.filterNot { rule ->
            (oldKeyword != null && rule.keyword.equals(oldKeyword, ignoreCase = true)) ||
                rule.keyword.equals(normalized.keyword, ignoreCase = true)
        }
        return (filtered + normalized).sortedBy { it.keyword }
    }

    /**
     * Sucht die beste gespeicherte Händler-Regel (`merchant:...`) anhand des erkannten
     * Händlernamens oder der obersten Kopfzeilen des Bon-Texts (z. B. "Deutsche Post" -> "Sonstiges").
     */
    fun findMatchingMerchantRule(
        merchantName: String?,
        rawText: String?,
        rules: List<ReceiptItemRuleEntity>
    ): ReceiptItemRuleEntity? {
        val merchantRules = rules.filter { isMerchantRule(it) }
        if (merchantRules.isEmpty()) return null

        val normMerchant = merchantName
            ?.trim()
            ?.lowercase(Locale.GERMAN)
            ?.replace(Regex("\\s+"), " ")
            .orEmpty()

        if (normMerchant.isNotEmpty()) {
            val exact = merchantRules.firstOrNull { rule ->
                val kw = getDisplayKeyword(rule).lowercase(Locale.GERMAN)
                kw.isNotEmpty() && kw == normMerchant
            }
            if (exact != null) return exact

            val contained = merchantRules
                .filter { rule ->
                    val kw = getDisplayKeyword(rule).lowercase(Locale.GERMAN)
                    kw.length >= 2 && (
                        normMerchant.contains(kw) ||
                            (normMerchant.length >= 3 && kw.contains(normMerchant))
                        )
                }
                .maxByOrNull { getDisplayKeyword(it).length }
            if (contained != null) return contained
        }

        if (!rawText.isNullOrBlank()) {
            val headerWindow = rawText
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .split('\n')
                .map { it.trim().lowercase(Locale.GERMAN).replace(Regex("\\s+"), " ") }
                .filter { it.isNotEmpty() }
                .take(10)
                .joinToString("\n")

            if (headerWindow.isNotEmpty()) {
                return merchantRules
                    .filter { rule ->
                        val kw = getDisplayKeyword(rule).lowercase(Locale.GERMAN)
                        kw.length >= 3 && headerWindow.contains(kw)
                    }
                    .maxByOrNull { getDisplayKeyword(it).length }
            }
        }
        return null
    }

    /**
     * Sucht die beste gespeicherte Artikel-Lern-Regel für einen Artikelnamen:
     * 1. Exakter Treffer auf normalisiertem Namen
     * 2. Längstes enthaltenes Regel-Schlüsselwort (z. B. Regel "katzenstreu" matcht "Bio Katzenstreu 10L")
     * Händler-Regeln (`merchant:...`) werden hierbei bewusst ignoriert.
     */
    fun findMatchingRule(
        itemName: String,
        rules: List<ReceiptItemRuleEntity>
    ): ReceiptItemRuleEntity? {
        val itemRules = rules.filterNot { isMerchantRule(it) }
        if (itemRules.isEmpty() || itemName.isBlank()) return null
        val fullLower = itemName.trim().lowercase(Locale.GERMAN).replace(Regex("\\s+"), " ")
        val coreLower = extractRuleKeyword(itemName)

        val exact = itemRules.firstOrNull { rule ->
            val kw = rule.keyword.trim().lowercase(Locale.GERMAN)
            kw.isNotEmpty() && (kw == fullLower || kw == coreLower)
        }
        if (exact != null) return exact

        return itemRules
            .filter { rule ->
                val kw = rule.keyword.trim().lowercase(Locale.GERMAN)
                kw.length >= 3 && (fullLower.contains(kw) || (coreLower.length >= 4 && kw.contains(coreLower)))
            }
            .maxByOrNull { it.keyword.length }
    }

    /**
     * Erzeugt die initiale Artikel-Liste für den Split-Bon-Dialog.
     * Artikel mit passender Lern-Regel erhalten automatisch den gelernten Zweck.
     */
    fun buildInitialSelections(
        lineItems: List<ReceiptLineItem>,
        defaultZweck: String,
        rules: List<ReceiptItemRuleEntity>,
        availableZweckNames: List<String> = emptyList(),
        includeAllInNote: Boolean = true
    ): List<SplitReceiptItemSelection> {
        val availableMap = availableZweckNames.associateBy { it.lowercase(Locale.GERMAN) }
        val selections = mutableListOf<SplitReceiptItemSelection>()

        for ((index, item) in lineItems.withIndex()) {
            val matchedRule = findMatchingRule(item.name, rules)
            val resolvedRuleZweck = matchedRule?.zweckName?.let { ruleZweck ->
                if (availableMap.isEmpty()) {
                    ruleZweck
                } else {
                    availableMap[ruleZweck.lowercase(Locale.GERMAN)]
                }
            }

            // Artikelbezogene Rabatte erben automatisch den Zweck des zugehörigen Vorartikels
            val inheritedParentZweck = if (resolvedRuleZweck == null && item.isDiscount && item.linkedParentIndex != null) {
                selections.getOrNull(item.linkedParentIndex)?.assignedZweck
            } else {
                null
            }

            val assignedZweck = resolvedRuleZweck ?: inheritedParentZweck ?: defaultZweck
            val differsFromDefault = !assignedZweck.equals(defaultZweck, ignoreCase = true)

            selections.add(
                SplitReceiptItemSelection(
                    id = index,
                    name = item.name,
                    quantity = item.quantity.coerceAtLeast(1),
                    totalPrice = item.totalPrice,
                    isSelected = true,
                    includeInNote = includeAllInNote,
                    assignedZweck = assignedZweck,
                    isCustomZweck = differsFromDefault,
                    rememberRule = false,
                    matchedRuleKeyword = if (resolvedRuleZweck != null) matchedRule?.keyword else null,
                    isDiscountOrDeposit = item.isDiscountOrDeposit,
                    confidence = item.confidence,
                    warningReason = item.warningReason
                )
            )
        }
        return selections
    }

    /**
     * Aktualisiert den Haupt-Zweck des Bons: Alle Artikel, die noch keinen eigenen/gelernten
     * Zweck besitzen (`!isCustomZweck`), übernehmen den neuen Haupt-Zweck automatisch.
     */
    fun applyDefaultZweckChange(
        items: List<SplitReceiptItemSelection>,
        newDefaultZweck: String
    ): List<SplitReceiptItemSelection> {
        return items.map { item ->
            if (!item.isCustomZweck) {
                item.copy(assignedZweck = newDefaultZweck)
            } else {
                item
            }
        }
    }

    /**
     * Schaltet den Hauptschalter "Alle Artikel in Notizen übernehmen" auf alle Positionen um.
     */
    fun applyGlobalIncludeInNote(
        items: List<SplitReceiptItemSelection>,
        includeAll: Boolean
    ): List<SplitReceiptItemSelection> {
        return items.map { it.copy(includeInNote = includeAll) }
    }

    /**
     * Schaltet "In Notiz" individuell für einen einzelnen Artikel um.
     */
    fun toggleItemIncludeInNote(
        items: List<SplitReceiptItemSelection>,
        itemId: Int,
        include: Boolean
    ): List<SplitReceiptItemSelection> {
        return items.map { item ->
            if (item.id == itemId) item.copy(includeInNote = include) else item
        }
    }

    /**
     * Fügt einen fehlenden Artikel manuell zur aktuellen Auswahl hinzu.
     * Vergibt automatisch eine eindeutige ID, übernimmt wahlweise einen explizit gewählten Zweck
     * oder prüft gespeicherte Lern-Regeln und rundet den Betrag exakt auf 2 Nachkommastellen.
     */
    fun addManualItem(
        items: List<SplitReceiptItemSelection>,
        name: String,
        quantity: Int,
        totalPrice: Double,
        defaultZweck: String,
        selectedZweck: String? = null,
        rules: List<ReceiptItemRuleEntity> = emptyList(),
        availableZweckNames: List<String> = emptyList(),
        includeInNote: Boolean = true
    ): List<SplitReceiptItemSelection> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return items

        val safeQuantity = quantity.coerceAtLeast(1)
        val roundedPrice = BigDecimal.valueOf(totalPrice)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
        val nextId = (items.maxOfOrNull { it.id } ?: -1) + 1

        val availableMap = availableZweckNames.associateBy { it.lowercase(Locale.GERMAN) }
        val explicitZweck = selectedZweck?.trim()?.takeIf { it.isNotEmpty() }

        val assignedZweck: String
        val isCustomZweck: Boolean
        val rememberRule: Boolean
        val matchedRuleKeyword: String?

        if (explicitZweck != null) {
            assignedZweck = availableMap[explicitZweck.lowercase(Locale.GERMAN)] ?: explicitZweck
            val differs = !assignedZweck.equals(defaultZweck, ignoreCase = true)
            isCustomZweck = differs
            rememberRule = differs
            matchedRuleKeyword = null
        } else {
            val matchedRule = findMatchingRule(cleanName, rules)
            val resolvedRuleZweck = matchedRule?.zweckName?.let { ruleZweck ->
                if (availableMap.isEmpty()) {
                    ruleZweck
                } else {
                    availableMap[ruleZweck.lowercase(Locale.GERMAN)]
                }
            }
            assignedZweck = resolvedRuleZweck ?: defaultZweck
            isCustomZweck = !assignedZweck.equals(defaultZweck, ignoreCase = true)
            rememberRule = false
            matchedRuleKeyword = if (resolvedRuleZweck != null) matchedRule?.keyword else null
        }

        val newItem = SplitReceiptItemSelection(
            id = nextId,
            name = cleanName,
            quantity = safeQuantity,
            totalPrice = roundedPrice,
            isSelected = true,
            includeInNote = includeInNote,
            assignedZweck = assignedZweck,
            isCustomZweck = isCustomZweck,
            rememberRule = rememberRule,
            matchedRuleKeyword = matchedRuleKeyword,
            isDiscountOrDeposit = roundedPrice < 0.0
        )
        return items + newItem
    }

    /**
     * Weist einem einzelnen Artikel manuell einen neuen Zweck zu.
     * Weicht dieser vom Haupt-Zweck ab, wird `rememberRule = true` standardmäßig aktiviert.
     */
    fun assignItemZweck(
        item: SplitReceiptItemSelection,
        newZweck: String,
        defaultZweck: String
    ): SplitReceiptItemSelection {
        val differs = !newZweck.equals(defaultZweck, ignoreCase = true)
        return item.copy(
            assignedZweck = newZweck,
            isCustomZweck = differs,
            rememberRule = differs,
            matchedRuleKeyword = null
        )
    }

    /**
     * Wendet geänderte/neue Lern-Regeln auf bestehende Auswahlzeilen an, sofern der Nutzer
     * sie noch nicht manuell überschrieben hat (`!item.rememberRule`).
     */
    fun reapplyRulesToUneditedItems(
        items: List<SplitReceiptItemSelection>,
        defaultZweck: String,
        rules: List<ReceiptItemRuleEntity>,
        availableZweckNames: List<String>
    ): List<SplitReceiptItemSelection> {
        val availableMap = availableZweckNames.associateBy { it.lowercase(Locale.GERMAN) }
        return items.map { item ->
            if (item.rememberRule) {
                item
            } else {
                val matchedRule = findMatchingRule(item.name, rules)
                val resolvedRuleZweck = matchedRule?.zweckName?.let { ruleZweck ->
                    if (availableMap.isEmpty()) ruleZweck else availableMap[ruleZweck.lowercase(Locale.GERMAN)]
                }
                if (resolvedRuleZweck != null) {
                    val differs = !resolvedRuleZweck.equals(defaultZweck, ignoreCase = true)
                    item.copy(
                        assignedZweck = resolvedRuleZweck,
                        isCustomZweck = differs,
                        matchedRuleKeyword = matchedRule.keyword
                    )
                } else if (item.matchedRuleKeyword != null) {
                    // Regel wurde gelöscht -> zurück auf Haupt-Zweck
                    item.copy(
                        assignedZweck = defaultZweck,
                        isCustomZweck = false,
                        matchedRuleKeyword = null
                    )
                } else {
                    item
                }
            }
        }
    }

    /**
     * Berechnet die Gesamtsumme aller aktuell angehakten Artikel (exakt gerundet auf 2 Nachkommastellen).
     */
    fun calculateSelectedTotal(items: List<SplitReceiptItemSelection>): Double {
        val sum = items
            .filter { it.isSelected }
            .fold(BigDecimal.ZERO) { acc, item ->
                acc.add(BigDecimal.valueOf(item.totalPrice))
            }
        return sum.setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    /**
     * Gruppiert alle angehakten Artikel nach ihrem Zweck und erzeugt pro Gruppe
     * die exakte Summe sowie die selektive Notiz (nur Artikel mit `includeInNote == true`;
     * falls kein Artikel der Gruppe für die Notiz aktiv ist, bleibt nur der Händlername oder "").
     */
    fun groupSelectedItemsByZweck(
        items: List<SplitReceiptItemSelection>,
        merchantName: String?
    ): List<SplitReceiptGroup> {
        val selected = items.filter { it.isSelected && it.assignedZweck.isNotBlank() }
        if (selected.isEmpty()) return emptyList()

        val cleanMerchant = merchantName?.trim()?.takeIf { it.isNotEmpty() }

        return selected
            .groupBy { it.assignedZweck }
            .mapNotNull { (zweckName, groupItems) ->
                val sum = groupItems.fold(BigDecimal.ZERO) { acc, item ->
                    acc.add(BigDecimal.valueOf(item.totalPrice))
                }.setScale(2, RoundingMode.HALF_UP).toDouble()

                if (abs(sum) < 0.005) return@mapNotNull null

                val noteItems = groupItems.filter { it.includeInNote }
                val note = when {
                    noteItems.isNotEmpty() && cleanMerchant != null ->
                        "$cleanMerchant: ${noteItems.joinToString(", ") { "${it.quantity}x ${it.name}" }}"
                    noteItems.isNotEmpty() ->
                        noteItems.joinToString(", ") { "${it.quantity}x ${it.name}" }
                    cleanMerchant != null ->
                        cleanMerchant
                    else -> ""
                }

                SplitReceiptGroup(
                    zweckName = zweckName,
                    totalAmount = sum,
                    formattedAmount = ReceiptParser.formatGermanAmount(sum),
                    items = groupItems,
                    generatedNote = note
                )
            }
    }

    /**
     * Wendet den echten Bon-Endbetrag (oder einen direkt bearbeiteten Gesamtbetrag) auf die
     * Zweck-Gruppen an – OHNE ein künstliches Ausgleichs-Item zu erzeugen:
     * - Bei einer einzelnen Gruppe erhält diese direkt `targetTotal`.
     * - Bei mehreren Zweck-Gruppen behalten abweichende Split-Gruppen (z. B. "Tiere") ihre exakte
     *   Artikelsumme und der Haupt-Zweck (`primaryZweck`) übernimmt die Restsumme, sodass die
     *   Gesamtsumme exakt `targetTotal` entspricht.
     */
    fun applyTotalOverride(
        groups: List<SplitReceiptGroup>,
        targetTotal: Double?,
        primaryZweck: String,
        fallbackMerchantName: String? = null
    ): List<SplitReceiptGroup> {
        if (targetTotal == null || abs(targetTotal) < 0.005) return groups
        val roundedTarget = BigDecimal.valueOf(targetTotal)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()

        if (groups.isEmpty()) {
            val cleanZweck = primaryZweck.trim()
            if (cleanZweck.isEmpty()) return emptyList()
            return listOf(
                SplitReceiptGroup(
                    zweckName = cleanZweck,
                    totalAmount = roundedTarget,
                    formattedAmount = ReceiptParser.formatGermanAmount(roundedTarget),
                    items = emptyList(),
                    generatedNote = fallbackMerchantName?.trim().orEmpty()
                )
            )
        }

        val currentSum = groups.fold(BigDecimal.ZERO) { acc, g ->
            acc.add(BigDecimal.valueOf(g.totalAmount))
        }.setScale(2, RoundingMode.HALF_UP).toDouble()

        if (abs(currentSum - roundedTarget) < 0.005) return groups

        if (groups.size == 1) {
            val only = groups[0]
            return listOf(
                only.copy(
                    totalAmount = roundedTarget,
                    formattedAmount = ReceiptParser.formatGermanAmount(roundedTarget)
                )
            )
        }

        val primaryIdx = groups.indexOfFirst { it.zweckName.equals(primaryZweck, ignoreCase = true) }
            .takeIf { it >= 0 }
            ?: groups.indices.maxByOrNull { groups[it].totalAmount }
            ?: 0

        val othersSum = groups.withIndex()
            .filter { it.index != primaryIdx }
            .fold(BigDecimal.ZERO) { acc, (_, g) -> acc.add(BigDecimal.valueOf(g.totalAmount)) }

        val adjustedPrimary = BigDecimal.valueOf(roundedTarget)
            .subtract(othersSum)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()

        if (adjustedPrimary > 0.005) {
            return groups.mapIndexed { idx, group ->
                if (idx == primaryIdx) {
                    group.copy(
                        totalAmount = adjustedPrimary,
                        formattedAmount = ReceiptParser.formatGermanAmount(adjustedPrimary)
                    )
                } else {
                    group
                }
            }
        }

        // Falls der manuell eingegebene Endbetrag kleiner als die Summe der anderen Gruppen ist:
        val cleanZweck = primaryZweck.trim().ifEmpty { groups[primaryIdx].zweckName }
        return listOf(
            groups[primaryIdx].copy(
                zweckName = cleanZweck,
                totalAmount = roundedTarget,
                formattedAmount = ReceiptParser.formatGermanAmount(roundedTarget)
            )
        )
    }

    /**
     * Erzeugt die schrittweise Prüf-Warteschlange (Queue) für das reguläre
     * Transaktion-hinzufügen-Formular aus allen aufgeteilten Zweck-Gruppen.
     */
    fun buildReviewQueue(
        groups: List<SplitReceiptGroup>,
        detectedDate: Date?
    ): ReceiptReviewQueueState {
        if (groups.isEmpty()) return ReceiptReviewQueueState()
        val entries = groups.map { group ->
            ReceiptQueueEntry(
                zweckName = group.zweckName,
                amountText = group.formattedAmount,
                detectedDate = detectedDate,
                noteText = group.generatedNote
            )
        }
        return ReceiptReviewQueueState(entries = entries, currentIndex = 0)
    }

    /**
     * Sammelt alle neuen Lern-Regeln aus ausgewählten Artikeln, bei denen
     * "Für zukünftige Bons merken" aktiviert ist.
     */
    fun collectRulesToRemember(items: List<SplitReceiptItemSelection>): List<ReceiptItemRuleEntity> {
        val map = linkedMapOf<String, ReceiptItemRuleEntity>()
        for (item in items) {
            if (!item.isSelected || !item.rememberRule || item.assignedZweck.isBlank()) continue
            val kw = extractRuleKeyword(item.name)
            if (kw.length >= 2) {
                map[kw] = ReceiptItemRuleEntity(keyword = kw, zweckName = item.assignedZweck)
            }
        }
        return map.values.toList()
    }
}
