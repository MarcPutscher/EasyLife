package com.example.easylife

import com.example.easylife.data.util.HelpCategory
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
        assertTrue("Stichwort 'Suchen' muss Quersuche-Artikel finden", synonymSuchen.any { it.id == "search_quersuche" })
    }

    @Test
    fun search_allQuickChipsAndKeySynonyms_returnRelevantArticles() {
        for (chip in HelpGuideRepository.quickChips) {
            val hits = HelpGuideRepository.searchArticles(chip)
            assertTrue("Schnell-Chip '$chip' muss mindestens einen Artikel finden", hits.isNotEmpty())
        }

        assertEquals("complementary_booking", HelpGuideRepository.searchArticles("Umbuchung").first().id)
        assertEquals("recurring_create", HelpGuideRepository.searchArticles("Abo").first().id)
        assertEquals("home_budgets_swipe", HelpGuideRepository.searchArticles("Swipe").first().id)
        assertEquals("backup_export_preview_share", HelpGuideRepository.searchArticles("WAL").first().id)
        assertEquals("styling_profiles_hsv", HelpGuideRepository.searchArticles("HSV").first().id)
        assertEquals("compare_2stage_drilldown", HelpGuideRepository.searchArticles("Drilldown").first().id)
    }

    @Test
    fun search_multiWordAndCategoryFiltering_workAccurately() {
        val multiWord = HelpGuideRepository.searchArticles("Backup Vorschau")
        assertEquals(1, multiWord.size)
        assertEquals("backup_export_preview_share", multiWord.first().id)

        val categoryOnly = HelpGuideRepository.searchArticles("", category = HelpCategory.RECURRING_ORDERS)
        assertTrue(categoryOnly.isNotEmpty())
        assertTrue(categoryOnly.all { it.category == HelpCategory.RECURRING_ORDERS })

        val noMatch = HelpGuideRepository.searchArticles("xyznichtvorhanden123")
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun allArticles_haveCompleteMetadataAndUniqueIds() {
        val articles = HelpGuideRepository.allArticles
        assertTrue("Mindestens 10 Hilfe-Artikel erwartet", articles.size >= 10)
        assertEquals(articles.size, articles.map { it.id }.distinct().size)

        for (article in articles) {
            assertFalse("Titel fehlt bei ${article.id}", article.title.isBlank())
            assertFalse("Erklärung fehlt bei ${article.id}", article.summary.isBlank())
            assertFalse("Beispiel fehlt bei ${article.id}", article.example.isBlank())
            assertFalse("Navigationspfad fehlt bei ${article.id}", article.navigationPath.isBlank())
            assertTrue("Keywords fehlen bei ${article.id}", article.keywords.isNotEmpty())
        }
    }
}
