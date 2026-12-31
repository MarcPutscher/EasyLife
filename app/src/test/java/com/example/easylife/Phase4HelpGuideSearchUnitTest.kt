package com.example.easylife

import com.example.easylife.data.util.HelpCategory
import com.example.easylife.data.util.HelpDemoType
import com.example.easylife.data.util.HelpGuideRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4HelpGuideSearchUnitTest {

    @Test
    fun search_quersucheAndSynonyms_findsSearchFilterArticleFirst() {
        val directResults = HelpGuideRepository.searchArticles("Quersuche")
        assertTrue("Suche nach 'Quersuche' muss Treffer liefern", directResults.isNotEmpty())
        assertEquals("search_quersuche", directResults.first().id)

        val synonymQuerformat = HelpGuideRepository.searchArticles("Querformat")
        assertTrue("Synonym 'Querformat' muss Quersuche-Artikel finden", synonymQuerformat.any { it.id == "search_quersuche" })

        val synonymFilter = HelpGuideRepository.searchArticles("Filter")
        assertTrue("Stichwort 'Filter' muss Quersuche-Artikel finden", synonymFilter.any { it.id == "search_quersuche" })

        val synonymSuchen = HelpGuideRepository.searchArticles("Suchen")
        assertTrue("Stichwort 'Suchen' muss mindestens einen Such-Artikel finden", synonymSuchen.any { it.id == "search_quersuche" || it.id == "search_bar_suggestions" })
    }

    @Test
    fun search_everydayBeginnerTerms_returnImmediateRelevantHits() {
        val everydayTerms = mapOf(
            "wischen" to "home_budget_swipe",
            "gedrückt halten" to "styling_color_picker",
            "löschen rückgängig" to "trash_recover_or_delete",
            "monat wechseln" to "home_period_switch",
            "pdf" to "balance_charts_pdf",
            "schriftfarbe" to "styling_theme_templates",
            "umbuchung" to "booking_complementary",
            "stichtag" to "home_saldo_stichtag",
            "detailansicht" to "home_filters_sort_details",
            "sicherheitsschalter" to "booking_zweck_safety",
            "zeitversatz" to "recurring_shift_days",
            "356" to "recurring_create_1_356",
            "bilanzprofil" to "balance_7buckets_profiles",
            "backup" to "backup_export_inspect_share",
            "erste schritte" to "tip_first_steps",
            "monatsabschluss" to "tip_monthly_routine",
            "briefumschlag" to "tip_envelope_method",
            "fehlerhilfe" to "tip_troubleshoot_balance",
            "fixkosten" to "tip_plan_future_costs",
            "menüleiste" to "tip_floating_menu_guide",
            "profi-trick" to "tip_combo_search_calc",
            "durchlaufposten" to "tip_hide_single_from_balance",
            "p2" to "tip_multi_profiles_switch",
            "kassenzettel" to "booking_receipt_scanner",
            "bon" to "booking_receipt_scanner",
            "quittung" to "booking_receipt_scanner",
            "kamera" to "booking_receipt_scanner",
            "kaufland" to "booking_receipt_scanner",
            "digitaler kassenbon" to "booking_receipt_scanner",
            "fehlender artikel" to "booking_receipt_scanner",
            "aufklappen" to "tip_hidden_features_and_expandables",
            "versteckt" to "tip_hidden_features_and_expandables",
            "ausklappbar" to "home_period_switch",
            "zusätzliche infos" to "settings_extra_info",
            "eintragsanzahl" to "settings_extra_info",
            "entwickler" to "settings_extra_info",
            "icons" to "icons_auto_offline",
            "farbkreis" to "icons_custom_rules_colors",
            "icon ändern" to "icons_custom_rules_colors",
            "eigenes bild" to "icons_custom_rules_colors",
            "web-suche" to "icons_custom_rules_colors",
            "mehrere stichwörter" to "icons_custom_rules_colors",
            "nur auffällige" to "booking_receipt_scanner",
            "update" to "app_updates_one_click",
            "aktualisieren" to "app_updates_one_click",
            "vertragsübersicht" to "beta_fixed_costs_guide",
            "kündigungsfrist" to "beta_fixed_costs_reminders_guide",
            "top-händler" to "beta_spending_insights_guide",
            "zukunfts-prognose" to "beta_insights_forecast_chart_guide",
            "beleg-archiv" to "beta_receipt_archive_guide",
            "garantie" to "beta_receipt_warranty_tracking_guide",
            "widget" to "beta_widget_quick_booking_guide",
            "schnellbuchung" to "beta_quick_templates_guide",
            "app-sperre" to "beta_privacy_security_guide",
            "diskret-modus" to "beta_discrete_mode_guide",
            "auto-backup" to "beta_auto_backup_alerts_guide",
            "budget-warnung" to "beta_budget_alerts_rollover_guide"
        )

        for ((term, expectedId) in everydayTerms) {
            val hits = HelpGuideRepository.searchArticles(term)
            assertTrue("Alltagsbegriff '$term' muss Treffer liefern", hits.isNotEmpty())
            assertTrue(
                "Alltagsbegriff '$term' sollte Artikel '$expectedId' enthalten, war aber: ${hits.map { it.id }}",
                hits.any { it.id == expectedId }
            )
        }

        for (chip in HelpGuideRepository.quickChips) {
            val hits = HelpGuideRepository.searchArticles(chip)
            assertTrue("Schnell-Chip '$chip' muss Treffer liefern", hits.isNotEmpty())
        }
    }

    @Test
    fun search_multiWordAndCategoryFiltering_workAccurately() {
        val multiWord = HelpGuideRepository.searchArticles("Backup Vorschau")
        assertTrue(multiWord.any { it.id == "backup_export_inspect_share" })

        val categoryOnly = HelpGuideRepository.searchArticles("", category = HelpCategory.RECURRING_ORDERS)
        assertEquals(4, categoryOnly.size)
        assertTrue(categoryOnly.all { it.category == HelpCategory.RECURRING_ORDERS })

        val noMatch = HelpGuideRepository.searchArticles("xyznichtvorhanden123")
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun allArticles_haveCompleteBeginnerMetadataUniqueDemosAndNoEnglishJargon() {
        val articles = HelpGuideRepository.allArticles
        assertTrue("Mindestens 30 Hilfe-Artikel erwartet, gefunden: ${articles.size}", articles.size >= 30)
        assertEquals("Jede Artikel-ID muss eindeutig sein", articles.size, articles.map { it.id }.distinct().size)

        // Jede Karte besitzt eine eigene interaktive Mini-Demo
        assertEquals(
            "Alle HelpDemoType-Varianten müssen genau den Hilfe-Karten entsprechen",
            HelpDemoType.entries.toSet(),
            articles.map { it.demoType }.toSet()
        )

        val validRoutes = setOf(
            "home",
            "balance",
            "compare",
            "trashcan",
            "settings",
            "styling_color",
            "add_order",
            "manage_categories_profiles?tab=0",
            "manage_categories_profiles?tab=1",
            "beta_fixed_costs",
            "beta_spending_insights",
            "beta_receipt_archive",
            "beta_widget_quick_actions",
            "beta_privacy_security",
            "beta_automation_settings"
        )

        val forbiddenJargonRegex = Regex("\\b(swipe|toggle|long-press|drag|sheet|wal)\\b", RegexOption.IGNORE_CASE)

        for (article in articles) {
            assertFalse("Titel fehlt bei ${article.id}", article.title.isBlank())
            assertFalse("Erklärung fehlt bei ${article.id}", article.summary.isBlank())
            assertTrue("Mindestens 3 Schritte in Schritt-für-Schritt-Anleitung bei ${article.id}", article.steps.size >= 3)
            assertTrue("Leerer Schritt bei ${article.id}", article.steps.all { it.isNotBlank() })
            assertFalse("Alltags-Beispiel fehlt bei ${article.id}", article.example.isBlank())
            assertFalse("Navigationspfad fehlt bei ${article.id}", article.navigationPath.isBlank())
            assertTrue("Keywords fehlen bei ${article.id}", article.keywords.isNotEmpty())
            assertTrue(
                "Ungültige Ziel-Route '${article.targetRoute}' bei ${article.id}",
                article.targetRoute != null && article.targetRoute in validRoutes
            )

            val visibleText = buildString {
                append(article.title).append(' ')
                append(article.summary).append(' ')
                append(article.steps.joinToString(" ")).append(' ')
                append(article.gestureTip.orEmpty()).append(' ')
                append(article.example).append(' ')
                append(article.navigationPath)
            }
            val match = forbiddenJargonRegex.find(visibleText)
            assertTrue(
                "Englischer Fachbegriff '${match?.value}' gefunden im sichtbaren Text von ${article.id}",
                match == null
            )
        }
    }

    @Test
    fun dailyTips_areValidLinkedToExistingArticlesAndJargonFree() {
        val tips = HelpGuideRepository.dailyTips
        assertTrue("Mindestens 6 Praxis-Tipps erwartet, gefunden: ${tips.size}", tips.size >= 6)
        assertEquals("Jede Tipp-ID muss eindeutig sein", tips.size, tips.map { it.id }.distinct().size)

        val articleIds = HelpGuideRepository.allArticles.map { it.id }.toSet()
        val forbiddenJargonRegex = Regex("\\b(swipe|toggle|long-press|drag|sheet|wal)\\b", RegexOption.IGNORE_CASE)

        for (tip in tips) {
            assertFalse("Tipp-Titel fehlt bei ${tip.id}", tip.title.isBlank())
            assertFalse("Tipp-Text fehlt bei ${tip.id}", tip.text.isBlank())
            assertTrue(
                "Verknüpfter Artikel '${tip.linkedArticleId}' existiert nicht für Tipp ${tip.id}",
                tip.linkedArticleId in articleIds
            )
            val match = forbiddenJargonRegex.find("${tip.title} ${tip.text}")
            assertTrue(
                "Englischer Fachbegriff '${match?.value}' gefunden in Praxis-Tipp ${tip.id}",
                match == null
            )
        }
    }
}
