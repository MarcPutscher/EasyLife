package com.example.easylife

import com.example.easylife.data.entity.ReceiptItemRuleEntity
import com.example.easylife.data.util.ReceiptParser
import com.example.easylife.data.util.SplitReceiptCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 100-Bon-Benchmark-Testsuite für den deutschen Kassenzettel-Parser (Phase 5.5).
 * Deckt 14 reale Händler-Formate sowie sämtliche Härtefälle ab:
 * - Mehrzeilige Artikel (Gewichtszeilen, Stück-Multiplikationen, umgebrochene 2-Zeilen-Namen)
 * - Rabatt-Aktionen (-30% Rabatt, Preisvorteil, LIDL Plus / REWE Bonus Coupon, MHD-Rabatt)
 * - Pfand (positiv) & Leergut / Pfandrückgabe (negativ, niemals verschluckt)
 * - Lange Kassen-, EC-/VISA-, Gegeben/Rückgeld-, MwSt- & TSE-Blöcke (0 Lecks in Artikelliste)
 * - Typische ML-Kit-OCR-Ziffernverwechslungen (O/0, l/1, I/1)
 */
class ReceiptParser100BenchmarkTest {

    data class ExpectedItem(
        val nameContains: String,
        val quantity: Int = 1,
        val price: Double,
        val isDiscountOrDeposit: Boolean = false
    )

    data class ReceiptScenario(
        val id: Int,
        val label: String,
        val rawText: String,
        val expectedMerchant: String,
        val expectedTotal: Double,
        val expectedItems: List<ExpectedItem>,
        val expectedDate: String? = null
    )

    @Test
    fun benchmark_all100GermanReceipts_pass100Percent() {
        val scenarios = build100Scenarios()
        assertEquals("Benchmark muss exakt 100 unterschiedliche Bons enthalten", 100, scenarios.size)
        assertEquals("Alle 100 Szenario-IDs müssen eindeutig sein", 100, scenarios.map { it.id }.distinct().size)

        val failures = mutableListOf<String>()

        for (s in scenarios) {
            val res = ReceiptParser.parse(s.rawText)
            val prefix = "Bon #${s.id} (${s.label})"

            if (res.merchantName != s.expectedMerchant) {
                failures.add("$prefix: Händler erwartet='${s.expectedMerchant}', war='${res.merchantName}'")
            }
            if (res.totalAmount == null || kotlin.math.abs(res.totalAmount!! - s.expectedTotal) > 0.005) {
                failures.add("$prefix: Summe erwartet=${s.expectedTotal}, war=${res.totalAmount}")
            }
            if (s.expectedDate != null && res.formattedDate != s.expectedDate) {
                failures.add("$prefix: Datum erwartet='${s.expectedDate}', war='${res.formattedDate}'")
            }
            if (res.lineItems.size != s.expectedItems.size) {
                failures.add(
                    "$prefix: Artikelanzahl erwartet=${s.expectedItems.size}, war=${res.lineItems.size} -> " +
                        res.lineItems.joinToString(" | ") { "${it.quantity}x ${it.name}=${it.totalPrice}" }
                )
            } else {
                for (idx in s.expectedItems.indices) {
                    val exp = s.expectedItems[idx]
                    val act = res.lineItems[idx]
                    if (!act.name.contains(exp.nameContains, ignoreCase = true)) {
                        failures.add("$prefix Artikel[$idx]: Name erwartet enthaltend '${exp.nameContains}', war '${act.name}'")
                    }
                    if (act.quantity != exp.quantity) {
                        failures.add("$prefix Artikel[$idx] (${act.name}): Menge erwartet=${exp.quantity}, war=${act.quantity}")
                    }
                    if (kotlin.math.abs(act.totalPrice - exp.price) > 0.005) {
                        failures.add("$prefix Artikel[$idx] (${act.name}): Preis erwartet=${exp.price}, war=${act.totalPrice}")
                    }
                    if (act.isDiscountOrDeposit != exp.isDiscountOrDeposit) {
                        failures.add("$prefix Artikel[$idx] (${act.name}): isDiscountOrDeposit erwartet=${exp.isDiscountOrDeposit}, war=${act.isDiscountOrDeposit}")
                    }
                }
                val itemSum = res.lineItems.fold(BigDecimal.ZERO) { acc, it ->
                    acc.add(BigDecimal.valueOf(it.totalPrice))
                }.setScale(2, RoundingMode.HALF_UP).toDouble()
                if (kotlin.math.abs(itemSum - s.expectedTotal) > 0.005) {
                    failures.add("$prefix: Artikelsumme ($itemSum) != Gesamtsumme (${s.expectedTotal})")
                }
            }
        }

        assertTrue(
            "Benchmark fehlgeschlagen (${failures.size} Abweichungen in 100 Bons):\n" +
                failures.take(25).joinToString("\n"),
            failures.isEmpty()
        )
    }

    @Test
    fun discountInheritsParentItemZweck_inSplitReceiptCalculator() {
        val bon = """
            REWE Markt GmbH
            Hauptstraße 12
            Vollmilch 3,5%               1,19 A
            Katzenstreu Klump 10L        6,99 B
            -20% Rabatt                 -1,40 B
            -----------------------------------
            SUMME EUR                    6,78
            EC-KARTE                     6,78
        """.trimIndent()

        val parsed = ReceiptParser.parse(bon)
        assertEquals(3, parsed.lineItems.size)
        assertEquals(6.78, parsed.totalAmount!!, 0.001)

        val rules = listOf(ReceiptItemRuleEntity("katzenstreu", "Tiere"))
        val selections = SplitReceiptCalculator.buildInitialSelections(
            lineItems = parsed.lineItems,
            defaultZweck = "Einkauf",
            rules = rules,
            availableZweckNames = listOf("Einkauf", "Tiere")
        )

        val rabattSel = selections[2]
        assertEquals("Rabatt unter Katzenstreu muss automatisch Zweck 'Tiere' erben", "Tiere", rabattSel.assignedZweck)

        val groups = SplitReceiptCalculator.groupSelectedItemsByZweck(selections, parsed.merchantName)
        assertEquals(2, groups.size)
        assertEquals(1.19, groups.first { it.zweckName == "Einkauf" }.totalAmount, 0.001)
        assertEquals(5.59, groups.first { it.zweckName == "Tiere" }.totalAmount, 0.001)
    }

