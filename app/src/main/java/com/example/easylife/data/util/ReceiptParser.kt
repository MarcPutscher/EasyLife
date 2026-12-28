package com.example.easylife.data.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Einzelne erkannte Position auf einem Kassenbon inkl. Menge, Gesamtpreis dieser Zeile
 * sowie Kennzeichnung für Rabatt-/Pfandzeilen.
 */
data class ReceiptLineItem(
    val name: String,
    val quantity: Int = 1,
    val totalPrice: Double,
    val isDiscountOrDeposit: Boolean = false
)

data class ReceiptParseResult(
    val totalAmount: Double?,
    val formattedAmount: String?,
    val merchantName: String?,
    val detectedDate: Date?,
    val formattedDate: String?,
    val items: List<String>,
    val suggestedNote: String,
    val rawText: String,
    val lineItems: List<ReceiptLineItem> = emptyList()
)

/**
 * Isolierter, rein in Kotlin geschriebener Parser für deutsche Kassenbons
 * (z. B. REWE, EDEKA, LIDL, ALDI, dm, Rossmann, Kaufland, Tankstellen, Bäckereien).
 *
 * Extrahiert:
 * 1. Gesamtbetrag (priorisierte Schlüsselwörter + Fallback auf größten plausiblen Betrag
 *    unter Ausschluss von GEGEBEN / RÜCKGELD / MwSt-Einzelbeträgen)
 * 2. Strukturierte Einzelartikel (`lineItems`) inkl. erkannter Mengen (`2 x 1,49`, `2x`, `3 Stk`),
 *    Zeilenpreise sowie sauber erfasster Rabatt-/Pfandzeilen
 * 3. Händlernamen & kompakte Notiz
 * 4. Deutsches Datum (dd.MM.yyyy / dd.MM.yy / yyyy-MM-dd)
 */
object ReceiptParser {

    private data class KnownMerchant(val pattern: Regex, val displayName: String)

