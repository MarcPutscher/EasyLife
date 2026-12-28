package com.example.easylife.data.util

import com.example.easylife.data.entity.ReceiptItemRuleEntity
import java.math.BigDecimal
import java.math.RoundingMode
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
    val assignedZweck: String,
    val isCustomZweck: Boolean = false,
    val rememberRule: Boolean = false,
    val matchedRuleKeyword: String? = null,
    val isDiscountOrDeposit: Boolean = false
)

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
 * Reine, isoliert testbare Geschäftslogik für den Split-Kassenzettel-Scanner:
 * - Normalisierung von Artikel-Schlüsselwörtern für Lern-Regeln
 * - Automatisches Matchen gespeicherter Regeln (`ReceiptItemRuleEntity`, z. B. "katzenstreu" -> "Tiere")
 * - Gruppierung ausgewählter Artikel nach Zweck inkl. exakter BigDecimal-Summenbildung
 * - Generierung sauberer Notizen inkl. Händler & Mengen (z. B. "REWE: 2x Vollmilch, 1x Brot")
 */
object SplitReceiptCalculator {

    private val trailingUnitSuffixRegex = Regex(
        "\\s+\\d+(?:[.,]\\d+)?\\s*(?:kg|g|mg|l|ml|cl|stk\\.?|st\\.?|%|er)\\b.*$",
        RegexOption.IGNORE_CASE
    )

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
     * Sucht die beste gespeicherte Lern-Regel für einen Artikelnamen:
     * 1. Exakter Treffer auf normalisiertem Namen
     * 2. Längstes enthaltenes Regel-Schlüsselwort (z. B. Regel "katzenstreu" matcht "Bio Katzenstreu 10L")
     */
    fun findMatchingRule(
        itemName: String,
        rules: List<ReceiptItemRuleEntity>
    ): ReceiptItemRuleEntity? {
        if (rules.isEmpty() || itemName.isBlank()) return null
        val fullLower = itemName.trim().lowercase(Locale.GERMAN).replace(Regex("\\s+"), " ")
        val coreLower = extractRuleKeyword(itemName)

        // 1. Exakter Treffer
        val exact = rules.firstOrNull { rule ->
            val kw = rule.keyword.trim().lowercase(Locale.GERMAN)
            kw.isNotEmpty() && (kw == fullLower || kw == coreLower)
        }
        if (exact != null) return exact

        // 2. Teilstring-Treffer (längstes Schlüsselwort gewinnt)
        return rules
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
        availableZweckNames: List<String> = emptyList()
    ): List<SplitReceiptItemSelection> {
        val availableMap = availableZweckNames.associateBy { it.lowercase(Locale.GERMAN) }

        return lineItems.mapIndexed { index, item ->
            val matchedRule = findMatchingRule(item.name, rules)
            val resolvedRuleZweck = matchedRule?.zweckName?.let { ruleZweck ->
                if (availableMap.isEmpty()) {
                    ruleZweck
                } else {
                    availableMap[ruleZweck.lowercase(Locale.GERMAN)]
                }
            }

            val assignedZweck = resolvedRuleZweck ?: defaultZweck
            val differsFromDefault = !assignedZweck.equals(defaultZweck, ignoreCase = true)

            SplitReceiptItemSelection(
                id = index,
                name = item.name,
                quantity = item.quantity.coerceAtLeast(1),
                totalPrice = item.totalPrice,
                isSelected = true,
                assignedZweck = assignedZweck,
                isCustomZweck = differsFromDefault,
                rememberRule = false, // Bereits gemerkt bzw. noch nicht manuell geändert
                matchedRuleKeyword = if (resolvedRuleZweck != null) matchedRule?.keyword else null,
                isDiscountOrDeposit = item.isDiscountOrDeposit
            )
        }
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
     * die exakte Summe sowie eine sauber formatierte Notiz (z. B. "REWE: 2x Vollmilch, 1x Brot").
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

                val formattedItems = groupItems.joinToString(", ") { item ->
                    "${item.quantity}x ${item.name}"
                }
                val note = if (cleanMerchant != null) {
                    "$cleanMerchant: $formattedItems"
                } else {
                    formattedItems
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
