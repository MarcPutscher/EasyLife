package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.StylingprofileEntity
import com.example.easylife.data.repository.StylingProfileRepository
import com.example.easylife.data.util.StylingPreset
import com.example.easylife.data.util.StylingProfileConverter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StylingColorUiState(
    val profiles: List<StylingprofileEntity> = emptyList(),
    val activeProfileId: Int = -1,
    val draftColors: Map<String, String> = StylingProfileConverter.defaultColors(),
    val isUsingCustomColors: Boolean = false,
    val statusMessage: String? = null
)

class StylingColorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository: StylingProfileRepository
        get() = StylingProfileRepository(
            context = appContext,
            database = EasyLifeDatabase.getDatabase(appContext)
        )

    private val _uiState = MutableStateFlow(StylingColorUiState())
    val uiState: StateFlow<StylingColorUiState> = _uiState.asStateFlow()

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        viewModelScope.launch {
            val (activeId, loadedColors) = repository.loadActiveOrFirstProfile()
            val allProfiles = repository.getAllProfiles()
            val merged = StylingProfileConverter.defaultColors().toMutableMap().apply {
                putAll(loadedColors)
            }
            _uiState.value = _uiState.value.copy(
                profiles = allProfiles,
                activeProfileId = activeId,
                draftColors = merged,
                isUsingCustomColors = activeId > 0 || loadedColors.isNotEmpty()
            )
        }
    }

    fun selectProfile(profileId: Int) {
        viewModelScope.launch {
            val loaded = repository.selectProfile(profileId)
            if (loaded != null) {
                val merged = StylingProfileConverter.defaultColors().toMutableMap().apply {
                    putAll(loaded)
                }
                _uiState.value = _uiState.value.copy(
                    activeProfileId = profileId,
                    draftColors = merged,
                    isUsingCustomColors = true,
                    statusMessage = "Stylingprofil #$profileId wurde geladen."
                )
            }
        }
    }

    fun updateDraftColor(key: String, hexInput: String) {
        val normalized = StylingProfileConverter.normalizeHex(hexInput) ?: return
        val updated = _uiState.value.draftColors.toMutableMap().apply {
            put(key, normalized)
        }
        repository.applyLivePreview(updated)
        _uiState.value = _uiState.value.copy(
            draftColors = updated,
            isUsingCustomColors = true
        )
    }

    fun applyPreset(preset: StylingPreset) {
        val updated = StylingProfileConverter.defaultColors().toMutableMap().apply {
            putAll(preset.colors)
        }
        repository.applyLivePreview(updated)
        _uiState.value = _uiState.value.copy(
            draftColors = updated,
            isUsingCustomColors = true,
            statusMessage = "Vorlage '${preset.name}' angewendet (zum dauerhaften Sichern bitte speichern)."
        )
    }

    fun saveIntoCurrentProfile() {
        viewModelScope.launch {
            val currentId = _uiState.value.activeProfileId.takeIf { it > 0 }
            val savedId = repository.saveProfile(_uiState.value.draftColors, updateProfileId = currentId)
            val allProfiles = repository.getAllProfiles()
            _uiState.value = _uiState.value.copy(
                profiles = allProfiles,
                activeProfileId = savedId,
                isUsingCustomColors = true,
                statusMessage = "Einstellungen in Stylingprofil #$savedId gespeichert."
            )
        }
    }

    fun saveAsNewProfile() {
        viewModelScope.launch {
            val savedId = repository.saveProfile(_uiState.value.draftColors, updateProfileId = null)
            val allProfiles = repository.getAllProfiles()
            _uiState.value = _uiState.value.copy(
                profiles = allProfiles,
                activeProfileId = savedId,
                isUsingCustomColors = true,
                statusMessage = "Neues Stylingprofil #$savedId erstellt und aktiviert."
            )
        }
    }

    fun deleteProfile(profileId: Int) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            val allProfiles = repository.getAllProfiles()
            val newActiveId = repository.getActiveProfileId()
            _uiState.value = _uiState.value.copy(
                profiles = allProfiles,
                activeProfileId = newActiveId,
                isUsingCustomColors = newActiveId > 0,
                statusMessage = "Stylingprofil #$profileId wurde gelöscht."
            )
        }
    }

    fun resetToMaterialDefault() {
        repository.resetToMaterialDefault()
        _uiState.value = _uiState.value.copy(
            activeProfileId = -1,
            draftColors = StylingProfileConverter.defaultColors(),
            isUsingCustomColors = false,
            statusMessage = "Auf Material-3-Standard zurückgesetzt."
        )
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }
}
