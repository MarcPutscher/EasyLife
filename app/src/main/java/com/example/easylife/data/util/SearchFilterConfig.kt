package com.example.easylife.data.util

import android.content.SharedPreferences

/**
 * 1:1 Port der 7 Suchfilter-Schalter aus Filter_Popup.xaml.cs inkl. exakter Preferences-Keys.
 */
data class SearchFilterConfig(
    val searchBetrag: Boolean = false,
    val searchNotiz: Boolean = false,
    val searchZweck: Boolean = false,
    val searchDatum: Boolean = false,
    val searchTransaktionId: Boolean = false,
    val searchAuftragsId: Boolean = false,
    val quersuche: Boolean = false
) {
    /** Exakt wie Filter_Activity in Filter_Popup.xaml.cs */
    val isFilterActive: Boolean
        get() = searchBetrag || searchNotiz || searchZweck || searchDatum ||
            searchTransaktionId || searchAuftragsId || quersuche

    val hasAnyFieldFilter: Boolean
        get() = searchBetrag || searchNotiz || searchZweck || searchDatum ||
            searchTransaktionId || searchAuftragsId

    /**
     * Wenn kein spezifischer Feld-Schalter aktiv ist, werden standardmäßig alle 6 Felder durchsucht.
     * Sobald mindestens ein Feld-Schalter aktiv ist, werden nur die aktivierten Felder durchsucht.
     */
    fun effectiveSearchBetrag(): Boolean = !hasAnyFieldFilter || searchBetrag
    fun effectiveSearchNotiz(): Boolean = !hasAnyFieldFilter || searchNotiz
    fun effectiveSearchZweck(): Boolean = !hasAnyFieldFilter || searchZweck
    fun effectiveSearchDatum(): Boolean = !hasAnyFieldFilter || searchDatum
    fun effectiveSearchTransaktionId(): Boolean = !hasAnyFieldFilter || searchTransaktionId
    fun effectiveSearchAuftragsId(): Boolean = !hasAnyFieldFilter || searchAuftragsId

    companion object {
        const val KEY_TRANSAKTION_ID = "Search_For_Transaktion_ID"
        const val KEY_AUFTRAGS_ID = "Search_For_Auftrags_ID"
        const val KEY_DATUM = "Search_For_Datum"
        const val KEY_ZWECK = "Search_For_Zweck"
        const val KEY_NOTIZ = "Search_For_Notiz"
        const val KEY_BETRAG = "Search_For_Betrag"
        const val KEY_QUERSUCHE = "Quersuche"
        const val KEY_FILTER_ACTIVITY = "Filter_Activity"

        fun loadFrom(prefs: SharedPreferences): SearchFilterConfig {
            return SearchFilterConfig(
                searchTransaktionId = prefs.getBoolean(KEY_TRANSAKTION_ID, false),
                searchAuftragsId = prefs.getBoolean(KEY_AUFTRAGS_ID, false),
                searchDatum = prefs.getBoolean(KEY_DATUM, false),
                searchZweck = prefs.getBoolean(KEY_ZWECK, false),
                searchNotiz = prefs.getBoolean(KEY_NOTIZ, false),
                searchBetrag = prefs.getBoolean(KEY_BETRAG, false),
                quersuche = prefs.getBoolean(KEY_QUERSUCHE, false)
            )
        }

        fun saveTo(prefs: SharedPreferences, config: SearchFilterConfig) {
            prefs.edit()
                .putBoolean(KEY_TRANSAKTION_ID, config.searchTransaktionId)
                .putBoolean(KEY_AUFTRAGS_ID, config.searchAuftragsId)
                .putBoolean(KEY_DATUM, config.searchDatum)
                .putBoolean(KEY_ZWECK, config.searchZweck)
                .putBoolean(KEY_NOTIZ, config.searchNotiz)
                .putBoolean(KEY_BETRAG, config.searchBetrag)
                .putBoolean(KEY_QUERSUCHE, config.quersuche)
                .putBoolean(KEY_FILTER_ACTIVITY, config.isFilterActive)
                .apply()
        }
    }
}