    private val knownMerchants = listOf(
        KnownMerchant(Regex("\\brewe\\b", RegexOption.IGNORE_CASE), "REWE"),
        KnownMerchant(Regex("\\bedeka\\b", RegexOption.IGNORE_CASE), "EDEKA"),
        KnownMerchant(Regex("\\blidl\\b", RegexOption.IGNORE_CASE), "LIDL"),
        KnownMerchant(Regex("\\baldi\\s*s[uü]d\\b", RegexOption.IGNORE_CASE), "ALDI SÜD"),
        KnownMerchant(Regex("\\baldi\\s*nord\\b", RegexOption.IGNORE_CASE), "ALDI NORD"),
        KnownMerchant(Regex("\\baldi\\b", RegexOption.IGNORE_CASE), "ALDI"),
        KnownMerchant(Regex("\\bdm[-\\s]*drogerie(?:\\s*markt)?\\b", RegexOption.IGNORE_CASE), "dm-drogerie markt"),
        KnownMerchant(Regex("^dm\\s+markt$|^dm$", RegexOption.IGNORE_CASE), "dm-drogerie markt"),
        KnownMerchant(Regex("\\brossmann\\b", RegexOption.IGNORE_CASE), "Rossmann"),
        KnownMerchant(Regex("\\bkaufland\\b", RegexOption.IGNORE_CASE), "Kaufland"),
        KnownMerchant(Regex("\\bnetto\\b", RegexOption.IGNORE_CASE), "Netto"),
        KnownMerchant(Regex("\\bpenny\\b", RegexOption.IGNORE_CASE), "PENNY"),
        KnownMerchant(Regex("\\bnorma\\b", RegexOption.IGNORE_CASE), "NORMA"),
        KnownMerchant(Regex("\\bglobus\\b", RegexOption.IGNORE_CASE), "Globus"),
        KnownMerchant(Regex("\\btegut\\b", RegexOption.IGNORE_CASE), "tegut"),
        KnownMerchant(Regex("\\balnatura\\b", RegexOption.IGNORE_CASE), "Alnatura"),
        KnownMerchant(Regex("\\bfamila\\b", RegexOption.IGNORE_CASE), "famila"),
        KnownMerchant(Regex("\\bm[uü]ller\\b", RegexOption.IGNORE_CASE), "Müller"),
        KnownMerchant(Regex("\\bikea\\b", RegexOption.IGNORE_CASE), "IKEA"),
        KnownMerchant(Regex("\\bobi\\b", RegexOption.IGNORE_CASE), "OBI"),
        KnownMerchant(Regex("\\bbauhaus\\b", RegexOption.IGNORE_CASE), "BAUHAUS"),
        KnownMerchant(Regex("\\bhornbach\\b", RegexOption.IGNORE_CASE), "HORNBACH"),
        KnownMerchant(Regex("\\btoom\\b", RegexOption.IGNORE_CASE), "toom"),
        KnownMerchant(Regex("\\bhagebau(?:markt)?\\b", RegexOption.IGNORE_CASE), "hagebaumarkt"),
        KnownMerchant(Regex("\\bmedia\\s*markt\\b", RegexOption.IGNORE_CASE), "MediaMarkt"),
        KnownMerchant(Regex("\\bsaturn\\b", RegexOption.IGNORE_CASE), "SATURN"),
        KnownMerchant(Regex("\\bdecathlon\\b", RegexOption.IGNORE_CASE), "Decathlon"),
        KnownMerchant(Regex("\\bdeichmann\\b", RegexOption.IGNORE_CASE), "Deichmann"),
        KnownMerchant(Regex("\\baction\\b", RegexOption.IGNORE_CASE), "Action"),
        KnownMerchant(Regex("\\baral\\b", RegexOption.IGNORE_CASE), "Aral"),
        KnownMerchant(Regex("\\bshell\\b", RegexOption.IGNORE_CASE), "Shell"),
        KnownMerchant(Regex("\\btotalenergies\\b", RegexOption.IGNORE_CASE), "TotalEnergies"),
        KnownMerchant(Regex("\\bjet\\s+tankstelle\\b|\\bjet\\b", RegexOption.IGNORE_CASE), "JET"),
        KnownMerchant(Regex("\\besso\\b", RegexOption.IGNORE_CASE), "Esso"),
        KnownMerchant(Regex("\\bhem\\s+tankstelle\\b|\\bhem\\b", RegexOption.IGNORE_CASE), "HEM"),
        KnownMerchant(Regex("\\bav[i1]a\\b", RegexOption.IGNORE_CASE), "AVIA"),
        KnownMerchant(Regex("\\bomv\\b", RegexOption.IGNORE_CASE), "OMV"),
        KnownMerchant(Regex("\\borlen\\b", RegexOption.IGNORE_CASE), "ORLEN"),
        KnownMerchant(Regex("\\bstar\\s+tankstelle\\b", RegexOption.IGNORE_CASE), "star Tankstelle"),
        KnownMerchant(Regex("\\bmcdonald'?s\\b", RegexOption.IGNORE_CASE), "McDonald's"),
        KnownMerchant(Regex("\\bburger\\s*king\\b", RegexOption.IGNORE_CASE), "Burger King"),
        KnownMerchant(Regex("\\bbackwerk\\b", RegexOption.IGNORE_CASE), "BackWerk"),
        KnownMerchant(Regex("\\bkamps\\b", RegexOption.IGNORE_CASE), "Kamps"),
        KnownMerchant(Regex("\\bapotheke\\b", RegexOption.IGNORE_CASE), "Apotheke"),
        KnownMerchant(Regex("\\bb[aä]ckerei\\b", RegexOption.IGNORE_CASE), "Bäckerei")
    )

    // Zeilen, die bei Fallback / Zahlungsart ignoriert werden müssen
    private val ignoredAmountLineRegex = Regex(
        "\\b(r[uü]ckgeld|rueckgeld|wechselgeld|restgeld|gegeben|erhalten|mwst|ust|mehrwertsteuer|umsatzsteuer|steuer|netto|brutto|rabatt|ersparnis|gespart|payback|punkte|treuepunkte|guthaben|iban|bic|ust-?id|steuernr|st\\.?-?nr|tse|kassen-?nr|bon-?nr|beleg-?nr|transaktion|telefon|tel\\.?|fax|www\\.)\\b",
        RegexOption.IGNORE_CASE
    )

