package com.example.easylife.data.util

import android.content.Context
import android.content.SharedPreferences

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
