package com.example.easylife

import com.example.easylife.data.util.OcrLineBox
import com.example.easylife.data.util.ReceiptParser
import com.example.easylife.data.util.ReceiptScannerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.abs

/**
 * Laptop-schonender & CI-kompatibler JVM-Benchmark für echte Bild-OCR-Bounding-Boxes
 * aus dem deutschen Teil von `albertobarnabo/synthetic-receipts-ocr` (`clean` + `photo-degraded`).
 *
 * Testet die gesamte reine Kotlin-Pipeline ohne Emulator:
 *   1. `ReceiptScannerHelper.findCleanWhitespaceSplitYFromDarkCounts(...)`
 *   2. `ReceiptScannerHelper.reconstructLinesFromBoxes(...)`
 *   3. `ReceiptParser.parse(...)`
 */
class ReceiptImageBoxesBenchmarkUnitTest {

    private data class ExpectedItem(
        val name: String,
        val qty: Int,
        val total: Double
    )

    private data class ReceiptBoxFixture(
        val id: String,
        val sourceId: String,
        val variant: String,
        val degradations: String,
        val expectedMerchant: String?,
        val expectedTotal: Double?,
        val expectedDate: String?,
        val expectedItems: List<ExpectedItem>,
        val boxes: List<OcrLineBox>
    )

    private data class FailureCase(
        val id: String,
        val variant: String,
        val degradations: String,
        val reasons: List<String>,
        val reconstructedLines: String
    )

    @Test
    fun findCleanWhitespaceSplitYFromDarkCounts_picksPureWhitespaceRowClosestToTarget() {
        // Zeilen 100..200: Textzeilen überall außer reiner Weißzeile bei y = 148 und y = 165
        val chosen = ReceiptScannerHelper.findCleanWhitespaceSplitYFromDarkCounts(
            minY = 100,
            maxY = 200,
            targetY = 150
        ) { y ->
            when (y) {
                148 -> 0
                165 -> 0
                150 -> 42
                else -> 35
            }
        }
        assertEquals(148, chosen)

        // Wenn keine reine Weißzeile existiert, gewinnt die Zeile mit minimalen dunklen Pixeln
        val fallback = ReceiptScannerHelper.findCleanWhitespaceSplitYFromDarkCounts(
            minY = 200,
            maxY = 220,
            targetY = 210
        ) { y ->
            when (y) {
                207 -> 3
                213 -> 3
                215 -> 2
                else -> 25
            }
        }
        assertEquals(215, fallback)
    }

