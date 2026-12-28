package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.repository.BalanceProfileRepository
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.BalanceBucket
import com.example.easylife.data.util.Balanceprofile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CategoryAndBalanceProfileUiState(
    val activeZwecke: List<ZweckEntity> = emptyList(),
    val deletedZwecke: List<ZweckEntity> = emptyList(),
    val profiles: List<Balanceprofile> = emptyList(),
    val activeProfile: Balanceprofile? = null,
    val unassignedReasons: List<String> = emptyList(),
    val needsProfileCreation: Boolean = false,
    val isLoading: Boolean = true,
    val statusMessage: String? = null
)

class BalanceProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database: EasyLifeDatabase
        get() = EasyLifeDatabase.getDatabase(appContext)
    private val transaktionRepository: TransaktionRepository
        get() = TransaktionRepository(database)
    private val balanceProfileRepository: BalanceProfileRepository
        get() = BalanceProfileRepository(appContext, database)

    private val _uiState = MutableStateFlow(CategoryAndBalanceProfileUiState())
    val uiState: StateFlow<CategoryAndBalanceProfileUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val activeZwecke = transaktionRepository.getAllZwecke()
            val deletedZwecke = transaktionRepository.getDeletedZwecke()
            val changeResult = balanceProfileRepository.checkForChanges()
            val allProfiles = balanceProfileRepository.getAllProfiles()

            _uiState.value = _uiState.value.copy(
                activeZwecke = activeZwecke,
                deletedZwecke = deletedZwecke,
                profiles = allProfiles,
                activeProfile = changeResult.activeProfile,
                unassignedReasons = changeResult.unassignedReasons,
                needsProfileCreation = changeResult.needsProfileCreation,
                isLoading = false
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun addZweck(name: String, isIncome: Boolean) {
        viewModelScope.launch {
            val success = transaktionRepository.addZweck(name, isIncome)
            _uiState.value = _uiState.value.copy(
                statusMessage = if (success) "Kategorie '$name' erstellt." else "Name ungültig oder bereits vorhanden."
            )
            refreshAll()
        }
    }

    fun updateZweck(zweck: ZweckEntity, newName: String, isIncome: Boolean) {
        viewModelScope.launch {
            try {
                val count = transaktionRepository.updateZweckCascading(zweck, newName, isIncome)
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Kategorie aktualisiert ($count Buchungen angepasst)."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    statusMessage = e.message ?: "Fehler beim Aktualisieren."
                )
            }
            refreshAll()
        }
    }

    fun deleteZweck(zweck: ZweckEntity) {
        viewModelScope.launch {
            val count = transaktionRepository.softDeleteZweckCascading(zweck)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Kategorie entfernt ($count Buchungen in Papierkorb)."
            )
            refreshAll()
        }
    }

    fun restoreZweck(zweck: ZweckEntity) {
        viewModelScope.launch {
            transaktionRepository.restoreZweck(zweck.id)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Kategorie '${zweck.benutzerdefinierterZweck?.substringBefore(':')}' wiederhergestellt."
            )
            refreshAll()
        }
    }

    suspend fun getZweckUsageCount(zweckName: String): Int {
        return transaktionRepository.getZweckUsageCount(zweckName)
    }

    fun selectProfile(profileId: Int) {
        viewModelScope.launch {
            balanceProfileRepository.setSelectedProfileId(profileId)
            _uiState.value = _uiState.value.copy(statusMessage = "Bilanzprofil $profileId ausgewählt.")
            refreshAll()
        }
    }

    fun assignReasonToBucket(fullReason: String, bucket: BalanceBucket) {
        viewModelScope.launch {
            val current = _uiState.value.activeProfile ?: return@launch
            balanceProfileRepository.assignReasonToBucket(current.id, fullReason, bucket)
            refreshAll()
        }
    }

    fun createProfileWithDefaultBuckets() {
        viewModelScope.launch {
            val activeZwecke = transaktionRepository.getAllZwecke()
            val defaults = activeZwecke.mapNotNull { it.benutzerdefinierterZweck }.associateWith { full ->
                if (full.endsWith(":Einnahmen", ignoreCase = true)) {
                    BalanceBucket.INCOME_ACCOUNT
                } else {
                    BalanceBucket.OUTCOME_ACCOUNT
                }
            }
            val created = balanceProfileRepository.createProfile(defaults, selectAfterCreate = true)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Bilanzprofil ${created.id} erstellt."
            )
            refreshAll()
        }
    }

    fun createProfileWithAssignments(assignments: Map<String, BalanceBucket>) {
        viewModelScope.launch {
            val created = balanceProfileRepository.createProfile(assignments, selectAfterCreate = true)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Bilanzprofil ${created.id} erfolgreich gespeichert."
            )
            refreshAll()
        }
    }

    fun deleteProfile(profileId: Int) {
        viewModelScope.launch {
            val deleted = balanceProfileRepository.deleteProfile(profileId)
            _uiState.value = _uiState.value.copy(
                statusMessage = if (deleted) "Bilanzprofil $profileId gelöscht." else "Profil konnte nicht gelöscht werden."
            )
            refreshAll()
        }
    }
}
