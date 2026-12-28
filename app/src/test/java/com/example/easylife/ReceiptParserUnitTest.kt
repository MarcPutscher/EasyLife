package com.example.easylife

import com.example.easylife.data.util.ReceiptParser
import org.junit.Assert.assertEquals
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
        assertEquals("", result.suggestedNote)
    }
}
