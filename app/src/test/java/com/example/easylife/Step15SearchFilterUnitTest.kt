package com.example.easylife

import com.example.easylife.data.util.SearchFilterConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Step15SearchFilterUnitTest {

    @Test
    fun legacyFilterKeys_matchFilterPopupExactStrings() {
        assertEquals("Search_For_Transaktion_ID", SearchFilterConfig.KEY_TRANSAKTION_ID)
        assertEquals("Search_For_Auftrags_ID", SearchFilterConfig.KEY_AUFTRAGS_ID)
        assertEquals("Search_For_Datum", SearchFilterConfig.KEY_DATUM)
        assertEquals("Search_For_Zweck", SearchFilterConfig.KEY_ZWECK)
        assertEquals("Search_For_Notiz", SearchFilterConfig.KEY_NOTIZ)
        assertEquals("Search_For_Betrag", SearchFilterConfig.KEY_BETRAG)
        assertEquals("Quersuche", SearchFilterConfig.KEY_QUERSUCHE)
        assertEquals("Filter_Activity", SearchFilterConfig.KEY_FILTER_ACTIVITY)
    }

    @Test
    fun defaultConfig_searchesAllFieldsAndIsNotMarkedActive() {
        val cfg = SearchFilterConfig()
        assertFalse(cfg.isFilterActive)
        assertFalse(cfg.hasAnyFieldFilter)
        assertTrue(cfg.effectiveSearchBetrag())
        assertTrue(cfg.effectiveSearchNotiz())
        assertTrue(cfg.effectiveSearchZweck())
        assertTrue(cfg.effectiveSearchDatum())
        assertTrue(cfg.effectiveSearchTransaktionId())
        assertTrue(cfg.effectiveSearchAuftragsId())
    }

    @Test
    fun singleFieldToggle_restrictsSearchToSelectedFieldOnly() {
        val onlyNotiz = SearchFilterConfig(searchNotiz = true)
        assertTrue(onlyNotiz.isFilterActive)
        assertTrue(onlyNotiz.hasAnyFieldFilter)
        assertTrue(onlyNotiz.effectiveSearchNotiz())
        assertFalse(onlyNotiz.effectiveSearchZweck())
        assertFalse(onlyNotiz.effectiveSearchBetrag())
        assertFalse(onlyNotiz.effectiveSearchDatum())
        assertFalse(onlyNotiz.effectiveSearchTransaktionId())
        assertFalse(onlyNotiz.effectiveSearchAuftragsId())
    }

    @Test
    fun quersucheOnly_marksFilterActiveWhileKeepingAllFieldsSearchable() {
        val quer = SearchFilterConfig(quersuche = true)
        assertTrue(quer.isFilterActive)
        assertFalse(quer.hasAnyFieldFilter)
        assertTrue(quer.effectiveSearchZweck())
        assertTrue(quer.effectiveSearchNotiz())
    }
}
