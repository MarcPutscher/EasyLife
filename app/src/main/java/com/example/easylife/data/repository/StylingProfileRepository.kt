package com.example.easylife.data.repository

import android.content.Context
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.StylingprofileEntity
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.StylingProfileConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Globaler Live-Theme-State, damit Stylingprofil-Änderungen sofort in der gesamten Compose-App greifen.
 */
object StylingThemeState {
    private val _activeColors = MutableStateFlow<Map<String, String>>(emptyMap())
    val activeColors: StateFlow<Map<String, String>> = _activeColors.asStateFlow()

    private val _activeProfileId = MutableStateFlow(-1)
    val activeProfileId: StateFlow<Int> = _activeProfileId.asStateFlow()

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val profileId = prefs.getInt(StylingProfileConverter.KEY_ACTIVE_STYLING_PROFILE, -1)
        _activeProfileId.value = profileId

        if (profileId == -1) {
            _activeColors.value = emptyMap()
            return
        }

        val loaded = LinkedHashMap<String, String>()
        for (token in StylingProfileConverter.editableTokens) {
            val saved = prefs.getString(token.key, null)
            if (!saved.isNullOrBlank()) {
                loaded[token.key] = saved
            }
        }
        _activeColors.value = loaded
    }

    fun applyInMemory(profileId: Int, colors: Map<String, String>) {
        _activeProfileId.value = profileId
        _activeColors.value = colors
    }
}

class StylingProfileRepository(
    private val context: Context,
    private val database: EasyLifeDatabase
) {
    private val dao = database.stylingprofileDao()
    private val prefs = context.applicationContext.getSharedPreferences(
        BalanceProfilePreferences.PREFS_NAME,
        Context.MODE_PRIVATE
    )

    suspend fun getAllProfiles(): List<StylingprofileEntity> = withContext(Dispatchers.IO) {
        dao.getAll()
    }

    suspend fun getProfileById(id: Int): StylingprofileEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    fun getActiveProfileId(): Int {
        return prefs.getInt(StylingProfileConverter.KEY_ACTIVE_STYLING_PROFILE, -1)
    }

    suspend fun loadActiveOrFirstProfile(): Pair<Int, Map<String, String>> = withContext(Dispatchers.IO) {
        val savedId = getActiveProfileId()
        if (savedId > 0) {
            val existing = dao.getById(savedId)
            if (existing != null) {
                val colors = StylingProfileConverter.deserialize(existing.colors)
                persistPreferences(existing.id, colors)
                StylingThemeState.applyInMemory(existing.id, colors)
                return@withContext existing.id to colors
            }
        }

        // Standard: Material 3 (kein Profil erzwungen, wenn -1)
        val cached = StylingThemeState.activeColors.value
        savedId to cached
    }

    suspend fun selectProfile(profileId: Int): Map<String, String>? = withContext(Dispatchers.IO) {
        val entity = dao.getById(profileId) ?: return@withContext null
        val colors = StylingProfileConverter.deserialize(entity.colors)
        persistPreferences(entity.id, colors)
        StylingThemeState.applyInMemory(entity.id, colors)
        colors
    }

    suspend fun saveProfile(colors: Map<String, String>, updateProfileId: Int? = null): Int = withContext(Dispatchers.IO) {
        val serialized = StylingProfileConverter.serialize(colors)
        val savedId = if (updateProfileId != null && updateProfileId > 0) {
            val existing = dao.getById(updateProfileId)
            if (existing != null) {
                dao.update(existing.copy(colors = serialized))
                existing.id
            } else {
                dao.insert(StylingprofileEntity(id = 0, colors = serialized)).toInt()
            }
        } else {
            dao.insert(StylingprofileEntity(id = 0, colors = serialized)).toInt()
        }

        persistPreferences(savedId, colors)
        StylingThemeState.applyInMemory(savedId, colors)
        savedId
    }

    suspend fun deleteProfile(profileId: Int) = withContext(Dispatchers.IO) {
        dao.deleteById(profileId)
        if (getActiveProfileId() == profileId) {
            resetToMaterialDefault()
        }
    }

    fun applyLivePreview(colors: Map<String, String>) {
        val currentId = getActiveProfileId()
        StylingThemeState.applyInMemory(currentId, colors)
    }

    fun resetToMaterialDefault() {
        val editor = prefs.edit()
        editor.putInt(StylingProfileConverter.KEY_ACTIVE_STYLING_PROFILE, -1)
        for (token in StylingProfileConverter.editableTokens) {
            editor.remove(token.key)
        }
        editor.apply()
        StylingThemeState.applyInMemory(-1, emptyMap())
    }

    private fun persistPreferences(profileId: Int, colors: Map<String, String>) {
        val editor = prefs.edit()
        editor.putInt(StylingProfileConverter.KEY_ACTIVE_STYLING_PROFILE, profileId)
        for ((key, value) in colors) {
            editor.putString(key, value)
        }
        editor.apply()
    }
}