    @Test
    fun imageBoxesBenchmark_germanReceiptsCleanAndPhotoDegraded() {
        val fixtures = loadFixtures()
        assertTrue(
            "Keine JSON-Fixtures unter receipt_image_boxes/ gefunden. Bitte scripts/extract_receipt_boxes.py ausführen.",
            fixtures.isNotEmpty()
        )

        var totalChecked = 0
        var totalExact = 0
        var merchantChecked = 0
        var merchantExact = 0
        var dateChecked = 0
        var dateExact = 0
        var itemsChecked = 0
        var itemsCountMatched = 0

        var cleanCount = 0
        var cleanTotalOk = 0
        var cleanMerchantOk = 0
        var cleanDateOk = 0
        var cleanItemsOk = 0

        var photoCount = 0
        var photoTotalOk = 0
        var photoMerchantOk = 0
        var photoDateOk = 0
        var photoItemsOk = 0

        val failures = mutableListOf<FailureCase>()
        val itemCountMismatches = mutableListOf<FailureCase>()

        for (fixture in fixtures) {
            val reconstructed = ReceiptScannerHelper.reconstructLinesFromBoxes(fixture.boxes)
            val parsed = ReceiptParser.parse(reconstructed)
            val caseReasons = mutableListOf<String>()

            val isClean = fixture.variant == "clean"
            if (isClean) cleanCount++ else photoCount++

            if (fixture.expectedTotal != null) {
                totalChecked++
                val ok = parsed.totalAmount != null && abs(parsed.totalAmount - fixture.expectedTotal) <= 0.015
                if (ok) {
                    totalExact++
                    if (isClean) cleanTotalOk++ else photoTotalOk++
                } else {
                    caseReasons.add(
                        "Total erwartet=${formatEuro(fixture.expectedTotal)}, erkannt=${parsed.totalAmount?.let { formatEuro(it) } ?: "null"}"
                    )
                }
            }

            if (!fixture.expectedMerchant.isNullOrBlank()) {
                merchantChecked++
                val ok = merchantsMatch(fixture.expectedMerchant, parsed.merchantName)
                if (ok) {
                    merchantExact++
                    if (isClean) cleanMerchantOk++ else photoMerchantOk++
                } else {
                    caseReasons.add(
                        "Händler erwartet='${fixture.expectedMerchant}', erkannt='${parsed.merchantName ?: "null"}'"
                    )
                }
            }

            if (!fixture.expectedDate.isNullOrBlank()) {
                dateChecked++
                val ok = parsed.formattedDate == fixture.expectedDate
                if (ok) {
                    dateExact++
                    if (isClean) cleanDateOk++ else photoDateOk++
                } else {
                    caseReasons.add(
                        "Datum erwartet='${fixture.expectedDate}', erkannt='${parsed.formattedDate ?: "null"}'"
                    )
                }
            }

            if (fixture.expectedItems.isNotEmpty()) {
                itemsChecked++
                if (parsed.lineItems.size == fixture.expectedItems.size) {
                    itemsCountMatched++
                    if (isClean) cleanItemsOk++ else photoItemsOk++
                } else {
                    itemCountMismatches.add(
                        FailureCase(
                            id = fixture.id,
                            variant = fixture.variant,
                            degradations = fixture.degradations,
                            reasons = listOf(
                                "Artikel erwartet=${fixture.expectedItems.size}, erkannt=${parsed.lineItems.size} " +
                                    "(${parsed.lineItems.joinToString("; ") { "${it.quantity}x ${it.name}=${formatEuro(it.totalPrice)}" }})"
                            ),
                            reconstructedLines = reconstructed
                        )
                    )
                }
            }

            if (caseReasons.isNotEmpty()) {
                failures.add(
                    FailureCase(
                        id = fixture.id,
                        variant = fixture.variant,
                        degradations = fixture.degradations,
                        reasons = caseReasons,
                        reconstructedLines = reconstructed
                    )
                )
            }
        }

        val totalAcc = pct(totalExact, totalChecked)
        val merchantAcc = pct(merchantExact, merchantChecked)
        val dateAcc = pct(dateExact, dateChecked)
        val itemCountAcc = pct(itemsCountMatched, itemsChecked)

        val report = buildString {
            appendLine("=== RECEIPT IMAGE BOXES BENCHMARK (${fixtures.size} Fixtures: $cleanCount clean, $photoCount photo) ===")
            appendLine(String.format(Locale.US, "Endbetrag : %d/%d (%.1f%%) | clean: %d/%d (%.1f%%) | photo: %d/%d (%.1f%%)",
                totalExact, totalChecked, totalAcc,
                cleanTotalOk, cleanCount, pct(cleanTotalOk, cleanCount),
                photoTotalOk, photoCount, pct(photoTotalOk, photoCount)))
            appendLine(String.format(Locale.US, "Händler   : %d/%d (%.1f%%) | clean: %d/%d (%.1f%%) | photo: %d/%d (%.1f%%)",
                merchantExact, merchantChecked, merchantAcc,
                cleanMerchantOk, cleanCount, pct(cleanMerchantOk, cleanCount),
                photoMerchantOk, photoCount, pct(photoMerchantOk, photoCount)))
            appendLine(String.format(Locale.US, "Datum     : %d/%d (%.1f%%) | clean: %d/%d (%.1f%%) | photo: %d/%d (%.1f%%)",
                dateExact, dateChecked, dateAcc,
                cleanDateOk, cleanCount, pct(cleanDateOk, cleanCount),
                photoDateOk, photoCount, pct(photoDateOk, photoCount)))
            appendLine(String.format(Locale.US, "Artikel-Anz: %d/%d (%.1f%%) | clean: %d/%d (%.1f%%) | photo: %d/%d (%.1f%%)",
                itemsCountMatched, itemsChecked, itemCountAcc,
                cleanItemsOk, cleanCount, pct(cleanItemsOk, cleanCount),
                photoItemsOk, photoCount, pct(photoItemsOk, photoCount)))
            appendLine("Fehlerfälle (Total/Händler/Datum): ${failures.size}/${fixtures.size}")
            failures.take(10).forEachIndexed { idx, f ->
                appendLine("--- Fehler #${idx + 1}: ${f.id} [${f.variant}${if (f.degradations.isNotBlank()) " / ${f.degradations}" else ""}] ---")
                appendLine("  Gründe: ${f.reasons.joinToString(" | ")}")
                val preview = f.reconstructedLines.lines().take(24).joinToString("\n    ")
                appendLine("  reconstructedLines:\n    $preview")
            }
            if (itemCountMismatches.isNotEmpty()) {
                appendLine("Artikel-Anzahl-Abweichungen: ${itemCountMismatches.size}/${itemsChecked} (Top 8):")
                itemCountMismatches.take(8).forEachIndexed { idx, f ->
                    appendLine("--- Artikel-Mismatch #${idx + 1}: ${f.id} [${f.variant}${if (f.degradations.isNotBlank()) " / ${f.degradations}" else ""}] ---")
                    appendLine("  ${f.reasons.first()}")
                    val preview = f.reconstructedLines.lines().take(20).joinToString("\n    ")
                    appendLine("  reconstructedLines:\n    $preview")
                }
            }
        }
        println(report)

        assertTrue(
            "Endbetrag-Accuracy zu niedrig (${String.format(Locale.US, "%.1f%%", totalAcc)}).\n$report",
            totalAcc >= 95.0
        )
        assertTrue(
            "Datum-Accuracy zu niedrig (${String.format(Locale.US, "%.1f%%", dateAcc)}).\n$report",
            dateAcc >= 95.0
        )
        assertTrue(
            "Händler-Accuracy zu niedrig (${String.format(Locale.US, "%.1f%%", merchantAcc)}).\n$report",
            merchantAcc >= 95.0
        )
        assertTrue(
            "Artikel-Anzahl-Accuracy zu niedrig (${String.format(Locale.US, "%.1f%%", itemCountAcc)}).\n$report",
            itemCountAcc >= 90.0
        )
    }

