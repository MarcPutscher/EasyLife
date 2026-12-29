package com.example.easylife.data.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BalanceProfilePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSelectedBalanceProfileId(): Int {
        return prefs.getInt(KEY_BALANCE_PROFILE, 0)
    }

    fun setSelectedBalanceProfileId(profileId: Int) {
        prefs.edit().putInt(KEY_BALANCE_PROFILE, profileId).apply()
    }

    companion object {
        const val PREFS_NAME = "EasyLifePreferences"
        // Bewusst 1:1 Legacy-Key ohne 'a' aus Balance_PageModel.cs / Compare_PageModel.cs
        const val KEY_BALANCE_PROFILE = "Blanceprofile"
    }
}

/**
 * Globaler Live-Schalter für „Zusätzliche Infos“ (technische/Entwickler-Infos wie
 * Eintrags- & Themenzähler, Datenbank-Statistiken, Metadaten, Regelzähler oder OCR-Rohtext).
 * Standardmäßig AUS (false), damit die App im Alltag möglichst ruhig und übersichtlich bleibt.
 */
object ExtraInfoState {
    const val KEY_SHOW_EXTRA_INFO = "Show_Extra_Info"

    private val _showExtraInfo = MutableStateFlow(false)
    val showExtraInfo: StateFlow<Boolean> = _showExtraInfo.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        _showExtraInfo.value = prefs.getBoolean(KEY_SHOW_EXTRA_INFO, false)
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun setShowExtraInfo(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putBoolean(KEY_SHOW_EXTRA_INFO, enabled).apply()
        _showExtraInfo.value = enabled
        initialized = true
    }
}
