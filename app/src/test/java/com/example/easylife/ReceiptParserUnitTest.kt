package com.example.easylife

import com.example.easylife.data.entity.ReceiptItemRuleEntity
import com.example.easylife.data.util.ReceiptParser
import com.example.easylife.data.util.SplitReceiptCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserUnitTest {

    @Test
    fun parse_reweReceiptWithGegebenAndRueckgeld_extractsExactSumDateMerchantAndItems() {
        val reweBon = """
            REWE Markt GmbH
            Hauptstraße 42
            50667 Köln
            Tel: 0221-123456
            EUR
            JA! Vollmilch 3,5%           1,19 A
            Bio Bauernbrot 500g          2,99 A
            Junger Gouda Scheiben        2,49 A
            Kaffee Crema 1kg            13,99 A
            Olivenöl Extra Vergine      14,23 A
            -----------------------------------
            SUMME EUR                   34,89
            GEGEBEN BAR                 50,00
            RÜCKGELD                    15,11
            MwSt %    Netto    MwSt    Brutto
            A  7,0%   32,61    2,28    34,89
            Datum: 14.03.2026   Zeit: 17:42
            Vielen Dank für Ihren Einkauf!
        """.trimIndent()

        val result = ReceiptParser.parse(reweBon)

        assertNotNull(result.totalAmount)
        assertEquals(34.89, result.totalAmount!!, 0.001)
        assertEquals("34,89", result.formattedAmount)
        assertEquals("REWE", result.merchantName)
        assertEquals("14.03.2026", result.formattedDate)
        assertTrue(result.items.any { it.contains("Vollmilch", ignoreCase = true) })
        assertTrue(result.items.any { it.contains("Bauernbrot", ignoreCase = true) })
        assertTrue(result.suggestedNote.startsWith("Einkauf bei REWE:"))
    }

    @Test
    fun parse_lidlReceiptWithZuZahlenAndShortYear_extractsTotalAnd20xxDate() {
        val lidlBon = """
            LIDL Dienstleistung GmbH
            Bahnhofstr. 10
            10115 Berlin
            Bananen Bio                 1,89 A
            2 x 1,49                    2,98 A
            Haferdrink Natur            1,15 A
            Käsebrötchen                0,79 A
            Waschmittel Color          12,64 B
            ==================================
            ZU ZAHLEN                  19,45
            EC-KARTE                   19,45
            Beleg-Nr. 0421  05.02.26  11:15
        """.trimIndent()

        val result = ReceiptParser.parse(lidlBon)

        assertEquals(19.45, result.totalAmount!!, 0.001)
        assertEquals("19,45", result.formattedAmount)
        assertEquals("LIDL", result.merchantName)
        assertEquals("05.02.2026", result.formattedDate)
        assertTrue(result.suggestedNote.contains("LIDL"))
        assertTrue(result.items.any { it.contains("Bananen", ignoreCase = true) })
    }

    @Test
    fun parse_edekaReceiptWithSplitTotalLine_readsAmountFromFollowingLine() {
        val edekaBon = """
            EDEKA Center Musterstadt
            Ringstr. 8
            Apfel Elstar                3,20 A
            Rinderhackfleisch           5,99 A
            Spaghetti Barilla           1,99 A
            SUMME
            27,80 €
            Bar gegeben                 30,00
            Rückgeld                     2,20
            Datum 09.11.2025
        """.trimIndent()

        val result = ReceiptParser.parse(edekaBon)

        assertEquals(27.80, result.totalAmount!!, 0.001)
        assertEquals("27,80", result.formattedAmount)
        assertEquals("EDEKA", result.merchantName)
        assertEquals("09.11.2025", result.formattedDate)
    }

    @Test
    fun parse_aldiReceiptWithBruttoInklMwstAndThousandsSeparator_parsesCorrectly() {
        val aldiBon = """
            ALDI SÜD
            Musterweg 1
            Fernseher 55 Zoll         1.234,56 B
            GESAMT (inkl. MwSt)       1.234,56
            GIROCARD                  1.234,56
            22.12.2026
        """.trimIndent()

        val result = ReceiptParser.parse(aldiBon)

        assertEquals(1234.56, result.totalAmount!!, 0.001)
        assertEquals("1234,56", result.formattedAmount)
        assertEquals("ALDI SÜD", result.merchantName)
        assertEquals("22.12.2026", result.formattedDate)
    }

    @Test
    fun parse_dmReceiptWithDotDecimalAndCardPayment_handlesDotCurrencyFormat() {
        val dmBon = """
            dm-drogerie markt
            Kaiserstr. 19
            Shampoo Sensitiv            3.45 B
            Zahnpasta                   1.99 B
            Duschgel                    2.55 B
            Sonnencreme LSF 50          4.50 B
            KARTE EUR                  12.49
            03.07.2026 09:20
        """.trimIndent()

        val result = ReceiptParser.parse(dmBon)

        assertEquals(12.49, result.totalAmount!!, 0.001)
        assertEquals("12,49", result.formattedAmount)
        assertEquals("dm-drogerie markt", result.merchantName)
        assertEquals("03.07.2026", result.formattedDate)
        assertTrue(result.suggestedNote.startsWith("Einkauf bei dm-drogerie markt:"))
    }

    @Test
    fun parse_gasStationReceiptWithLitersAndIsoDate_ignoresLitersAndExtractsTotal() {
        val aralBon = """
            Aral Tankstelle
            Autobahn A3 Nord
            Super E10   42,15 L x 1,77  74,60 B
            ZU ZAHLEN EUR               74,60
            Mastercard Kontaktlos       74,60
            2026-04-18 16:04
        """.trimIndent()

        val result = ReceiptParser.parse(aralBon)

        assertEquals(74.60, result.totalAmount!!, 0.001)
        assertEquals("74,60", result.formattedAmount)
        assertEquals("Aral", result.merchantName)
        assertEquals("18.04.2026", result.formattedDate)
    }

    @Test
    fun parse_receiptWithoutTotalKeyword_usesLargestPlausibleAmountIgnoringGegebenRueckgeldMwst() {
        val noKeywordBon = """
            Bäckerei Sonnenschein
            Mühlenstraße 3
            Roggenmischbrot             4,20
            Buttercroissant             2,10
            Kaffee to go                3,40
            9,70
            Gegeben                    20,00
            Rückgeld                   10,30
            MwSt 7%                     0,63
            19.05.2026
        """.trimIndent()

        val result = ReceiptParser.parse(noKeywordBon)

        assertEquals(9.70, result.totalAmount!!, 0.001)
        assertEquals("9,70", result.formattedAmount)
        assertEquals("Bäckerei", result.merchantName)
        assertEquals("19.05.2026", result.formattedDate)
    }

    @Test
    fun parse_kauflandDigitalPdfReceipt_extractsMerchantItemsSumAndDate() {
        val kauflandBon = """
            Kaufland
            Kaufland Warenhandel GmbH & Co. KG
            Rötelstraße 35, 74172 Neckarsulm
            EUR
            K-Classic Vollmilch 3,5%    1,15 A
            K-Bio Haferflocken          0,99 A
            Bananen lose                1,84 A
            K-Classic Gouda jung        2,29 A
            Kaffee Bohnen 1kg          18,71 A
            ----------------------------------
            Summe                      24,98
            Kartenzahlung              24,98
            Steuer %   Netto   Steuer   Brutto
            A  7,00%   23,35     1,63    24,98
            Datum: 28.12.2026   14:22
            TSE-Transaktionsnummer: 981234
        """.trimIndent()

        val result = ReceiptParser.parse(kauflandBon)

        assertEquals(24.98, result.totalAmount!!, 0.001)
        assertEquals("24,98", result.formattedAmount)
        assertEquals("Kaufland", result.merchantName)
        assertEquals("28.12.2026", result.formattedDate)
        assertTrue(result.suggestedNote.startsWith("Einkauf bei Kaufland:"))
        assertTrue(result.items.any { it.contains("Vollmilch", ignoreCase = true) })
        assertTrue(result.items.any { it.contains("Haferflocken", ignoreCase = true) })
    }

    @Test
    fun parse_emptyOrUnreadableText_returnsGracefulEmptyResult() {
        val result = ReceiptParser.parse("   \n  ---  \n  ")
        assertNull(result.totalAmount)
        assertNull(result.formattedAmount)
        assertNull(result.merchantName)
        assertNull(result.detectedDate)
        assertTrue(result.items.isEmpty())
        assertTrue(result.lineItems.isEmpty())
        assertEquals("", result.suggestedNote)
    }

    @Test
    fun parse_lineItemsWithQuantitiesDiscountsAndDeposits_extractsEveryPositionAccurately() {
        val mixedBon = """
            REWE Markt GmbH
            Hauptstraße 42
            50667 Köln
            Vollmilch
            2 x 1,49                     2,98 A
            1x Brot                      2,49 A
            3 Stk Brötchen               1,50 A
            Katzenstreu 10L              6,99 B
            Einwegpfand                  0,25 B
            Aktionsrabatt               -1,00 B
            -----------------------------------
            SUMME EUR                   13,21
            EC-KARTE                    13,21
            Kassen-ID 4219
            MwSt 7%                      0,46
            Datum: 28.12.2026
        """.trimIndent()

        val result = ReceiptParser.parse(mixedBon)

        assertEquals(13.21, result.totalAmount!!, 0.001)
        assertEquals(6, result.lineItems.size)

        val milch = result.lineItems[0]
        assertEquals("Vollmilch", milch.name)
        assertEquals(2, milch.quantity)
        assertEquals(2.98, milch.totalPrice, 0.001)
        assertFalse(milch.isDiscountOrDeposit)

        val brot = result.lineItems[1]
        assertEquals("Brot", brot.name)
        assertEquals(1, brot.quantity)
        assertEquals(2.49, brot.totalPrice, 0.001)

        val broetchen = result.lineItems[2]
        assertEquals("Brötchen", broetchen.name)
        assertEquals(3, broetchen.quantity)
        assertEquals(1.50, broetchen.totalPrice, 0.001)

        val katzenstreu = result.lineItems[3]
        assertEquals("Katzenstreu 10L", katzenstreu.name)
        assertEquals(1, katzenstreu.quantity)
        assertEquals(6.99, katzenstreu.totalPrice, 0.001)

        val pfand = result.lineItems[4]
        assertEquals(0.25, pfand.totalPrice, 0.001)
        assertTrue(pfand.isDiscountOrDeposit)

        val rabatt = result.lineItems[5]
        assertEquals(-1.00, rabatt.totalPrice, 0.001)
        assertTrue(rabatt.isDiscountOrDeposit)
    }

    @Test
    fun splitReceipt_learnedRuleKatzenstreuToTiere_autoAssignsAndSplitsIntoTwoTransactions() {
        val bon = """
            REWE Markt GmbH
            Vollmilch
            2 x 1,49                     2,98 A
            Brot                         2,49 A
            JA! Katzenstreu 10L          6,99 B
            Schokolade                   1,79 A
            SUMME EUR                   14,25
            28.12.2026
        """.trimIndent()

        val parsed = ReceiptParser.parse(bon)
        val savedRules = listOf(
            ReceiptItemRuleEntity(keyword = "katzenstreu", zweckName = "Tiere")
        )
        val availableZwecke = listOf("Einkauf", "Tiere", "Sonstiges")

        val initialSelections = SplitReceiptCalculator.buildInitialSelections(
            lineItems = parsed.lineItems,
            defaultZweck = "Einkauf",
            rules = savedRules,
            availableZweckNames = availableZwecke
        )

        assertEquals(4, initialSelections.size)
        // Katzenstreu wurde automatisch über gelernte Regel "Tiere" zugeordnet!
        val streuSelection = initialSelections.first { it.name.contains("Katzenstreu") }
        assertEquals("Tiere", streuSelection.assignedZweck)
        assertEquals("katzenstreu", streuSelection.matchedRuleKeyword)
        assertTrue(streuSelection.isCustomZweck)

        // Nutzer wählt Schokolade ab (soll nicht gebucht werden)
        val updatedSelections = initialSelections.map { item ->
            if (item.name.contains("Schokolade")) item.copy(isSelected = false) else item
        }

        // Live-Gesamtsumme ohne Schokolade: 2,98 + 2,49 + 6,99 = 12,46
        assertEquals(12.46, SplitReceiptCalculator.calculateSelectedTotal(updatedSelections), 0.001)

        val groups = SplitReceiptCalculator.groupSelectedItemsByZweck(updatedSelections, parsed.merchantName)
        assertEquals(2, groups.size)

        val einkaufGroup = groups.first { it.zweckName == "Einkauf" }
        assertEquals(5.47, einkaufGroup.totalAmount, 0.001)
        assertEquals("5,47", einkaufGroup.formattedAmount)
        assertEquals("REWE: 2x Vollmilch, 1x Brot", einkaufGroup.generatedNote)

        val tiereGroup = groups.first { it.zweckName == "Tiere" }
        assertEquals(6.99, tiereGroup.totalAmount, 0.001)
        assertEquals("6,99", tiereGroup.formattedAmount)
        assertEquals("REWE: 1x JA! Katzenstreu 10L", tiereGroup.generatedNote)
    }

    @Test
    fun splitReceipt_manualZweckChange_enablesRememberRuleAndExtractsCleanKeyword() {
        val bon = """
            LIDL
            Vollmilch                    1,19 A
            Katzenstreu 10L              5,99 B
            SUMME                        7,18
        """.trimIndent()

        val parsed = ReceiptParser.parse(bon)
        val selections = SplitReceiptCalculator.buildInitialSelections(
            lineItems = parsed.lineItems,
            defaultZweck = "Einkauf",
            rules = emptyList(),
            availableZweckNames = listOf("Einkauf", "Tiere")
        )

        val modified = selections.map { item ->
            if (item.name.contains("Katzenstreu")) {
                SplitReceiptCalculator.assignItemZweck(item, "Tiere", "Einkauf")
            } else {
                item
            }
        }

        val streu = modified.first { it.name.contains("Katzenstreu") }
        assertEquals("Tiere", streu.assignedZweck)
        assertTrue("Bei abweichendem Zweck muss 'Für zukünftige Bons merken' standardmäßig aktiv sein", streu.rememberRule)

        val rulesToSave = SplitReceiptCalculator.collectRulesToRemember(modified)
        assertEquals(1, rulesToSave.size)
        assertEquals("katzenstreu", rulesToSave.first().keyword)
        assertEquals("Tiere", rulesToSave.first().zweckName)
    }
}