    private fun merchantsMatch(expected: String, actual: String?): Boolean {
        if (actual.isNullOrBlank()) return false
        val normExp = normalizeMerchant(expected)
        val normAct = normalizeMerchant(actual)
        if (normExp.isEmpty() || normAct.isEmpty()) return false
        if (normExp == normAct || normAct.contains(normExp) || normExp.contains(normAct)) return true
        // Kleine OCR-Toleranz (z. B. 1 Zeichen Abweichung bei längeren Händlernamen)
        val maxDist = if (normExp.length >= 10) 2 else if (normExp.length >= 5) 1 else 0
        return levenshtein(normExp, normAct) <= maxDist
    }

    private fun normalizeMerchant(raw: String): String {
        return raw.lowercase(Locale.GERMAN)
            .replace(Regex("[^a-z0-9äöüß]+"), " ")
            .trim()
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    private fun pct(ok: Int, total: Int): Double = if (total == 0) 100.0 else ok * 100.0 / total

    private fun formatEuro(v: Double): String = String.format(Locale.GERMAN, "%.2f", v)

    @Suppress("UNCHECKED_CAST")
    private fun loadFixtures(): List<ReceiptBoxFixture> {
        val cl = javaClass.classLoader
        assertNotNull("ClassLoader fehlt", cl)
        val manifestText = cl!!.getResourceAsStream("receipt_image_boxes/manifest.json")
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: return emptyList()

        val manifest = SimpleTestJsonParser(manifestText).parseValue() as Map<String, Any?>
        val files = (manifest["files"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()

        return files.mapNotNull { fileName ->
            val jsonText = cl.getResourceAsStream("receipt_image_boxes/$fileName")
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@mapNotNull null

            val root = SimpleTestJsonParser(jsonText).parseValue() as Map<String, Any?>
            val expectedItems = ((root["expectedItems"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { entry ->
                val map = entry as? Map<String, Any?> ?: return@mapNotNull null
                ExpectedItem(
                    name = (map["name"] as? String).orEmpty(),
                    qty = (map["qty"] as? Number)?.toInt() ?: 1,
                    total = (map["total"] as? Number)?.toDouble() ?: 0.0
                )
            }
            val boxes = ((root["boxes"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { entry ->
                val map = entry as? Map<String, Any?> ?: return@mapNotNull null
                OcrLineBox(
                    text = (map["text"] as? String).orEmpty(),
                    left = (map["left"] as? Number)?.toInt() ?: 0,
                    top = (map["top"] as? Number)?.toInt() ?: 0,
                    right = (map["right"] as? Number)?.toInt() ?: 1,
                    bottom = (map["bottom"] as? Number)?.toInt() ?: 1
                )
            }
            ReceiptBoxFixture(
                id = (root["id"] as? String).orEmpty(),
                sourceId = (root["sourceId"] as? String).orEmpty(),
                variant = (root["variant"] as? String).orEmpty(),
                degradations = (root["degradations"] as? String).orEmpty(),
                expectedMerchant = root["expectedMerchant"] as? String,
                expectedTotal = (root["expectedTotal"] as? Number)?.toDouble(),
                expectedDate = root["expectedDate"] as? String,
                expectedItems = expectedItems,
                boxes = boxes
            )
        }
    }

    /**
     * Minimalistischer Pure-Kotlin-JSON-Parser für JVM-Test-Fixtures (ohne externe JSON-Library).
     */
    private class SimpleTestJsonParser(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val c = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                if (input[pos] != ':') throw IllegalArgumentException("Expected ':' at $pos")
                pos++
                map[key] = parseValue()
                skipWs()
                when (input[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWs()
                when (input[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            if (input[pos] != '"') throw IllegalArgumentException("Expected '\"' at $pos")
            pos++
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        val esc = input[pos++]
                        when (esc) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseLiteral(lit: String, value: Any?): Any? {
            if (!input.startsWith(lit, pos)) throw IllegalArgumentException("Expected '$lit' at $pos")
            pos += lit.length
            return value
        }

        private fun parseNumber(): Number {
            val start = pos
            if (input[pos] == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun skipWs() {
            while (pos < input.length && input[pos] in " \t\r\n") pos++
        }
    }
}
