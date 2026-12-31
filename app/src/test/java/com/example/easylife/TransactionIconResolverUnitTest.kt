package com.example.easylife

import com.example.easylife.data.util.TransactionIconResolver
import com.example.easylife.data.util.TransactionIconType
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionIconResolverUnitTest {

    @Test
    fun einkaufMitKauflandNotiz_liefertKauflandIcon() {
        assertEquals(
            TransactionIconType.BRAND_KAUFLAND,
            TransactionIconResolver.resolve("Einkauf", "Kaufland: 2x Milch, Brot", isExpense = true)
        )
        assertEquals(
            TransactionIconType.BRAND_REWE,
            TransactionIconResolver.resolve("Einkauf:Ausgaben", "Einkauf bei REWE", isExpense = true)
        )
        assertEquals(
            TransactionIconType.BRAND_LIDL,
            TransactionIconResolver.resolve("Einkauf", "LIDL Wochenend-Einkauf", isExpense = true)
        )
    }

    @Test
    fun tiere_liefertKatzenIcon_auchBeiSupermarktNotiz() {
        assertEquals(
            TransactionIconType.TOPIC_CAT_PETS,
            TransactionIconResolver.resolve("Tiere", null, isExpense = true)
        )
        // Split-Bon bei Kaufland: Zweck "Tiere" behält Katze statt Supermarkt-Logo
        assertEquals(
            TransactionIconType.TOPIC_CAT_PETS,
            TransactionIconResolver.resolve("Tiere", "Kaufland: 1x Katzenstreu", isExpense = true)
        )
        // Fachhändler Fressnapf passt zur Domäne Tiere
        assertEquals(
            TransactionIconType.BRAND_FRESSNAPF,
            TransactionIconResolver.resolve("Tiere", "Fressnapf Futter", isExpense = true)
        )
    }

    @Test
    fun spezifischeMarkenUndThemen_werdenKorrektErkannt() {
        assertEquals(
            TransactionIconType.BRAND_DEUTSCHE_POST,
            TransactionIconResolver.resolve("Sonstiges", "Deutsche Post Einschreiben", isExpense = true)
        )
        assertEquals(
            TransactionIconType.BRAND_ARAL,
            TransactionIconResolver.resolve("Tanken", "Aral Super E10", isExpense = true)
        )
        assertEquals(
            TransactionIconType.TOPIC_FUEL,
            TransactionIconResolver.resolve("Tanken", "", isExpense = true)
        )
        assertEquals(
            TransactionIconType.TOPIC_HOME_RENT,
            TransactionIconResolver.resolve("Miete", "Monatsmiete", isExpense = true)
        )
        assertEquals(
            TransactionIconType.TOPIC_SALARY_INCOME,
            TransactionIconResolver.resolve("Gehalt", "Monatslohn", isExpense = false)
        )
        assertEquals(
            TransactionIconType.TOPIC_CAT_PETS,
            TransactionIconResolver.resolve("Sonstiges", "Katzenfutter gekauft", isExpense = true)
        )
        assertEquals(
            TransactionIconType.BRAND_APOTHEKE,
            TransactionIconResolver.resolve("Gesundheit", "Sonnen-Apotheke", isExpense = true)
        )
    }

    @Test
    fun wortgrenzenSchuetzenVorFehlzuordnungUndFallbacksGreifen() {
        // "Mobilfunk" enthält "obi", darf aber NICHT OBI matchen
        assertEquals(
            TransactionIconType.TOPIC_INTERNET_PHONE,
            TransactionIconResolver.resolve("Handy", "Mobilfunk Tarif", isExpense = true)
        )
        // "Admin" enthält "dm", darf aber NICHT dm-Drogerie matchen
        assertEquals(
            TransactionIconType.FALLBACK_EXPENSE,
            TransactionIconResolver.resolve("Sonstiges", "Admin Eintrag", isExpense = true)
        )
        assertEquals(
            TransactionIconType.FALLBACK_INCOME,
            TransactionIconResolver.resolve("Sonstiges", "Privat Ausgleich", isExpense = false)
        )
    }

    @Test
    fun benutzerdefinierteRegeln_ueberschreibenStandardInklFarbeUndZielbereich() {
        val customRules = listOf(
            com.example.easylife.data.util.CustomTransactionIconRule(
                id = "r1",
                keyword = "Tiere",
                iconKey = "mat_favorite",
                colorHex = "#8E24AA",
                target = com.example.easylife.data.util.IconRuleTarget.ZWECK_ONLY
            ),
            com.example.easylife.data.util.CustomTransactionIconRule(
                id = "r2",
                keyword = "Bäcker Müller",
                iconKey = "mat_bakery_dining",
                colorHex = "#D84315",
                target = com.example.easylife.data.util.IconRuleTarget.NOTIZ_ONLY
            )
        )

        val tiere = TransactionIconResolver.resolveVisual("Tiere", "Kaufland: Streu", true, customRules)
        assertEquals("mat_favorite", tiere.iconKey)
        assertEquals("#8E24AA", tiere.customColorHex)

        // ZWECK_ONLY darf NICHT in der Notiz matchen
        val notizTiere = TransactionIconResolver.resolveVisual("Sonstiges", "Tiere Spielzeug", true, customRules)
        assertEquals(TransactionIconType.TOPIC_CAT_PETS.key, notizTiere.iconKey)
        assertEquals(null, notizTiere.customColorHex)

        // NOTIZ_ONLY matcht in der Notiz inkl. Wunschfarbe
        val baecker = TransactionIconResolver.resolveVisual("Einkauf", "Bäcker Müller Brötchen", true, customRules)
        assertEquals("mat_bakery_dining", baecker.iconKey)
        assertEquals("#D84315", baecker.customColorHex)
    }

    @Test
    fun serialisierungUndKatalogMitUeber200EindeutigenIcons() {
        val rules = listOf(
            com.example.easylife.data.util.CustomTransactionIconRule(
                id = "id-1",
                keyword = "Bäckerei & Café",
                iconKey = "mat_local_cafe",
                colorHex = "#6D4C41",
                target = com.example.easylife.data.util.IconRuleTarget.BOTH
            ),
            com.example.easylife.data.util.CustomTransactionIconRule(
                id = "id-2",
                keyword = "Kaufland",
                iconKey = "brand_kaufland",
                colorHex = null,
                target = com.example.easylife.data.util.IconRuleTarget.NOTIZ_ONLY
            )
        )
        val raw = com.example.easylife.data.util.TransactionIconRuleState.serializeRules(rules)
        val restored = com.example.easylife.data.util.TransactionIconRuleState.deserializeRules(raw)
        assertEquals(rules, restored)

        val catalog = com.example.easylife.ui.components.TransactionIconCatalog.allIcons
        org.junit.Assert.assertTrue(
            "Mindestens 500 Offline-Icons erwartet, gefunden: ${catalog.size}",
            catalog.size >= 500
        )
        val brandCount = catalog.count {
            it.category == com.example.easylife.ui.components.IconCatalogCategory.BRANDS
        }
        org.junit.Assert.assertEquals(
            "Alle 320 Marken- & Behörden-Logos erwartet, gefunden: $brandCount",
            320,
            brandCount
        )
        val authorityVectorCount = catalog.count {
            it.category == com.example.easylife.ui.components.IconCatalogCategory.AUTHORITIES
        }
        org.junit.Assert.assertEquals(
            "Alle 13 kommunalen Behörden-Icons erwartet, gefunden: $authorityVectorCount",
            13,
            authorityVectorCount
        )
        assertEquals(
            "Alle Icon-Keys im Katalog müssen eindeutig sein",
            catalog.size,
            catalog.map { it.key }.distinct().size
        )

        // Stichproben aus den Top-50 deutschen Handelsunternehmen
        assertEquals(TransactionIconType.BRAND_ZALANDO, TransactionIconResolver.resolve("Kleidung", "Zalando Schuhe", true))
        assertEquals(TransactionIconType.BRAND_HM, TransactionIconResolver.resolve("Kleidung", "H&M Pullover", true))
        assertEquals(TransactionIconType.BRAND_OTTO, TransactionIconResolver.resolve("Einkauf", "OTTO Bestellung", true))
        assertEquals(TransactionIconType.BRAND_THALIA, TransactionIconResolver.resolve("Freizeit", "Thalia Buch", true))
        assertEquals(TransactionIconType.BRAND_DOUGLAS, TransactionIconResolver.resolve("Einkauf", "Douglas Parfüm", true))
        assertEquals(TransactionIconType.BRAND_FIELMANN, TransactionIconResolver.resolve("Gesundheit", "Fielmann Brille", true))
        assertEquals(TransactionIconType.BRAND_HORNBACH, TransactionIconResolver.resolve("Baumarkt", "Hornbach Schrauben", true))
        assertEquals(TransactionIconType.BRAND_ALNATURA, TransactionIconResolver.resolve("Einkauf", "Alnatura Bio", true))
        assertEquals(TransactionIconType.BRAND_XXXLUTZ, TransactionIconResolver.resolve("Wohnen", "XXXLutz Stuhl", true))
        assertEquals(TransactionIconType.BRAND_LIEFERANDO, TransactionIconResolver.resolve("Essen", "Lieferando Pizza", true))

        // Stichproben aus den 166 Alltagsmarken inkl. Untermarken-Priorität
        assertEquals(TransactionIconType.BRAND_NETFLIX, TransactionIconResolver.resolve("Abo", "Netflix Monatsabo", true))
        assertEquals(TransactionIconType.BRAND_SPOTIFY, TransactionIconResolver.resolve("Abo", "Spotify Duo", true))
        assertEquals(TransactionIconType.BRAND_PRIME_VIDEO, TransactionIconResolver.resolve("Abo", "Amazon Prime Video", true))
        assertEquals(TransactionIconType.BRAND_APPLE_PAY, TransactionIconResolver.resolve("Finanzen", "Apple Pay Zahlung", true))
        assertEquals(TransactionIconType.BRAND_GOOGLE_PAY, TransactionIconResolver.resolve("Finanzen", "Google Pay", true))
        assertEquals(TransactionIconType.BRAND_UBER_EATS, TransactionIconResolver.resolve("Essen", "Uber Eats Burger", true))
        assertEquals(TransactionIconType.BRAND_KLEINANZEIGEN, TransactionIconResolver.resolve("Einkauf", "eBay Kleinanzeigen Fahrrad", true))
        assertEquals(TransactionIconType.BRAND_FUTTERHAUS, TransactionIconResolver.resolve("Tiere", "Futterhaus Katzenfutter", true))
        assertEquals(TransactionIconType.BRAND_TELEKOM, TransactionIconResolver.resolve("Internet", "Telekom Festnetz", true))
        assertEquals(TransactionIconType.BRAND_ALLIANZ, TransactionIconResolver.resolve("Versicherung", "Allianz Haftpflicht", true))
        assertEquals(TransactionIconType.BRAND_TK, TransactionIconResolver.resolve("Gesundheit", "Techniker Krankenkasse Beitrag", true))
        assertEquals(TransactionIconType.BRAND_EON, TransactionIconResolver.resolve("Strom", "E.ON Abschlag", true))
        assertEquals(TransactionIconType.BRAND_ING, TransactionIconResolver.resolve("Bank", "ING Konto", true))
        assertEquals(TransactionIconType.BRAND_TRADE_REPUBLIC, TransactionIconResolver.resolve("Sparen", "Trade Republic ETF", true))
        assertEquals(TransactionIconType.BRAND_DEUTSCHE_BAHN, TransactionIconResolver.resolve("Reise", "Deutsche Bahn Ticket", true))
        assertEquals(TransactionIconType.BRAND_BMW, TransactionIconResolver.resolve("Auto", "BMW Werkstatt", true))
        assertEquals(TransactionIconType.BRAND_NIKE, TransactionIconResolver.resolve("Kleidung", "Nike Laufschuhe", true))
        assertEquals(TransactionIconType.BRAND_UPS, TransactionIconResolver.resolve("Post", "UPS Paket", true))
        assertEquals(TransactionIconType.BRAND_NIVEA, TransactionIconResolver.resolve("Kosmetik", "Nivea Creme", true))

        // Stichproben aus den 81 neuen Institutionen, Verträgen, Wohnen, Energie & Behörden
        assertEquals(TransactionIconType.BRAND_GLOBUS_BAUMARKT, TransactionIconResolver.resolve("Baumarkt", "Globus Baumarkt Farbe", true))
        assertEquals(TransactionIconType.BRAND_HUK24, TransactionIconResolver.resolve("Versicherung", "HUK24 Kfz", true))
        assertEquals(TransactionIconType.BRAND_PLAYSTATION, TransactionIconResolver.resolve("Freizeit", "PlayStation Store Spiel", true))
        assertEquals(TransactionIconType.BRAND_STEAM, TransactionIconResolver.resolve("Freizeit", "Steam Guthaben", true))
        assertEquals(TransactionIconType.BRAND_MCFIT, TransactionIconResolver.resolve("Sport", "McFIT Beitrag", true))
        assertEquals(TransactionIconType.BRAND_VONOVIA, TransactionIconResolver.resolve("Miete", "Vonovia Miete", true))
        assertEquals(TransactionIconType.BRAND_WGA_DRESDEN, TransactionIconResolver.resolve("Miete", "WGA Dresden Miete", true))
        assertEquals(TransactionIconType.BRAND_GAEDEKE, TransactionIconResolver.resolve("Miete", "Gaedeke Miete", true))
        assertEquals(TransactionIconType.BRAND_SACHSENENERGIE, TransactionIconResolver.resolve("Strom", "DREWAG Abschlag", true))
        assertEquals(TransactionIconType.BRAND_TIBBER, TransactionIconResolver.resolve("Strom", "Tibber Strom", true))
        assertEquals(TransactionIconType.BRAND_DEVK, TransactionIconResolver.resolve("Versicherung", "DEVK Hausrat", true))
        assertEquals(TransactionIconType.BRAND_SCHWAEBISCH_HALL, TransactionIconResolver.resolve("Sparen", "Schwäbisch Hall Bausparvertrag", true))
        assertEquals(TransactionIconType.BRAND_BEITRAGSSERVICE, TransactionIconResolver.resolve("Sonstiges", "Rundfunkbeitrag GEZ", true))
        assertEquals(TransactionIconType.BRAND_ELSTER, TransactionIconResolver.resolve("Steuer", "ELSTER Nachzahlung", true))
        assertEquals(TransactionIconType.BRAND_ZOLL, TransactionIconResolver.resolve("Steuer", "Zoll Kfz-Steuer", true))
        assertEquals(TransactionIconType.BRAND_FAMILIENKASSE, TransactionIconResolver.resolve("Einkommen", "Familienkasse Kindergeld", false))
        assertEquals(TransactionIconType.BRAND_STADTREINIGUNG, TransactionIconResolver.resolve("Nebenkosten", "Stadtreinigung Müllabfuhr", true))

        // Keine Fehlalarme bei deutschen Farbwörtern / kurzen Alltagswörtern
        assertEquals(TransactionIconType.TOPIC_CLOTHING, TransactionIconResolver.resolve("Kleidung", "Jacke blau", true))
        assertEquals(TransactionIconType.TOPIC_CLOTHING, TransactionIconResolver.resolve("Kleidung", "Hose braun", true))
        assertEquals(TransactionIconType.TOPIC_GROCERIES, TransactionIconResolver.resolve("Einkauf", "2x Milch", true))
        assertEquals(TransactionIconType.TOPIC_RESTAURANT, TransactionIconResolver.resolve("Essen", "Wow leckeres Abendessen", true))

        // Jede einzelne der 320 Marken muss eine lokal verpackte Offline-Logo-Ressource besitzen
        val brandTypes = TransactionIconType.entries.filter { it.name.startsWith("BRAND_") }
        org.junit.Assert.assertEquals("Exakt 320 Marken-Enums erwartet", 320, brandTypes.size)
        brandTypes.forEach { brandType ->
            org.junit.Assert.assertNotNull(
                "Fehlende Drawable-Ressource für $brandType",
                com.example.easylife.ui.components.brandDrawableRes(brandType)
            )
            org.junit.Assert.assertEquals(brandType, TransactionIconType.byKey(brandType.key))
        }
    }

    @Test
    fun multiKeywordUndMultiZweckRegelGreiftFuerAlleHinterlegtenBegriffe() {
        val parsed = com.example.easylife.data.util.TransactionIconRuleState.parseKeywords(
            " Bäcker, Kamps ; BackWerk , bäcker , x "
        )
        assertEquals(listOf("Bäcker", "Kamps", "BackWerk"), parsed)
        assertEquals(
            "Bäcker, Kamps, BackWerk",
            com.example.easylife.data.util.TransactionIconRuleState.formatKeywords(parsed)
        )

        val multiRule = com.example.easylife.data.util.CustomTransactionIconRule(
            id = "multi-1",
            keyword = "Bäcker, Kamps, BackWerk, Brötchen",
            iconKey = "mat_bakery_dining",
            colorHex = "#6D4C41",
            target = com.example.easylife.data.util.IconRuleTarget.BOTH
        )
        val rules = listOf(multiRule)

        // Serialisierung & Deserialisierung erhält alle Begriffe sauber
        val serialized = com.example.easylife.data.util.TransactionIconRuleState.serializeRules(rules)
        val restored = com.example.easylife.data.util.TransactionIconRuleState.deserializeRules(serialized)
        assertEquals(listOf("Bäcker", "Kamps", "BackWerk", "Brötchen"), restored.first().keywordsList)

        // Match über Zweck ODER über Notiz für jeden der Begriffe
        val byZweck = TransactionIconResolver.resolveVisual("Bäcker", "Frühstück", true, restored)
        assertEquals("mat_bakery_dining", byZweck.iconKey)
        assertEquals("#6D4C41", byZweck.customColorHex)

        val bySecondTerm = TransactionIconResolver.resolveVisual("Essen", "Kamps Filiale Bahnhof", true, restored)
        assertEquals("mat_bakery_dining", bySecondTerm.iconKey)

        val byThirdTerm = TransactionIconResolver.resolveVisual("Sonstiges", "BackWerk Brezel", true, restored)
        assertEquals("mat_bakery_dining", byThirdTerm.iconKey)

        // Unbeteiligte Buchung fällt weiterhin auf Standard-Erkennung zurück
        val unrelated = TransactionIconResolver.resolveVisual("Einkauf", "REWE Markt", true, restored)
        assertEquals("brand_rewe", unrelated.iconKey)
    }

    @Test
    fun customIconStorageUndWebSearchParserArbeitenDeterministisch() {
        val sampleIcons = listOf(
            com.example.easylife.data.util.CustomSavedIcon("custom_abc123", "DVB Dresden", "custom_abc123.webp"),
            com.example.easylife.data.util.CustomSavedIcon("custom_def456", "Bäcker & Café", "custom_def456.webp")
        )
        val raw = com.example.easylife.data.util.CustomIconStorage.serializeIcons(sampleIcons)
        val restored = com.example.easylife.data.util.CustomIconStorage.deserializeIcons(raw)
        assertEquals(sampleIcons, restored)
        org.junit.Assert.assertTrue(com.example.easylife.data.util.CustomIconStorage.isCustomIconKey("custom_abc123"))
        org.junit.Assert.assertFalse(com.example.easylife.data.util.CustomIconStorage.isCustomIconKey("brand_rewe"))
        assertEquals("Eigenes Icon", com.example.easylife.data.util.CustomIconStorage.sanitizeLabel("   "))
        assertEquals(4, com.example.easylife.data.util.CustomIconStorage.computeInSampleSize(2048, 2048, 512))

        // Domain-Ableitung für Web-Suche
        assertEquals(
            listOf("dvb.de"),
            com.example.easylife.data.util.CustomIconWebSearch.deriveDomainCandidates("https://www.dvb.de/de-de")
        )
        assertEquals(
            listOf("baeckereischmidt.de", "baeckereischmidt.com"),
            com.example.easylife.data.util.CustomIconWebSearch.deriveDomainCandidates("Bäckerei Schmidt")
        )

        // iTunes App-Store JSON Parsing
        val itunesJson = """
            {"results":[{"trackName":"DVB mobil - Fahrplan","artworkUrl512":"https://example.com/icon/512x512bb.jpg"}]}
        """.trimIndent()
        val itunesHits = com.example.easylife.data.util.CustomIconWebSearch.parseItunesResponse(itunesJson)
        assertEquals(1, itunesHits.size)
        assertEquals("DVB mobil", itunesHits[0].title)
        assertEquals("https://example.com/icon/256x256bb.jpg", itunesHits[0].imageUrl)

        // Wikipedia Logo JSON Parsing
        val wikiJson = """
            {"query":{"pages":{"1":{"title":"Datei:DVB_Logo.svg","imageinfo":[{"mime":"image/svg+xml","thumburl":"https://upload.wikimedia.org/dvb.png"}]}}}}
        """.trimIndent()
        val wikiHits = com.example.easylife.data.util.CustomIconWebSearch.parseWikipediaImageInfoResponse(wikiJson)
        assertEquals(1, wikiHits.size)
        assertEquals("DVB Logo", wikiHits[0].title)
        assertEquals("https://upload.wikimedia.org/dvb.png", wikiHits[0].imageUrl)
    }
}