    // Harte Ausschlüsse selbst dann, wenn ein Summenwort vorkommt (z. B. "Steuersumme", "Rückgeld Betrag")
    private val hardTotalExclusionRegex = Regex(
        "\\b(r[uü]ckgeld|rueckgeld|wechselgeld|restgeld|gegeben|erhalten|netto|rabatt|ersparnis|gespart|pfand|payback|punkte|treuepunkte|guthaben|mwst-?betrag|steuerbetrag|steuersumme|ust-?betrag)\\b",
        RegexOption.IGNORE_CASE
    )

    // Höchste Priorität: Expliziter Endbetrag
    private val tier1StrongTotalRegex = Regex(
        "\\b(zu\\s*zahlen|zuzahlen|endsumme|gesamtbetrag|gesamtsumme|rechnungsbetrag|endbetrag|gesamt\\s*eur|summe\\s*eur|total\\s*eur)\\b",
        RegexOption.IGNORE_CASE
    )

    // Zweithöchste Priorität: Klassische Summen-Schlüsselwörter
    private val tier1GeneralTotalRegex = Regex(
        "\\b(summe|gesamt|total|betrag)\\b",
        RegexOption.IGNORE_CASE
    )

    // Dritte Priorität: Zahlungsart-Zeilen (Karte / Bar – aber ohne "gegeben" / "rückgeld")
    private val tier2PaymentTotalRegex = Regex(
        "\\b(ec-?karte|girocard|kartenzahlung|karte|kreditkarte|visa|mastercard|maestro|debit|kontaktlos|barzahlung|bar)\\b",
        RegexOption.IGNORE_CASE
    )

    // Vierte Priorität: Zwischensumme (nur falls keine Endsumme erkannt)
    private val tier3SubtotalRegex = Regex(
        "\\b(zwischensumme|subtotal)\\b",
        RegexOption.IGNORE_CASE
    )

    // Erkennt deutsche/europäische Geldbeträge wie 34,89 | 1.234,56 | 12.49 | 34, 89
    private val currencyAmountRegex = Regex(
        "(?<![\\d.,])([0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+,\\s?[0-9]{2}|[0-9]+\\.[0-9]{2})(?![\\d.,%])"
    )