    private fun build100Scenarios(): List<ReceiptScenario> {
        val list = mutableListOf<ReceiptScenario>()

        fun add(
            id: Int,
            label: String,
            merchant: String,
            total: Double,
            items: List<ExpectedItem>,
            rawText: String,
            date: String? = null
        ) {
            list.add(ReceiptScenario(id, label, rawText.trimIndent(), merchant, total, items, date))
        }

        // =========================================================================
        // 01–10: REWE
        // =========================================================================
        add(
            1, "REWE Standard + Bar/Rückgeld", "REWE", 12.46,
            listOf(
                ExpectedItem("Vollmilch", 2, 2.98),
                ExpectedItem("Bauernbrot", 1, 2.49),
                ExpectedItem("Katzenstreu", 1, 6.99)
            ),
            """
            REWE Markt GmbH
            Hauptstraße 42, 50667 Köln
            EUR
            Vollmilch 3,5%
            2 x 1,49                      2,98 A
            Bio Bauernbrot                2,49 A
            Katzenstreu 10L               6,99 B
            -----------------------------------
            SUMME EUR                    12,46
            GEGEBEN BAR                  20,00
            RÜCKGELD                      7,54
            MwSt %   Netto   MwSt   Brutto
            A 7,0%    5,11   0,36    5,47
            B 19,0%   5,87   1,12    6,99
            Datum: 14.03.2026  Zeit: 17:42
            """,
            date = "14.03.2026"
        )

        add(
            2, "REWE Gewichtsobst 2-zeilig + REWE Bonus Coupon", "REWE", 4.67,
            listOf(
                ExpectedItem("Bananen", 1, 1.68),
                ExpectedItem("Rinderhackfleisch", 1, 4.99),
                ExpectedItem("REWE Bonus Coupon", 1, -2.00, true)
            ),
            """
            REWE Center
            Musterstr. 5, 40210 Düsseldorf
            Bananen lose
            0,842 kg x 1,99 EUR/kg        1,68 A
            Rinderhackfleisch 500g        4,99 A
            REWE Bonus Coupon            -2,00 A
            ===================================
            SUMME EUR                     4,67
            EC-KARTE                      4,67
            TSE-Transaktionsnummer: 554123
            """,
            date = null
        )

        add(
            3, "REWE 3 Stk x Einzelpreis + Pfand & Leergut", "REWE", 3.12,
            listOf(
                ExpectedItem("Cola", 3, 3.87),
                ExpectedItem("Pfand", 3, 0.75, true),
                ExpectedItem("Leergut", 1, -1.50, true)
            ),
            """
            REWE Markt
            Kölner Str. 99
            Coca Cola 1,5L
            3 Stk x 1,29                  3,87 B
            Pfand 0,25
            3 x 0,25                      0,75 B
            Leergut Rückgabe             -1,50 B
            -----------------------------------
            ZU ZAHLEN                     3,12
            GIROCARD                      3,12
            Datum: 02.04.2026
            """,
            date = "02.04.2026"
        )

        add(
            4, "REWE -30% Rabatt auf Artikel + umgebrochener 2-Zeiler", "REWE", 6.49,
            listOf(
                ExpectedItem("Hähnchenbrustfilet", 1, 4.99),
                ExpectedItem("Rabatt", 1, -1.50, true),
                ExpectedItem("Olivenöl", 1, 3.00)
            ),
            """
            REWE
            Berliner Allee 12
            Bio Hähnchenbrustfilet
            frisch                        4,99 A
            -30% Rabatt                  -1,50 A
            REWE Feine Welt
            Olivenöl Extra                3,00 A
            SUMME                         6,49
            VISA KONTAKTLOS               6,49
            """
        )

        add(
            5, "REWE OCR O/l Ziffernverwechslung", "REWE", 10.50,
            listOf(
                ExpectedItem("Butter", 1, 1.90),
                ExpectedItem("Kaffee", 1, 8.60)
            ),
            """
            REWE Markt GmbH
            Deutsche Markenbutter         l,9O A
            Kaffee Crema                  8,6O A
            SUMME EUR                    lO,5O
            BAR                          2O,OO
            RÜCKGELD                      9,5O
            Datum: l4.O3.2026
            """,
            date = "14.03.2026"
        )

        add(
            6, "REWE 2-Zeilen Preis zuerst, Menge darunter", "REWE", 5.96,
            listOf(
                ExpectedItem("Haferdrink", 2, 2.98),
                ExpectedItem("Joghurt", 2, 2.98)
            ),
            """
            REWE
            Haferdrink Barista            2,98 A
            2 x 1,49
            Griechischer Joghurt          2,98 A
            2 Stk x 1,49
            SUMME EUR                     5,96
            EC-KARTE                      5,96
            """
        )

        add(
            7, "REWE Riesiger Zahlungsbeleg/TSE-Block", "REWE", 8.45,
            listOf(
                ExpectedItem("Käse", 1, 3.45),
                ExpectedItem("Salami", 1, 2.50),
                ExpectedItem("Toast", 1, 2.50)
            ),
            """
            REWE Markt GmbH
            Bergkäse Scheiben             3,45 A
            Salami luftgetrocknet         2,50 A
            Buttertoast 500g              2,50 A
            -----------------------------------
            SUMME EUR                     8,45
            KUNDENBELEG
            Kartenzahlung girocard
            Betrag EUR                    8,45
            Terminal-ID 68001234
            VU-Nummer 45567890
            Genehmigungs-Nr 123456
            AID A0000003591010028001
            TSE-Signaturzähler 99812
            Payback Punkte gesammelt 4
            """
        )

        add(
            8, "REWE Preisvorteil + Einzelpreis", "REWE", 4.19,
            listOf(
                ExpectedItem("Waschmittel", 1, 4.99),
                ExpectedItem("Preisvorteil", 1, -0.80, true)
            ),
            """
            REWE
            Persil Waschmittel            4,99 B
            Preisvorteil                 -0,80 B
            SUMME EUR                     4,19
            BAR                           5,00
            RÜCKGELD                      0,81
            """
        )

        add(
            9, "REWE 2-Zeiler Name + Gewicht + Pfand", "REWE", 7.43,
            listOf(
                ExpectedItem("Tomaten", 1, 2.18),
                ExpectedItem("Mineralwasser", 6, 3.75),
                ExpectedItem("Einwegpfand", 6, 1.50, true)
            ),
            """
            REWE Center
            Strauchtomaten Bio
            0,545 kg x 4,00 EUR/kg        2,18 A
            Mineralwasser Classic
            6 x 0,625                     3,75 B
            Einwegpfand
            6 x 0,25                      1,50 B
            ENDSUMME                      7,43
            """
        )

        add(
            10, "REWE Leergut größer als Einzelartikel", "REWE", 1.79,
            listOf(
                ExpectedItem("Äpfel", 1, 2.79),
                ExpectedItem("Brötchen", 4, 2.00),
                ExpectedItem("Pfandrückgabe", 1, -3.00, true)
            ),
            """
            REWE
            Äpfel Pink Lady               2,79 A
            4x Brötchen                   2,00 A
            Pfandrückgabe                -3,00 B
            SUMME EUR                     1,79
            EC-KARTE                      1,79
            """
        )

        // =========================================================================
        // 11–20: EDEKA
        // =========================================================================
        add(
            11, "EDEKA Split SUMME über 2 Zeilen", "EDEKA", 11.18,
            listOf(
                ExpectedItem("Apfel", 1, 3.20),
                ExpectedItem("Rinderhack", 1, 5.99),
                ExpectedItem("Spaghetti", 1, 1.99)
            ),
            """
            EDEKA Center Musterstadt
            Ringstr. 8, 80331 München
            Apfel Elstar                  3,20 A
            Rinderhack                    5,99 A
            Spaghetti Barilla             1,99 A
            SUMME
            11,18 €
            GEGEBEN                      20,00
            RÜCKGELD                      8,82
            Datum: 09.11.2025
            """,
            date = "09.11.2025"
        )

        add(
            12, "EDEKA Frischetheke Gewicht + App Coupon", "EDEKA", 8.71,
            listOf(
                ExpectedItem("Gouda", 1, 5.22),
                ExpectedItem("Schinken", 1, 4.99),
                ExpectedItem("EDEKA App Coupon", 1, -1.50, true)
            ),
            """
            EDEKA aktiv markt
            Gouda mittelalt Theke
            0,350 kg x 14,90 EUR/kg       5,22 A
            Kochschinken                  4,99 A
            EDEKA App Coupon             -1,50 A
            ZU ZAHLEN                     8,71
            GIROCARD                      8,71
            """
        )

        add(
            13, "EDEKA Mehrwegpfand + Leergut", "EDEKA", 5.89,
            listOf(
                ExpectedItem("Kasten Pils", 1, 8.99),
                ExpectedItem("Mehrwegpfand", 1, 3.10, true),
                ExpectedItem("Leergut", 1, -6.20, true)
            ),
            """
            EDEKA
            Kasten Pils 20x0,5L           8,99 B
            Mehrwegpfand Kasten           3,10 B
            Leergut Kasten               -6,20 B
            SUMME EUR                     5,89
            EC-KARTE                      5,89
            """
        )

        add(
            14, "EDEKA MHD-Rabatt -30% + 2-zeiliger Name", "EDEKA", 2.94,
            listOf(
                ExpectedItem("Lachsfilet", 1, 4.20),
                ExpectedItem("MHD Rabatt", 1, -1.26, true)
            ),
            """
            EDEKA Markt
            Norwegisches Lachsfilet
            mit Haut                      4,20 A
            MHD Rabatt -30%              -1,26 A
            GESAMTBETRAG                  2,94
            """
        )

        add(
            15, "EDEKA 3x Präfix + 2 x Nachzeile", "EDEKA", 6.46,
            listOf(
                ExpectedItem("Laugenstange", 3, 2.70),
                ExpectedItem("Quark", 2, 3.76)
            ),
            """
            EDEKA
            3x Laugenstange               2,70 A
            Speisequark Magerstufe        3,76 A
            2 x 1,88
            SUMME EUR                     6,46
            """
        )

        add(
            16, "EDEKA OCR l/O Fehler", "EDEKA", 4.89,
            listOf(
                ExpectedItem("Eier", 1, 2.90),
                ExpectedItem("Mehl", 1, 1.99)
            ),
            """
            EDEKA Center
            Bio Eier 6er                  2,9O A
            Weizenmehl Type 405           l,99 A
            SUMME                         4,89
            GEGEBEN                      lO,OO
            RÜCKGELD                      5,ll
            """
        )

        add(
            17, "EDEKA DeutschlandCard + MwSt Tabelle", "EDEKA", 9.95,
            listOf(
                ExpectedItem("Honig", 1, 4.95),
                ExpectedItem("Müsli", 1, 5.00)
            ),
            """
            EDEKA
            Blütenhonig 500g              4,95 A
            Knuspermüsli Beere            5,00 A
            SUMME                         9,95
            DeutschlandCard Punkte        4
            MwSt 7% Netto 9,30 Steuer 0,65
            """
        )

        add(
            18, "EDEKA Preis in Folgezeile ohne Menge", "EDEKA", 7.28,
            listOf(
                ExpectedItem("Erdbeeren", 1, 3.99),
                ExpectedItem("Sahne", 1, 1.29),
                ExpectedItem("Zucker", 1, 2.00)
            ),
            """
            EDEKA
            Erdbeeren Schale 500g
            3,99 A
            Schlagsahne                   1,29 A
            Feinzucker 1kg                2,00 A
            SUMME EUR                     7,28
            """
        )

        add(
            19, "EDEKA 5 Artikel + 2 Rabatte", "EDEKA", 11.75,
            listOf(
                ExpectedItem("Nudeln", 2, 2.98),
                ExpectedItem("Pesto", 1, 2.49),
                ExpectedItem("Parmesan", 1, 3.99),
                ExpectedItem("Preisvorteil", 1, -0.50, true),
                ExpectedItem("Wein", 1, 3.79),
                ExpectedItem("Aktionsrabatt", 1, -1.00, true)
            ),
            """
            EDEKA Center
            Barilla Nudeln
            2 x 1,49                      2,98 A
            Pesto Genovese                2,49 A
            Parmesan gerieben             3,99 A
            Preisvorteil                 -0,50 A
            Rotwein trocken               3,79 B
            Aktionsrabatt                -1,00 B
            ZU ZAHLEN                    11,75
            """
        )

        add(
            20, "EDEKA Pfand einzeln + Barzahlung", "EDEKA", 2.04,
            listOf(
                ExpectedItem("Apfelschorle", 1, 1.79),
                ExpectedItem("Pfand", 1, 0.25, true)
            ),
            """
            EDEKA
            Apfelschorle 1L               1,79 B
            Pfand Einweg                  0,25 B
            BARZAHLUNG                    2,04
            GEGEBEN                       5,00
            WECHSELGELD                   2,96
            """
        )

        // =========================================================================
        // 21–30: LIDL
        // =========================================================================
        add(
            21, "LIDL Plus Coupon + 2 x Artikel", "LIDL", 7.45,
            listOf(
                ExpectedItem("Milbona Joghurt", 2, 1.78),
                ExpectedItem("Lachs", 1, 5.67),
                ExpectedItem("Kaffee", 1, 2.00),
                ExpectedItem("LIDL Plus Coupon", 1, -2.00, true)
            ),
            """
            LIDL Dienstleistung GmbH
            Bahnhofstr. 10, 10115 Berlin
            Milbona Joghurt
            2 x 0,89                      1,78 A
            Lachs geräuchert              5,67 A
            Kaffee Pads                   2,00 A
            LIDL Plus Coupon             -2,00 A
            ===================================
            ZU ZAHLEN                     7,45
            EC-KARTE                      7,45
            05.02.26  11:15
            """,
            date = "05.02.2026"
        )

        add(
            22, "LIDL Plus Rabatt direkt unter Artikel", "LIDL", 4.29,
            listOf(
                ExpectedItem("Butter", 1, 2.29),
                ExpectedItem("LIDL Plus Rabatt", 1, -0.50, true),
                ExpectedItem("Brot", 1, 2.50)
            ),
            """
            LIDL
            Deutsche Markenbutter         2,29 A
            LIDL Plus Rabatt             -0.50 A
            Krustenbrot                   2,50 A
            ZU ZAHLEN                     4,29
            """
        )

        add(
            23, "LIDL 4 Stk x Einzelpreis + Pfand + Leergut", "LIDL", 1.96,
            listOf(
                ExpectedItem("Brötchen", 4, 1.96),
                ExpectedItem("Pfand", 6, 1.50, true),
                ExpectedItem("Pfandrückgabe", 1, -1.50, true)
            ),
            """
            LIDL
            Weltmeisterbrötchen
            4 Stk x 0,49                  1,96 A
            Pfand 0,25
            6 x 0,25                      1,50 B
            Pfandrückgabe                -1,50 B
            ZU ZAHLEN                     1,96
            """
        )

        add(
            24, "LIDL -30% Rabatt auf Käse", "LIDL", 3.49,
            listOf(
                ExpectedItem("Cheddar", 1, 2.99),
                ExpectedItem("Rabatt", 1, -0.90, true),
                ExpectedItem("Gurke", 2, 1.40)
            ),
            """
            LIDL
            Cheddar Scheiben              2,99 A
            -30% Rabatt                  -0,90 A
            Salatgurke
            2 x 0,70                      1,40 A
            ZU ZAHLEN                     3,49
            """
        )

        add(
            25, "LIDL Punkt-Dezimalzahlen + Steuerkürzel", "LIDL", 9.48,
            listOf(
                ExpectedItem("Haferflocken", 2, 1.58),
                ExpectedItem("Olivenöl", 1, 7.90)
            ),
            """
            LIDL
            Haferflocken zart
            2 x 0.79                      1.58 A
            Olivenöl Bio                  7.90 A
            ZU ZAHLEN                     9.48
            VISA                          9.48
            """
        )

        add(
            26, "LIDL Gewicht Obst + Gemüse", "LIDL", 5.23,
            listOf(
                ExpectedItem("Kartoffeln", 1, 2.49),
                ExpectedItem("Trauben", 1, 2.74)
            ),
            """
            LIDL
            Kartoffeln festkochend
            1,660 kg x 1,50 EUR/kg        2,49 A
            Trauben kernlos
            0,685 kg x 4,00 EUR/kg        2,74 A
            ZU ZAHLEN                     5,23
            """
        )

        add(
            27, "LIDL Umgebrochener 2-Zeilen Bio-Name", "LIDL", 6.18,
            listOf(
                ExpectedItem("Dinkelmehl", 1, 1.99),
                ExpectedItem("Erdnussmus", 1, 4.19)
            ),
            """
            LIDL
            Bio Organic
            Dinkelmehl Type 630           1,99 A
            Alesto Bio
            Erdnussmus Crunchy            4,19 A
            ZU ZAHLEN                     6,18
            """
        )

        add(
            28, "LIDL OCR O/l Fehler", "LIDL", 12.40,
            listOf(
                ExpectedItem("Paprika", 1, 2.40),
                ExpectedItem("Rindersteak", 1, 10.00)
            ),
            """
            LIDL
            Paprika Mix                   2,4O A
            Rindersteak                  lO,OO A
            ZU ZAHLEN                    l2,4O
            EC-KARTE                     l2,4O
            """
        )

        add(
            29, "LIDL Großer EC/TSE/Kassen-ID Footer", "LIDL", 3.85,
            listOf(
                ExpectedItem("Laugenbrezel", 3, 1.95),
                ExpectedItem("Kaffee", 1, 1.90)
            ),
            """
            LIDL
            Laugenbrezel
            3 x 0,65                      1,95 A
            Kaffee to go                  1,90 B
            ZU ZAHLEN                     3,85
            Kassen-ID: 04-8821
            Bon-Nr: 7741
            TSE Seriennummer 99a8b7c6
            Mastercard Debit              3,85
            MwSt B 19% 0,30
            """
        )

        add(
            30, "LIDL 10er Pack + Leergut", "LIDL", 2.90,
            listOf(
                ExpectedItem("Wasser", 6, 1.90),
                ExpectedItem("Pfand", 6, 1.50, true),
                ExpectedItem("Leergut", 1, -0.50, true)
            ),
            """
            LIDL
            Saskia Wasser 1,5L
            6 x 0,317                     1,90 B
            Pfand 0,25
            6 x 0,25                      1,50 B
            Leergut                      -0,50 B
            SUMME                         2,90
            """
        )

        // =========================================================================
        // 31–40: ALDI (SÜD & NORD)
        // =========================================================================
        add(
            31, "ALDI SÜD Standard + Pfand", "ALDI SÜD", 6.42,
            listOf(
                ExpectedItem("Bananen", 1, 1.89),
                ExpectedItem("Cola Zero", 1, 0.79),
                ExpectedItem("Pfand", 1, 0.25, true),
                ExpectedItem("Emmentaler", 1, 3.49)
            ),
            """
            ALDI SÜD
            Musterweg 1, 45476 Mülheim
            Bananen Bio                   1,89 A
            Cola Zero 1,5L                0,79 B
            Pfand                         0,25 B
            Emmentaler Scheiben           3,49 A
            GESAMT                        6,42
            GIROCARD                      6,42
            """
        )

        add(
            32, "ALDI NORD Standard + Preisvorteil", "ALDI NORD", 7.18,
            listOf(
                ExpectedItem("Kaffee", 1, 4.99),
                ExpectedItem("Milch", 2, 2.99),
                ExpectedItem("Preisvorteil", 1, -0.80, true)
            ),
            """
            ALDI NORD
            Eckenbergstr. 16
            Markus Kaffee                 4,99 A
            2x H-Milch 3,5%               2,99 A
            Preisvorteil                 -0,80 A
            SUMME EUR                     7,18
            """
        )

        add(
            33, "ALDI SÜD GESAMT (inkl. MwSt) + Tausenderpunkt", "ALDI SÜD", 1234.56,
            listOf(
                ExpectedItem("Fernseher", 1, 1234.56)
            ),
            """
            ALDI SÜD
            Fernseher 55 Zoll         1.234,56 B
            GESAMT (inkl. MwSt)       1.234,56
            GIROCARD                  1.234,56
            22.12.2026
            """,
            date = "22.12.2026"
        )

        add(
            34, "ALDI Gewicht Obst 2-zeilig", "ALDI SÜD", 5.50,
            listOf(
                ExpectedItem("Birnen", 1, 3.00),
                ExpectedItem("Möhren", 1, 2.50)
            ),
            """
            ALDI SÜD
            Birnen Conference
            1,250 kg x 2,40 EUR/kg        3,00 A
            Bio Möhren 1kg                2,50 A
            SUMME                         5,50
            """
        )

        add(
            35, "ALDI 6er Getränke + Pfand", "ALDI NORD", 4.80,
            listOf(
                ExpectedItem("Eistee", 6, 3.30),
                ExpectedItem("Pfand", 6, 1.50, true)
            ),
            """
            ALDI NORD
            Eistee Pfirsich
            6 x 0,55                      3,30 B
            Pfand 0,25
            6 x 0,25                      1,50 B
            ZU ZAHLEN                     4,80
            """
        )

        add(
            36, "ALDI Aktionsrabatt + Leergut", "ALDI SÜD", 8.25,
            listOf(
                ExpectedItem("Olivenöl", 1, 6.50),
                ExpectedItem("Pasta", 3, 4.50),
                ExpectedItem("Aktionsrabatt", 1, -1.25, true),
                ExpectedItem("Leergut", 1, -1.50, true)
            ),
            """
            ALDI SÜD
            Olivenöl Nativ                6,50 A
            Bio Pasta
            3 Stk x 1,50                  4,50 A
            Aktionsrabatt                -1,25 A
            Leergut Rücknahme            -1,50 B
            SUMME EUR                     8,25
            """
        )

        add(
            37, "ALDI Gegeben/Rückgeld/Mastercard Trap", "ALDI SÜD", 14.30,
            listOf(
                ExpectedItem("Studentenfutter", 1, 4.30),
                ExpectedItem("Lachsschinken", 2, 10.00)
            ),
            """
            ALDI SÜD
            Studentenfutter               4,30 A
            2 x Lachsschinken            10,00 A
            GESAMTSUMME                  14,30
            GEGEBEN                      50,00
            RÜCKGELD                     35,70
            MwSt 7% 0,94 Brutto 14,30
            """
        )

        add(
            38, "ALDI OCR l,l9 & O,99", "ALDI NORD", 2.18,
            listOf(
                ExpectedItem("Milch", 1, 1.19),
                ExpectedItem("Salz", 1, 0.99)
            ),
            """
            ALDI NORD
            Frische Vollmilch             l,l9 A
            Jodsalz                       O,99 A
            SUMME EUR                     2,l8
            """
        )

        add(
            39, "ALDI 2-Zeilen Artikelname + -30% Rabatt", "ALDI SÜD", 3.50,
            listOf(
                ExpectedItem("Hähnchen", 1, 5.00),
                ExpectedItem("Rabatt", 1, -1.50, true)
            ),
            """
            ALDI SÜD
            Meine Metzgerei
            Hähnchen Geschnetzeltes       5,00 A
            -30% Rabatt                  -1,50 A
            GESAMT                        3,50
            """
        )

        add(
            40, "ALDI 1-Zeile Inline Multiplikation", "ALDI SÜD", 4.47,
            listOf(
                ExpectedItem("Avocado", 3, 4.47)
            ),
            """
            ALDI SÜD
            Avocado Hass 3 x 1,49         4,47 A
            SUMME                         4,47
            """
        )

        // =========================================================================
        // 41–50: Kaufland
        // =========================================================================
        add(
            41, "Kaufland Digital PDF Kassenbon Standard", "Kaufland", 24.98,
            listOf(
                ExpectedItem("Vollmilch", 1, 1.15),
                ExpectedItem("Haferflocken", 1, 0.99),
                ExpectedItem("Bananen", 1, 1.84),
                ExpectedItem("Gouda", 1, 2.29),
                ExpectedItem("Kaffee", 1, 18.71)
            ),
            """
            Kaufland
            Kaufland Warenhandel GmbH & Co. KG
            Rötelstraße 35, 74172 Neckarsulm
            EUR
            K-Classic Vollmilch 3,5%      1,15 A
            K-Bio Haferflocken            0,99 A
            Bananen lose                  1,84 A
            K-Classic Gouda jung          2,29 A
            Kaffee Bohnen 1kg            18,71 A
            ----------------------------------
            Summe                        24,98
            Kartenzahlung                24,98
            Datum: 28.12.2026   14:22
            TSE-Transaktionsnummer: 981234
            """,
            date = "28.12.2026"
        )

        add(
            42, "Kaufland K-Card Sofortrabatt + 2 Stk", "Kaufland", 8.96,
            listOf(
                ExpectedItem("Orangensaft", 2, 4.98),
                ExpectedItem("Butter", 2, 4.98),
                ExpectedItem("Sofortrabatt", 1, -1.00, true)
            ),
            """
            Kaufland
            K-Classic Orangensaft
            2 Stk x 2,49                  4,98 A
            Kerrygold Butter
            2 Stk x 2,49                  4,98 A
            K-Card Sofortrabatt          -1,00 A
            Summe                         8,96
            EC-KARTE                      8,96
            """
        )

        add(
            43, "Kaufland Fleischtheke Gewicht 2-zeilig", "Kaufland", 9.68,
            listOf(
                ExpectedItem("Rindergulasch", 1, 6.19),
                ExpectedItem("Zwiebeln", 1, 1.49),
                ExpectedItem("Rotkohl", 1, 2.00)
            ),
            """
            Kaufland
            Rindergulasch Theke
            0,620 kg x 9,99 EUR/kg        6,19 A
            Speisezwiebeln 2kg            1,49 A
            Rotkohl Glas                  2,00 A
            Summe                         9,68
            """
        )

        add(
            44, "Kaufland Pfand + Leergut", "Kaufland", 2.99,
            listOf(
                ExpectedItem("Cola", 2, 2.99),
                ExpectedItem("Pfand", 2, 0.50, true),
                ExpectedItem("Leergut", 1, -0.50, true)
            ),
            """
            Kaufland
            2x Coca Cola 1,5L             2,99 B
            Pfand 0,25
            2 x 0,25                      0,50 B
            Leergut                      -0,50 B
            SUMME                         2,99
            """
        )

        add(
            45, "Kaufland 2-Zeilen Produktname + Rabatt", "Kaufland", 8.58,
            listOf(
                ExpectedItem("Katzenstreu", 1, 6.99),
                ExpectedItem("Rabatt", 1, -1.40, true),
                ExpectedItem("Brot", 1, 2.99)
            ),
            """
            Kaufland
            K-Classic Ultra
            Katzenstreu 10L               6,99 B
            -20% Rabatt                  -1,40 B
            Bauernbrot frisch             2,99 A
            SUMME EUR                     8,58
            """
        )

        add(
            46, "Kaufland langer TSE + Visa + MwSt Block", "Kaufland", 5.55,
            listOf(
                ExpectedItem("Eis", 1, 3.55),
                ExpectedItem("Waffeln", 1, 2.00)
            ),
            """
            Kaufland
            Vanilleeis 1000ml             3,55 A
            Eiswaffeln                    2,00 A
            Summe                         5,55
            VISA Debit Kontaktlos         5,55
            Steuer %   Netto   Steuer   Brutto
            A 7,00%    5,19     0,36     5,55
            TSE-Start 2026-12-28T14:20:01Z
            TSE-Ende  2026-12-28T14:20:15Z
            Seriennummer Kasse 0192837465
            """
        )

        add(
            47, "Kaufland OCR O/l Fehler", "Kaufland", 6.10,
            listOf(
                ExpectedItem("Tee", 1, 2.10),
                ExpectedItem("Honig", 1, 4.00)
            ),
            """
            Kaufland
            Kamillentee                   2,lO A
            Waldhonig                     4,OO A
            Summe                         6,lO
            """
        )

        add(
            48, "Kaufland 8-Artikel Wocheneinkauf + Rabatt + Pfand", "Kaufland", 21.45,
            listOf(
                ExpectedItem("Milch", 2, 2.30),
                ExpectedItem("Brot", 1, 2.49),
                ExpectedItem("Gouda", 1, 2.99),
                ExpectedItem("Äpfel", 1, 2.79),
                ExpectedItem("Spaghetti", 2, 1.98),
                ExpectedItem("Soße", 1, 1.65),
                ExpectedItem("Wasser", 6, 3.00),
                ExpectedItem("Pfand", 6, 1.50, true),
                ExpectedItem("Kaffee", 1, 4.75),
                ExpectedItem("Coupon", 1, -2.00, true)
            ),
            """
            Kaufland
            Vollmilch
            2 x 1,15                      2,30 A
            Mischbrot                     2,49 A
            Gouda                         2,99 A
            Äpfel                         2,79 A
            Spaghetti
            2 x 0,99                      1,98 A
            Tomatensoße                   1,65 A
            Mineralwasser
            6 x 0,50                      3,00 B
            Pfand 0,25
            6 x 0,25                      1,50 B
            Filterkaffee                  4,75 A
            Kaufland Coupon              -2,00 A
            SUMME EUR                    21,45
            """
        )

        add(
            49, "Kaufland Preiszeile unter Artikelname", "Kaufland", 4.48,
            listOf(
                ExpectedItem("Schokolade", 1, 1.49),
                ExpectedItem("Kekse", 1, 2.99)
            ),
            """
            Kaufland
            Alpenmilch Schokolade
            1,49 A
            Butterkekse Bio               2,99 A
            Summe                         4,48
            """
        )

        add(
            50, "Kaufland Leergut + Barzahlung", "Kaufland", 3.24,
            listOf(
                ExpectedItem("Sixpack Pils", 1, 4.99),
                ExpectedItem("Leergut", 1, -1.75, true)
            ),
            """
            Kaufland
            Sixpack Pils                  4,99 B
            Leergut Rückgabe             -1,75 B
            Summe                         3,24
            Bar                          10,00
            Rückgeld                      6,76
            """
        )

        // =========================================================================
        // 51–60: Netto & PENNY
        // =========================================================================
        add(
            51, "Netto Marken-Discount Standard", "Netto", 7.46,
            listOf(
                ExpectedItem("Wurst", 1, 2.49),
                ExpectedItem("Brötchen", 5, 1.95),
                ExpectedItem("Butter", 1, 3.02)
            ),
            """
            Netto Marken-Discount
            Schillerstr. 4
            Aufschnitt Wurst              2,49 A
            5 Stk Brötchen                1,95 A
            Butter                        3,02 A
            SUMME                         7,46
            """
        )

        add(
            52, "Netto App Coupon -1,00", "Netto", 5.97,
            listOf(
                ExpectedItem("Pizza", 2, 4.98),
                ExpectedItem("Salat", 1, 1.99),
                ExpectedItem("Coupon", 1, -1.00, true)
            ),
            """
            Netto
            Steinofen Pizza
            2 x 2,49                      4,98 A
            Eisbergsalat                  1,99 A
            Netto App Coupon             -1,00 A
            ZU ZAHLEN                     5,97
            """
        )

        add(
            53, "Netto 3 x Artikel + Pfand + Leergut", "Netto", 2.47,
            listOf(
                ExpectedItem("Saft", 3, 2.97),
                ExpectedItem("Pfand", 2, 0.50, true),
                ExpectedItem("Leergut", 1, -1.00, true)
            ),
            """
            Netto
            Multivitaminsaft
            3 x 0,99                      2,97 B
            Einwegpfand
            2 x 0,25                      0,50 B
            Leergut                      -1,00 B
            SUMME EUR                     2,47
            """
        )

        add(
            54, "Netto 2-Zeilen Artikelname", "Netto", 4.68,
            listOf(
                ExpectedItem("Hähnchenschenkel", 1, 3.69),
                ExpectedItem("Ketchup", 1, 0.99)
            ),
            """
            Netto Marken-Discount
            Gut Ponholz
            Hähnchenschenkel              3,69 A
            Tomaten Ketchup               0,99 A
            SUMME                         4,68
            """
        )

        add(
            55, "Netto OCR O/l Fehler", "Netto", 3.50,
            listOf(
                ExpectedItem("Zucker", 1, 1.50),
                ExpectedItem("Mehl", 2, 2.00)
            ),
            """
            Netto
            Raffinade Zucker              l,5O A
            Weizenmehl
            2 x l,OO                      2,OO A
            SUMME                         3,5O
            """
        )

        add(
            56, "PENNY Standard + EC-Karte", "PENNY", 6.27,
            listOf(
                ExpectedItem("Salami", 1, 1.99),
                ExpectedItem("Gouda", 1, 2.29),
                ExpectedItem("Brot", 1, 1.99)
            ),
            """
            PENNY Markt GmbH
            Domstraße 20, 50668 Köln
            Salami                        1,99 A
            Gouda                         2,29 A
            Brot                          1,99 A
            SUMME EUR                     6,27
            EC-KARTE                      6,27
            """
        )

        add(
            57, "PENNY -30% MHD Rabatt", "PENNY", 2.09,
            listOf(
                ExpectedItem("Hackfleisch", 1, 2.99),
                ExpectedItem("MHD Rabatt", 1, -0.90, true)
            ),
            """
            PENNY
            Hackfleisch gemischt          2,99 A
            -30% MHD Rabatt              -0,90 A
            SUMME                         2,09
            """
        )

        add(
            58, "PENNY Gewichtsobst 2-zeilig", "PENNY", 4.44,
            listOf(
                ExpectedItem("Orangen", 1, 1.95),
                ExpectedItem("Kaffee", 1, 2.49)
            ),
            """
            PENNY
            Orangen lose
            0,750 kg x 2,60 EUR/kg        1,95 A
            Kaffee Pads                   2,49 A
            SUMME EUR                     4,44
            """
        )

        add(
            59, "PENNY Payback & Girocard Footer Trap", "PENNY", 5.48,
            listOf(
                ExpectedItem("Chips", 2, 3.58),
                ExpectedItem("Cola", 1, 1.65),
                ExpectedItem("Pfand", 1, 0.25, true)
            ),
            """
            PENNY
            Kartoffelchips
            2 x 1,79                      3,58 A
            Cola 1,5L                     1,65 B
            Pfand                         0,25 B
            SUMME EUR                     5,48
            GIROCARD                      5,48
            PAYBACK PUNKTE                2
            MwSt 7% 0,23 / 19% 0,30
            """
        )

        add(
            60, "PENNY OCR l,5O / O,85", "PENNY", 2.35,
            listOf(
                ExpectedItem("Salzstangen", 1, 1.50),
                ExpectedItem("Senf", 1, 0.85)
            ),
            """
            PENNY
            Salzstangen                   l,5O A
            Mittelscharfer Senf           O,85 A
            SUMME                         2,35
            """
        )

        // =========================================================================
        // 61–70: Drogerie (dm, Rossmann, Müller)
        // =========================================================================
        add(
            61, "dm-drogerie markt Punkt-Dezimal", "dm-drogerie markt", 12.49,
            listOf(
                ExpectedItem("Shampoo", 1, 3.45),
                ExpectedItem("Zahnpasta", 1, 1.99),
                ExpectedItem("Duschgel", 1, 2.55),
                ExpectedItem("Sonnencreme", 1, 4.50)
            ),
            """
            dm-drogerie markt
            Kaiserstr. 19
            Shampoo Sensitiv              3.45 B
            Zahnpasta                     1.99 B
            Duschgel                      2.55 B
            Sonnencreme LSF 50            4.50 B
            KARTE EUR                    12.49
            03.07.2026 09:20
            """,
            date = "03.07.2026"
        )

        add(
            62, "dm Payback Coupon -2,00", "dm-drogerie markt", 8.95,
            listOf(
                ExpectedItem("Windeln", 1, 8.95),
                ExpectedItem("Feuchttücher", 2, 2.00),
                ExpectedItem("Coupon", 1, -2.00, true)
            ),
            """
            dm-drogerie markt
            Babylove Windeln              8,95 B
            Feuchttücher
            2 x 1,00                      2,00 B
            Payback Coupon               -2,00 B
            SUMME EUR                     8,95
            """
        )

        add(
            63, "dm 2 x Artikel + 2-Zeilen Name", "dm-drogerie markt", 10.85,
            listOf(
                ExpectedItem("Spülung", 2, 6.90),
                ExpectedItem("Handcreme", 1, 3.95)
            ),
            """
            dm-drogerie markt
            Balea Shampoo & Spülung
            2 x 3,45                      6,90 B
            Alverde Naturkosmetik
            Handcreme Granatapfel         3,95 B
            SUMME                        10,85
            """
        )

        add(
            64, "dm Katzenfutter + Streu", "dm-drogerie markt", 9.95,
            listOf(
                ExpectedItem("Katzenfutter", 5, 3.00),
                ExpectedItem("Katzenstreu", 1, 6.95)
            ),
            """
            dm-drogerie markt
            Dein Bestes Katzenfutter
            5 x 0,60                      3,00 A
            Dein Bestes Katzenstreu       6,95 B
            SUMME EUR                     9,95
            """
        )

        add(
            65, "Rossmann 10% App Coupon", "Rossmann", 16.65,
            listOf(
                ExpectedItem("Waschmittel", 1, 8.50),
                ExpectedItem("Eau de Toilette", 1, 10.00),
                ExpectedItem("Coupon", 1, -1.85, true)
            ),
            """
            ROSSMANN Drogeriemarkt
            Isernhägener Str. 16
            Domol Waschmittel             8,50 B
            Eau de Toilette              10,00 B
            10% App Coupon               -1,85 B
            SUMME EUR                    16,65
            EC-KARTE                     16,65
            """
        )

        add(
            66, "Rossmann 3 Stk x Einzelpreis", "Rossmann", 5.80,
            listOf(
                ExpectedItem("Taschentücher", 3, 2.85),
                ExpectedItem("Seife", 1, 2.95)
            ),
            """
            Rossmann
            Tempo Taschentücher
            3 Stk x 0,95                  2,85 B
            Flüssigseife                  2,95 B
            ZU ZAHLEN                     5,80
            """
        )

        add(
            67, "Rossmann Pfand + Leergut", "Rossmann", 2.49,
            listOf(
                ExpectedItem("Smoothie", 1, 2.49),
                ExpectedItem("Pfand", 1, 0.25, true),
                ExpectedItem("Leergut", 1, -0.25, true)
            ),
            """
            Rossmann
            Bio Smoothie                  2,49 A
            Pfand                         0,25 B
            Leergut                      -0,25 B
            SUMME                         2,49
            """
        )

        add(
            68, "Müller Standard + Aktionsrabatt", "Müller", 13.49,
            listOf(
                ExpectedItem("Lego", 1, 14.99),
                ExpectedItem("Aktionsrabatt", 1, -1.50, true)
            ),
            """
            Müller Ltd. & Co. KG
            Albstr. 92, 89081 Ulm
            Lego Technic Set             14,99 B
            Aktionsrabatt                -1,50 B
            GESAMTBETRAG                 13,49
            """
        )

        add(
            69, "Müller 2 x Artikel + Bar/Rückgeld", "Müller", 9.98,
            listOf(
                ExpectedItem("Duschgel", 2, 9.98)
            ),
            """
            Müller
            Nivea Duschgel
            2 x 4,99                      9,98 B
            SUMME EUR                     9,98
            BAR GEGEBEN                  10,00
            RÜCKGELD                      0,02
            """
        )

        add(
            70, "dm OCR O,95 / l4,8O + Händlerbeleg", "dm-drogerie markt", 15.75,
            listOf(
                ExpectedItem("Wattestäbchen", 1, 0.95),
                ExpectedItem("Gesichtscreme", 1, 14.80)
            ),
            """
            dm-drogerie markt
            Wattestäbchen                 O,95 B
            Gesichtscreme Bio            l4,8O B
            SUMME EUR                    l5,75
            KUNDENBELEG
            EC-KARTE                     l5,75
            Terminal 12345678
            """
        )

        // =========================================================================
        // 71–80: Baumarkt & Möbel (OBI, BAUHAUS, HORNBACH, toom, IKEA)
        // =========================================================================
        add(
            71, "OBI 4 Stk x Einzelpreis", "OBI", 23.95,
            listOf(
                ExpectedItem("Blumenerde", 4, 14.00),
                ExpectedItem("Dünger", 1, 9.95)
            ),
            """
            OBI Heimwerkermarkt
            Albert-Einstein-Str. 7
            Blumenerde 40L
            4 Stk x 3,50                 14,00 B
            Universaldünger               9,95 B
            SUMME EUR                    23,95
            """
        )

        add(
            72, "BAUHAUS 2-Zeilen Artikel + Rabatt", "BAUHAUS", 44.95,
            listOf(
                ExpectedItem("Wandfarbe", 1, 49.95),
                ExpectedItem("Rabatt", 1, -5.00, true)
            ),
            """
            BAUHAUS Fachcentrum
            Alpina Weiß
            Wandfarbe 10 Liter           49,95 B
            Rabatt Aktion                -5,00 B
            GESAMT                       44,95
            """
        )

        add(
            73, "HORNBACH 2 x Holzbrett", "HORNBACH", 25.90,
            listOf(
                ExpectedItem("Fichtenbrett", 2, 25.90)
            ),
            """
            HORNBACH Baumarkt
            Fichtenbrett gehobelt
            2 x 12,95                    25,90 B
            ZU ZAHLEN                    25,90
            """
        )

        add(
            74, "toom Vorteilskarte Rabatt", "toom", 28.80,
            listOf(
                ExpectedItem("Bohrer", 1, 32.00),
                ExpectedItem("Rabatt", 1, -3.20, true)
            ),
            """
            toom Baumarkt
            Bosch Bohrerset              32,00 B
            Vorteilskarte Rabatt         -3,20 B
            SUMME EUR                    28,80
            """
        )

        add(
            75, "IKEA Möbel + Pfand", "IKEA", 81.24,
            listOf(
                ExpectedItem("BILLY Regal", 1, 79.00),
                ExpectedItem("Limonade", 1, 1.99),
                ExpectedItem("Pfand", 1, 0.25, true)
            ),
            """
            IKEA Deutschland GmbH
            Am Wandersmann 2
            BILLY Regal weiß             79,00 B
            Preiselbeer Limonade          1,99 B
            Pfand                         0,25 B
            TOTAL EUR                    81,24
            """
        )

        add(
            76, "OBI Großkauf mit Tausenderpunkt", "OBI", 1049.00,
            listOf(
                ExpectedItem("Rasenmäher", 1, 1049.00)
            ),
            """
            OBI Markt
            Akku Rasenmäher Pro       1.049,00 B
            GESAMTBETRAG              1.049,00
            EC-KARTE                  1.049,00
            """
        )

        add(
            77, "BAUHAUS 10 x Schrauben", "BAUHAUS", 4.90,
            listOf(
                ExpectedItem("Schrauben", 10, 4.90)
            ),
            """
            BAUHAUS
            Edelstahlschrauben M6
            10 x 0,49                     4,90 B
            SUMME                         4,90
            """
        )

        add(
            78, "HORNBACH Meterware 2-zeilig", "HORNBACH", 10.00,
            listOf(
                ExpectedItem("Kabel", 1, 10.00)
            ),
            """
            HORNBACH
            Erdkabel NYY-J 3x1,5
            2,500 m x 4,00 EUR/m         10,00 B
            SUMME EUR                    10,00
            """
        )

        add(
            79, "toom Kartenzahlung + MwSt 19% Footer Trap", "toom", 15.98,
            listOf(
                ExpectedItem("Pinsel", 2, 7.98),
                ExpectedItem("Abdeckfolie", 1, 8.00)
            ),
            """
            toom Baumarkt
            Flachpinsel
            2 x 3,99                      7,98 B
            Abdeckfolie 50qm              8,00 B
            ENDSUMME                     15,98
            KARTENZAHLUNG                15,98
            MwSt 19,00% Netto 13,43 Steuer 2,55
            """
        )

        add(
            80, "IKEA OCR l9,9O", "IKEA", 19.90,
            listOf(
                ExpectedItem("Tischlampe", 1, 19.90)
            ),
            """
            IKEA
            FADO Tischlampe              l9,9O B
            SUMME                        l9,9O
            """
        )

        // =========================================================================
        // 81–90: Tankstelle (Aral, Shell, TotalEnergies, JET, Esso, HEM)
        // =========================================================================
        add(
            81, "Aral Kraftstoff + Kaffee + ISO Datum", "Aral", 77.50,
            listOf(
                ExpectedItem("Super E10", 1, 74.60),
                ExpectedItem("Kaffee", 1, 2.90)
            ),
            """
            Aral Tankstelle
            Autobahn A3 Nord
            Super E10 42,15 L x 1,77     74,60 B
            Kaffee Crema                  2,90 B
            ZU ZAHLEN EUR                77,50
            Mastercard Kontaktlos        77,50
            2026-04-18 16:04
            """,
            date = "18.04.2026"
        )

        add(
            82, "Shell Kraftstoff + Pfand + Leergut", "Shell", 65.00,
            listOf(
                ExpectedItem("V-Power", 1, 62.50),
                ExpectedItem("Red Bull", 1, 2.50),
                ExpectedItem("Pfand", 1, 0.25, true),
                ExpectedItem("Leergut", 1, -0.25, true)
            ),
            """
            Shell Station
            Shell V-Power Racing         62,50 B
            Red Bull Dose                 2,50 B
            Pfand                         0,25 B
            Leergut                      -0,25 B
            SUMME EUR                    65,00
            """
        )

        add(
            83, "TotalEnergies Diesel + Wäsche + Rabatt", "TotalEnergies", 71.00,
            listOf(
                ExpectedItem("Diesel", 1, 60.00),
                ExpectedItem("Autowäsche", 1, 13.00),
                ExpectedItem("Rabatt", 1, -2.00, true)
            ),
            """
            TotalEnergies Tankstelle
            Diesel Excellium             60,00 B
            Autowäsche Premium           13,00 B
            Rabatt Wäsche                -2,00 B
            ZU ZAHLEN                    71,00
            """
        )

        add(
            84, "JET Kraftstoff + 2 x Getränk", "JET", 53.98,
            listOf(
                ExpectedItem("Super E5", 1, 50.00),
                ExpectedItem("Cola", 2, 3.98)
            ),
            """
            JET Tankstelle
            Super E5                     50,00 B
            Cola 0,5L
            2 x 1,99                      3,98 B
            SUMME EUR                    53,98
            """
        )

        add(
            85, "Esso 2-Zeilen Snack + Benzin", "Esso", 48.50,
            listOf(
                ExpectedItem("Super", 1, 45.00),
                ExpectedItem("Baguette", 1, 3.50)
            ),
            """
            Esso Station
            Super Bleifrei               45,00 B
            Bistro Frisch
            Baguette Salami               3,50 A
            GESAMT                       48,50
            """
        )

        add(
            86, "HEM Kraftstoff + TSE/VISA Block", "HEM", 55.20,
            listOf(
                ExpectedItem("Diesel", 1, 55.20)
            ),
            """
            HEM Tankstelle
            Diesel                       55,20 B
            SUMME EUR                    55,20
            VISA                         55,20
            TSE-Signatur 889123aa
            MwSt 19% 8,81
            """
        )

        add(
            87, "Aral 2-zeilige Liter-Kraftstoffzeile", "Aral", 68.40,
            listOf(
                ExpectedItem("Ultimate Diesel", 1, 68.40)
            ),
            """
            Aral Tankstelle
            Aral Ultimate Diesel
            38,00 L x 1,80 EUR/L         68,40 B
            ZU ZAHLEN                    68,40
            """
        )

        add(
            88, "Shell OCR 7O,5O / l,89", "Shell", 72.39,
            listOf(
                ExpectedItem("Super E10", 1, 70.50),
                ExpectedItem("Wasser", 1, 1.89)
            ),
            """
            Shell
            Super E10                    7O,5O B
            Mineralwasser                 l,89 B
            SUMME                        72,39
            """
        )

        add(
            89, "TotalEnergies ZU ZAHLEN auf Folgezeile", "TotalEnergies", 44.00,
            listOf(
                ExpectedItem("Super E10", 1, 44.00)
            ),
            """
            TotalEnergies
            Super E10                    44,00 B
            ZU ZAHLEN
            44,00 €
            """
        )

        add(
            90, "JET Gegeben 100 / Rückgeld 25,40 Trap", "JET", 74.60,
            listOf(
                ExpectedItem("Diesel", 1, 74.60)
            ),
            """
            JET Tankstelle
            Diesel                       74,60 B
            SUMME                        74,60
            BAR GEGEBEN                 100,00
            RÜCKGELD                     25,40
            """
        )

        // =========================================================================
        // 91–100: Bäckerei, Gastronomie & Apotheke
        // =========================================================================
        add(
            91, "Bäckerei 3 Stk Brötchen + Brot", "Bäckerei", 5.70,
            listOf(
                ExpectedItem("Brötchen", 3, 1.50),
                ExpectedItem("Roggenmischbrot", 1, 4.20)
            ),
            """
            Bäckerei Sonnenschein
            Mühlenstraße 3
            3 Stk Brötchen                1,50 A
            Roggenmischbrot               4,20 A
            SUMME EUR                     5,70
            """
        )

        add(
            92, "Bäckerei 2-Zeilen Kuchen + Kaffee", "Bäckerei", 6.80,
            listOf(
                ExpectedItem("Käsekuchen", 1, 3.60),
                ExpectedItem("Cappuccino", 1, 3.20)
            ),
            """
            Bäckerei Meisterhand
            Hausgemachter
            Käsekuchen Stück              3,60 A
            Cappuccino groß               3,20 B
            GESAMT                        6,80
            """
        )

        add(
            93, "Kamps 2 x Croissant + Rabatt", "Kamps", 3.70,
            listOf(
                ExpectedItem("Buttercroissant", 2, 4.20),
                ExpectedItem("Rabatt", 1, -0.50, true)
            ),
            """
            Kamps Bäckerei
            Buttercroissant
            2 x 2,10                      4,20 A
            Aktionsrabatt                -0,50 A
            SUMME                         3,70
            """
        )

        add(
            94, "BackWerk + Pfand + Pfandrückgabe", "BackWerk", 4.90,
            listOf(
                ExpectedItem("Laugenstange", 1, 1.90),
                ExpectedItem("Orangensaft", 1, 3.00),
                ExpectedItem("Pfand", 1, 0.25, true),
                ExpectedItem("Pfandrückgabe", 1, -0.25, true)
            ),
            """
            BackWerk
            Laugenstange Käse             1,90 A
            Orangensaft frisch            3,00 B
            Pfand                         0,25 B
            Pfandrückgabe                -0,25 B
            ZU ZAHLEN                     4,90
            """
        )

        add(
            95, "Gastronomie + Bar/Rückgeld", "Trattoria Bella", 28.50,
            listOf(
                ExpectedItem("Pizza Margherita", 1, 11.50),
                ExpectedItem("Pasta Carbonara", 1, 13.00),
                ExpectedItem("Mineralwasser", 1, 4.00)
            ),
            """
            Trattoria Bella
            Marktplatz 4
            Pizza Margherita             11,50 A
            Pasta Carbonara              13,00 A
            Mineralwasser 0,75L           4,00 B
            GESAMT                       28,50
            BAR GEGEBEN                  30,00
            RÜCKGELD                      1,50
            """
        )

        add(
            96, "McDonald's + Coupon -3,00", "McDonald's", 11.49,
            listOf(
                ExpectedItem("Big Mac Menü", 1, 10.49),
                ExpectedItem("McFlurry", 1, 4.00),
                ExpectedItem("Coupon", 1, -3.00, true)
            ),
            """
            McDonald's Restaurant
            Big Mac Menü                 10,49 A
            McFlurry Oreo                 4,00 A
            App Coupon                   -3,00 A
            SUMME EUR                    11,49
            """
        )

        add(
            97, "Apotheke Rezept + OTC", "Apotheke", 14.95,
            listOf(
                ExpectedItem("Zuzahlung", 1, 5.00),
                ExpectedItem("Ibuprofen", 1, 9.95)
            ),
            """
            Stern Apotheke
            Bahnhofstr. 22
            Rezept Zuzahlung              5,00 B
            Ibuprofen 400mg               9,95 B
            SUMME EUR                    14,95
            EC-KARTE                     14,95
            """
        )

        add(
            98, "Apotheke Kundenkarte Rabatt", "Apotheke", 16.50,
            listOf(
                ExpectedItem("Nasenspray", 1, 6.00),
                ExpectedItem("Hustensaft", 1, 12.00),
                ExpectedItem("Rabatt", 1, -1.50, true)
            ),
            """
            Rathaus Apotheke
            Nasenspray                    6,00 B
            Hustensaft pflanzlich        12,00 B
            Kundenkarte Rabatt           -1,50 B
            ZU ZAHLEN                    16,50
            """
        )

        add(
            99, "Apotheke 2-Zeilen Name + 2 x Preis", "Apotheke", 19.89,
            listOf(
                ExpectedItem("Magnesium", 2, 13.90),
                ExpectedItem("Halstabletten", 1, 5.99)
            ),
            """
            Sonnen Apotheke
            Magnesium Verla Direkt
            2 x 6,95                     13,90 B
            Isländisch Moos
            Halstabletten                 5,99 B
            GESAMTBETRAG                 19,89
            """
        )

        add(
            100, "Bäckerei OCR O/l + Fallback ohne Summenwort", "Bäckerei", 9.70,
            listOf(
                ExpectedItem("Roggenbrot", 1, 4.20),
                ExpectedItem("Croissant", 1, 2.10),
                ExpectedItem("Kaffee", 1, 3.40)
            ),
            """
            Bäckerei Müllerback
            Mühlenstraße 3
            Roggenbrot                    4,2O
            Croissant                     2,lO
            Kaffee to go                  3,4O
            9,7O
            Gegeben                      2O,OO
            Rückgeld                     lO,3O
            MwSt 7%                       O,63
            l9.O5.2026
            """,
            date = "19.05.2026"
        )

        return list
    }
}