    // Preis am Ende einer Artikelzeile (erfasst optionales Minus, Tausenderpunkte, EUR/€ und Steuerklasse A/B/1/2)
    private val trailingItemPriceRegex = Regex(
        "\\s+(?:EUR|€)?\\s*(-?(?:[0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+[.,]\\s?[0-9]{2}))\\s*(?:EUR|€)?\\s*(?:[A-Z0-9*#]{1,2})?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Erkennt reine Mengen-Rechenzeilen wie "2 x 1,49   2,98 A" oder "3 Stk x 0,79" oder "2 x 1,49"
    private val qtyMultLineWithOptionalTotalRegex = Regex(
        "^\\s*(\\d{1,3})\\s*(?:stk\\.?|st\\.?|x|\\*)\\s*(?:x|\\*)?\\s*(?:EUR|€)?\\s*([0-9]+[.,]\\s?[0-9]{2})(?:\\s+(?:EUR|€)?\\s*(-?[0-9]+[.,]\\s?[0-9]{2})\\s*(?:EUR|€)?\\s*(?:[A-Z0-9*#]{1,2})?)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Führende Menge am Zeilenanfang: "2x Vollmilch", "2 x Vollmilch", "3 Stk Brötchen"
    private val leadingQuantityRegex = Regex(
        "^\\s*(\\d{1,3})\\s*(?:x|\\*|stk\\.?|st\\.?)\\s+",
        RegexOption.IGNORE_CASE
    )

    // Eingebettete Mengen-Multiplikation am Ende des Artikelnamens: "Vollmilch 2 x 1,49"
    private val inlineQuantityMultRegex = Regex(
        "\\s+(\\d{1,3})\\s*(?:stk\\.?|st\\.?)?\\s*[x*]\\s*[0-9]+[.,]\\s?[0-9]{2}\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Nachgestellte Stückzahl im Artikelnamen: "Brötchen 3 Stk" oder "Brötchen 3x"
    private val trailingQuantityUnitRegex = Regex(
        "\\s+(\\d{1,3})\\s*(?:stk\\.?|st\\.?|x)\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Erkennt Gewichts-/Mengenzeilen wie "0,500 kg x 3,98" oder "1,50 L x 1,77"
    private val unitOrCalcLineRegex = Regex(
        "\\b([0-9]+[.,][0-9]+\\s*(kg|g|mg|l|ml|cl|stk|st\\.?|x)|[0-9]+\\s*[x*]\\s*[0-9]+[.,][0-9]{2})\\b",
        RegexOption.IGNORE_CASE
    )

    // Datumsmuster (dd.MM.yyyy, dd.MM.yy, dd/MM/yyyy, yyyy-MM-dd)
    private val germanDateRegex = Regex("(?<!\\d)(\\d{1,2})[./](\\d{1,2})[./](\\d{2,4})(?!\\d)")
    private val isoDateRegex = Regex("(?<!\\d)(20\\d{2})-(\\d{2})-(\\d{2})(?!\\d)")
    private val nonReceiptDateLineRegex = Regex(
        "\\b(g[uü]ltig\\s*bis|mhd|haltbar|ablauf|verfall|geb\\.?|karte\\s*g[uü]ltig)\\b",
        RegexOption.IGNORE_CASE
    )

    private val headerSkipForMerchantRegex = Regex(
        "^(kassenbon|quittung|beleg|rechnung|kundenbeleg|h[aä]ndlerbeleg|willkommen|herzlich\\s+willkommen|vielen\\s+dank|datum|zeit|filiale|markt|tel\\.?|telefon|www\\.|http|ust|steuernr|iban|eur|preis|artikel|\\*+|-+|=+)$",
        RegexOption.IGNORE_CASE
    )

    private val addressOrPlzRegex = Regex(
        "\\b\\d{5}\\b|\\b(str\\.?|stra[sß]e|weg|platz|allee|gasse|chaussee|damm|ring)\\s*\\d",
        RegexOption.IGNORE_CASE
    )

    private val footerBoundaryRegex = Regex(
        "(\\b(summe|gesamt|zu\\s*zahlen|zuzahlen|endsumme|zwischensumme|subtotal|mwst|ust|mehrwertsteuer|gegeben|r[uü]ckgeld|wechselgeld|ec-?karte|girocard|kartenzahlung|barzahlung|bar\\s+eur|bar\\s+[0-9]|beleg-?nr|tse|vielen\\s+dank|pos\\s+summe)\\b|^\\s*total\\b|\\btotal\\s*(eur|€|[0-9]))",
        RegexOption.IGNORE_CASE
    )

    private val ignoredItemNameRegex = Regex(
        "\\b(summe|gesamt|zwischensumme|zu\\s*zahlen|total|betrag|mwst|ust|netto|brutto|steuer|gegeben|r[uü]ckgeld|wechselgeld|bar|karte|ec-?karte|girocard|visa|mastercard|punkte|payback|artikel|menge|preis|datum|uhrzeit|filiale|kasse|kassen-?id|kassen-?nr|bediener|bon|beleg|tse|uid|iban|bic|tel|eur|euro|vielen\\s+dank)\\b",
        RegexOption.IGNORE_CASE
    )

    private val discountOrDepositRegex = Regex(
        "\\b(pfand|einwegpfand|mehrwegpfand|leergut|rabatt|aktion|aktionsrabatt|coupon|gutschein|nachlass|preisnachlass|ersparnis|sofortrabatt)\\b",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawText: String): ReceiptParseResult {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim().replace(Regex("\\s{2,}"), " ") }
            .filter { it.isNotBlank() }

        val totalAmount = extractTotalAmount(lines)
        val formattedAmount = totalAmount?.let { formatGermanAmount(it) }
        val merchantName = extractMerchantName(lines)
        val detectedDate = extractDate(lines)
        val formattedDate = detectedDate?.let {
            SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN).format(it)
        }
        val lineItems = extractLineItems(lines, merchantName)
        val compactItemNames = lineItems
            .filter { !it.isDiscountOrDeposit && it.totalPrice > 0.0 }
            .map { it.name }
            .distinctBy { it.lowercase(Locale.GERMAN) }
            .take(5)
        val suggestedNote = buildSuggestedNote(merchantName, compactItemNames)

        return ReceiptParseResult(
            totalAmount = totalAmount,
            formattedAmount = formattedAmount,
            merchantName = merchantName,
            detectedDate = detectedDate,
            formattedDate = formattedDate,
            items = compactItemNames,
            suggestedNote = suggestedNote,
            rawText = rawText,
            lineItems = lineItems
        )
    }

    fun formatGermanAmount(amount: Double): String {
        val rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toDouble()
        return String.format(Locale.GERMAN, "%.2f", kotlin.math.abs(rounded))
    }

    fun formatSignedGermanAmount(amount: Double): String {
        val rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toDouble()
        return String.format(Locale.GERMAN, "%.2f", rounded)
    }

    private fun extractTotalAmount(lines: List<String>): Double? {
        data class Candidate(val amount: Double, val priority: Int, val lineIndex: Int)

        val candidates = mutableListOf<Candidate>()

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase(Locale.GERMAN)

            // "BAR GEGEBEN" / "RÜCKGELD" / "MWST-Tabellen" sauber trennen
            val isExplicitExcluded = ignoredAmountLineRegex.containsMatchIn(line)
            val isHardTotalExcluded = hardTotalExclusionRegex.containsMatchIn(line)
            val isStrongTotal = tier1StrongTotalRegex.containsMatchIn(line)
            val isGeneralTotal = tier1GeneralTotalRegex.containsMatchIn(line) &&
                !lower.contains("steuer") &&
                !lower.contains("netto") &&
                !lower.contains("rabatt") &&
                !lower.contains("pfand") &&
                !lower.contains("zwischensumme")
            val isPaymentLine = tier2PaymentTotalRegex.containsMatchIn(line) &&
                !lower.contains("gegeben") &&
                !lower.contains("rückgeld") &&
                !lower.contains("rueckgeld") &&
                !lower.contains("wechselgeld")
            val isSubtotal = tier3SubtotalRegex.containsMatchIn(line)

            val priority = when {
                isStrongTotal && !isHardTotalExcluded -> 400
                isGeneralTotal && !isHardTotalExcluded -> 300
                isPaymentLine && !isExplicitExcluded -> 200
                isSubtotal && !isHardTotalExcluded -> 100
                else -> 0
            }

            if (priority > 0) {
                val sameLineAmounts = extractAmountsFromLine(line)
                if (sameLineAmounts.isNotEmpty()) {
                    candidates.add(Candidate(sameLineAmounts.last(), priority, i))
                } else if (i + 1 < lines.size) {
                    val nextLine = lines[i + 1]
                    if (!ignoredAmountLineRegex.containsMatchIn(nextLine)) {
                        val nextAmounts = extractAmountsFromLine(nextLine)
                        if (nextAmounts.size == 1 || (nextAmounts.isNotEmpty() && isStandaloneAmountLine(nextLine))) {
                            candidates.add(Candidate(nextAmounts.last(), priority - 10, i + 1))
                        }
                    }
                }
            }
        }

        if (candidates.isNotEmpty()) {
            // Höchste Priorität gewinnt; bei gleicher Priorität zählt die spätere Zeile (Endsumme steht unten)
            val best = candidates.maxWithOrNull(
                compareBy<Candidate> { it.priority }.thenBy { it.lineIndex }
            )
            if (best != null) return best.amount
        }

        // Fallback: größter plausibler Geldbetrag unter Ausschluss von GEGEBEN / RÜCKGELD / MwSt
        var fallbackMax: Double? = null
        for (line in lines) {
            if (ignoredAmountLineRegex.containsMatchIn(line)) continue
            if (line.contains('%')) continue
            if (unitOrCalcLineRegex.containsMatchIn(line) && !line.contains("€") && !line.contains("EUR", ignoreCase = true)) {
                val amounts = extractAmountsFromLine(line)
                val last = amounts.lastOrNull()
                if (last != null && last in 0.01..50_000.0) {
                    if (fallbackMax == null || last > fallbackMax) fallbackMax = last
                }
                continue
            }
            val amounts = extractAmountsFromLine(line)
            for (amount in amounts) {
                if (amount in 0.01..50_000.0) {
                    if (fallbackMax == null || amount > fallbackMax) {
                        fallbackMax = amount
                    }
                }
            }
        }

        return fallbackMax
    }

    private fun isStandaloneAmountLine(line: String): Boolean {
        val cleaned = line
            .replace("EUR", "", ignoreCase = true)
            .replace("€", "")
            .replace("*", "")
            .replace("=", "")
            .trim()
        return currencyAmountRegex.matches(cleaned)
    }

    private fun extractAmountsFromLine(line: String): List<Double> {
        val sanitized = line
            .replace(germanDateRegex, " ")
            .replace(isoDateRegex, " ")
            .replace(Regex("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b"), " ")
            .replace(Regex("\\b\\d+(?:[.,]\\d+)?\\s*%"), " ")
            .replace(Regex("\\b\\d+(?:[.,]\\d+)?\\s*(?:kg|g|mg|l|ml|cl)\\b", RegexOption.IGNORE_CASE), " ")

        val result = mutableListOf<Double>()
        for (match in currencyAmountRegex.findAll(sanitized)) {
            val raw = match.groupValues[1].replace(" ", "")
            val parsed = parseFlexibleAmount(raw)
            if (parsed != null && parsed in 0.01..50_000.0) {
                result.add(parsed)
            }
        }
        return result
    }

    internal fun parseFlexibleAmount(raw: String): Double? {
        return try {
            val trimmed = raw.trim().replace(" ", "")
            val isNegative = trimmed.startsWith("-")
            val unsigned = trimmed.removePrefix("-").removePrefix("+")
            val normalized = when {
                unsigned.contains('.') && unsigned.contains(',') -> unsigned.replace(".", "").replace(',', '.')
                unsigned.contains(',') -> unsigned.replace(',', '.')
                else -> unsigned
            }
            val value = normalized.toDoubleOrNull() ?: return null
            val rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
            if (isNegative) -rounded else rounded
        } catch (_: Exception) {
            null
        }
    }

    private fun extractMerchantName(lines: List<String>): String? {
        val headerWindow = lines.take(7)

        for (line in headerWindow) {
            for (merchant in knownMerchants) {
                if (merchant.pattern.containsMatchIn(line)) {
                    return merchant.displayName
                }
            }
        }

        for (line in lines.take(4)) {
            val cleaned = line.trim('*', '-', '=', '_', ' ', ':')
            if (cleaned.length < 3 || cleaned.length > 42) continue
            val letterCount = cleaned.count { it.isLetter() }
            if (letterCount < 3) continue
            if (headerSkipForMerchantRegex.matches(cleaned)) continue
            if (addressOrPlzRegex.containsMatchIn(cleaned)) continue
            if (germanDateRegex.containsMatchIn(cleaned) || isoDateRegex.containsMatchIn(cleaned)) continue
            if (currencyAmountRegex.containsMatchIn(cleaned)) continue
            return cleaned
        }

        return null
    }

    private fun extractDate(lines: List<String>): Date? {
        data class DateCandidate(val date: Date, val priority: Int)

        val candidates = mutableListOf<DateCandidate>()

        for (line in lines) {
            if (nonReceiptDateLineRegex.containsMatchIn(line)) continue
            val hasDateLabel = Regex("\\b(datum|dat\\.?|zeit|uhr|beleg)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(line)

            for (match in germanDateRegex.findAll(line)) {
                val day = match.groupValues[1].toIntOrNull() ?: continue
                val month = match.groupValues[2].toIntOrNull() ?: continue
                val rawYear = match.groupValues[3].toIntOrNull() ?: continue
                val year = if (rawYear < 100) 2000 + rawYear else rawYear
                val date = buildValidDate(year, month, day) ?: continue
                val priority = (if (hasDateLabel) 20 else 10) + (if (match.groupValues[3].length == 4) 5 else 0)
                candidates.add(DateCandidate(date, priority))
            }

            for (match in isoDateRegex.findAll(line)) {
                val year = match.groupValues[1].toIntOrNull() ?: continue
                val month = match.groupValues[2].toIntOrNull() ?: continue
                val day = match.groupValues[3].toIntOrNull() ?: continue
                val date = buildValidDate(year, month, day) ?: continue
                val priority = if (hasDateLabel) 18 else 12
                candidates.add(DateCandidate(date, priority))
            }
        }

        return candidates.maxByOrNull { it.priority }?.date
    }

    private fun buildValidDate(year: Int, month: Int, day: Int): Date? {
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return try {
            cal.time
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extrahiert alle einzelnen Artikel-, Rabatt- und Pfandzeilen inkl. Mengen (`2 x 1,49`, `2x`, `3 Stk`)
     * und Zeilenpreisen vor dem Summen-/Steuer-Footer.
     */
    private fun extractLineItems(lines: List<String>, merchantName: String?): List<ReceiptLineItem> {
        val result = mutableListOf<ReceiptLineItem>()
        var pendingNameOnly: String? = null

        for (i in lines.indices) {
            val line = lines[i]

            // Sobald der Summen-/Steuer-/Zahlungs-Footer beginnt, abbrechen
            if (i >= 2 && footerBoundaryRegex.containsMatchIn(line)) {
                break
            }

            // Adresszeilen, Datum/Uhrzeit überspringen
            if (addressOrPlzRegex.containsMatchIn(line)) {
                pendingNameOnly = null
                continue
            }
            if (germanDateRegex.containsMatchIn(line) || isoDateRegex.containsMatchIn(line)) {
                pendingNameOnly = null
                continue
            }

            // Fall 1: Reine Mengen-Multiplikationszeile ("2 x 1,49   2,98 A" oder "2 x 1,49")
            val qtyMultMatch = qtyMultLineWithOptionalTotalRegex.matchEntire(line)
            if (qtyMultMatch != null) {
                val qty = qtyMultMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
                val unitPrice = parseFlexibleAmount(qtyMultMatch.groupValues[2])
                val explicitTotal = qtyMultMatch.groupValues[3].takeIf { it.isNotBlank() }?.let { parseFlexibleAmount(it) }

                val computedTotal = explicitTotal ?: unitPrice?.let {
                    BigDecimal.valueOf(it).multiply(BigDecimal.valueOf(qty.toLong()))
                        .setScale(2, RoundingMode.HALF_UP).toDouble()
                }

                if (pendingNameOnly != null && computedTotal != null) {
                    val isDiscOrDep = discountOrDepositRegex.containsMatchIn(pendingNameOnly) || computedTotal < 0.0
                    result.add(
                        ReceiptLineItem(
                            name = pendingNameOnly,
                            quantity = qty,
                            totalPrice = computedTotal,
                            isDiscountOrDeposit = isDiscOrDep
                        )
                    )
                    pendingNameOnly = null
                } else if (result.isNotEmpty() && explicitTotal == null) {
                    // Manche Kassenbons (REWE/Kaufland) drucken erst "Vollmilch  2,98 A" und darunter "2 x 1,49"
                    val last = result.last()
                    if (last.quantity == 1) {
                        result[result.lastIndex] = last.copy(quantity = qty)
                    }
                }
                continue
            }

            // Gewichts-Unterzeilen ohne Produktnamen überspringen (z. B. "0,500 kg x 3,98")
            if (unitOrCalcLineRegex.containsMatchIn(line) && line.count { it.isLetter() } < 4) {
                continue
            }

            // Fall 2: Standardzeile mit Preis am Ende (Artikel, Pfand oder Rabatt)
            val priceMatch = trailingItemPriceRegex.find(line)
            if (priceMatch != null) {
                val parsedPrice = parseFlexibleAmount(priceMatch.groupValues[1])
                if (parsedPrice == null || kotlin.math.abs(parsedPrice) < 0.01 || kotlin.math.abs(parsedPrice) > 50_000.0) {
                    pendingNameOnly = null
                    continue
                }

                var rawName = line.substring(0, priceMatch.range.first).trim()
                var qty = 1

                // Führende Menge ("2x Vollmilch", "2 x Vollmilch", "3 Stk Brötchen")
                val leadMatch = leadingQuantityRegex.find(rawName)
                if (leadMatch != null) {
                    qty = leadMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
                    rawName = rawName.removeRange(leadMatch.range).trim()
                }

                // Eingebettete Multiplikation ("Vollmilch 2 x 1,49")
                val inlineMult = inlineQuantityMultRegex.find(rawName)
                if (inlineMult != null) {
                    qty = inlineMult.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: qty
                    rawName = rawName.removeRange(inlineMult.range).trim()
                }

                // Nachgestellte Stückzahl ("Brötchen 3 Stk" / "Brötchen 3x")
                val trailQty = trailingQuantityUnitRegex.find(rawName)
                if (trailQty != null) {
                    qty = trailQty.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: qty
                    rawName = rawName.removeRange(trailQty.range).trim()
                }

                val cleanName = rawName
                    .replace(Regex("\\s+EUR$", RegexOption.IGNORE_CASE), "")
                    .trim(' ', '-', '*', ':', '.')

                val isValidName = cleanName.length >= 2 &&
                    cleanName.count { it.isLetter() } >= 2 &&
                    !ignoredItemNameRegex.containsMatchIn(cleanName) &&
                    !(merchantName != null && cleanName.equals(merchantName, ignoreCase = true))

                if (isValidName) {
                    val compactName = if (cleanName.length > 34) cleanName.take(34).trimEnd() else cleanName
                    val isDiscOrDep = discountOrDepositRegex.containsMatchIn(compactName) || parsedPrice < 0.0
                    result.add(
                        ReceiptLineItem(
                            name = compactName,
                            quantity = qty,
                            totalPrice = parsedPrice,
                            isDiscountOrDeposit = isDiscOrDep
                        )
                    )
                }
                pendingNameOnly = null
                continue
            }

            // Fall 3: Artikelname steht auf eigener Zeile vor "2 x 1,49   2,98 A"
            val candidateName = line.trim(' ', '-', '*', ':', '.')
            val looksLikeStandaloneProduct = i >= 1 &&
                candidateName.length in 3..38 &&
                candidateName.count { it.isLetter() } >= 3 &&
                !headerSkipForMerchantRegex.matches(candidateName) &&
                !ignoredItemNameRegex.containsMatchIn(candidateName) &&
                !(merchantName != null && candidateName.equals(merchantName, ignoreCase = true)) &&
                !knownMerchants.any { it.pattern.containsMatchIn(candidateName) }

            pendingNameOnly = if (looksLikeStandaloneProduct) candidateName else null
        }

        return result
    }

    private fun buildSuggestedNote(merchantName: String?, items: List<String>): String {
        return when {
            !merchantName.isNullOrBlank() && items.isNotEmpty() ->
                "Einkauf bei $merchantName: ${items.joinToString(", ")}"
            !merchantName.isNullOrBlank() ->
                "Einkauf bei $merchantName"
            items.isNotEmpty() ->
                items.joinToString(", ")
            else -> ""
        }
    }
}
