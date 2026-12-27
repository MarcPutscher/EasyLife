package com.example.easylife.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.CategoryEntity
import com.example.easylife.data.entity.ToDoItemEntity
import com.example.easylife.data.repository.ToDoCreateResult
import com.example.easylife.data.repository.ToDoGrouper
import com.example.easylife.data.repository.ToDoRepository
import com.example.easylife.data.repository.ToDoSection
import com.example.easylife.data.util.BalanceProfilePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

data class ToDoUiState(
    val sections: List<ToDoSection> = emptyList(),
    val deletedItems: List<ToDoItemEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: Int? = null,
    val showCompleted: Boolean = false,
    val showDeletedView: Boolean = false,
    val searchQuery: String = "",
    val openCount: Int = 0,
    val doneCount: Int = 0
)

class ToDoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = EasyLifeDatabase.getDatabase(application)
    private val repository = ToDoRepository(database)
    private val prefs = application.getSharedPreferences(BalanceProfilePreferences.PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedCategoryId = MutableStateFlow<Int?>(null)
    private val _showCompleted = MutableStateFlow(prefs.getBoolean(KEY_SHOW_COMPLETED, false))
    private val _showDeletedView = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val uiState: StateFlow<ToDoUiState> = combine(
        repository.observeActiveToDos(),
        repository.observeDeletedToDos(),
        repository.observeCategories(),
        combine(_selectedCategoryId, _showCompleted, _showDeletedView, _searchQuery) { catId, showDone, showDel, query ->
            FilterParams(catId, showDone, showDel, query)
        }
    ) { active, deleted, categories, filter ->
        val sections = ToDoGrouper.groupActiveToDos(
            items = active,
            showCompleted = filter.showCompleted,
            selectedCategoryId = filter.selectedCategoryId,
            searchQuery = filter.searchQuery
        )
        ToDoUiState(
            sections = sections,
            deletedItems = deleted,
            categories = categories,
            selectedCategoryId = filter.selectedCategoryId,
            showCompleted = filter.showCompleted,
            showDeletedView = filter.showDeletedView,
            searchQuery = filter.searchQuery,
            openCount = active.count { it.isDone != true },
            doneCount = active.count { it.isDone == true }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ToDoUiState())

    private data class FilterParams(
        val selectedCategoryId: Int?,
        val showCompleted: Boolean,
        val showDeletedView: Boolean,
        val searchQuery: String
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(categoryId: Int?) {
        _selectedCategoryId.value = categoryId
    }

    fun toggleShowCompleted() {
        val next = !_showCompleted.value
        _showCompleted.value = next
        prefs.edit().putBoolean(KEY_SHOW_COMPLETED, next).apply()
    }

    fun toggleDeletedView() {
        _showDeletedView.value = !_showDeletedView.value
    }

    fun saveToDo(
        existing: ToDoItemEntity?,
        title: String,
        note: String?,
        reminderDate: Date?,
        isImportant: Boolean,
        categoryId: Int
    ) {
        viewModelScope.launch {
            if (existing == null) {
                when (repository.createToDo(title, note, reminderDate, isImportant, categoryId)) {
                    is ToDoCreateResult.Success -> _statusMessage.value = "To-Do erstellt."
                    ToDoCreateResult.EmptyTitle -> _statusMessage.value = "Bitte einen Titel eingeben."
                    ToDoCreateResult.DuplicateTitle -> _statusMessage.value = "Ein To-Do mit diesem Titel existiert bereits."
                }
            } else {
                val ok = repository.updateToDo(existing, title, note, reminderDate, isImportant, categoryId)
                _statusMessage.value = if (ok) "To-Do gespeichert." else "Bitte einen Titel eingeben."
            }
        }
    }

    fun toggleDone(item: ToDoItemEntity) {
        viewModelScope.launch {
            repository.toggleDone(item.id, item.isDone != true)
        }
    }

    fun toggleImportant(item: ToDoItemEntity) {
        viewModelScope.launch {
            repository.toggleImportant(item.id, item.isImportant != true)
        }
    }

    fun softDelete(item: ToDoItemEntity) {
        viewModelScope.launch {
            repository.softDeleteToDo(item.id)
            _statusMessage.value = "'${item.toDo ?: "To-Do"}' in Papierkorb verschoben."
        }
    }

    fun restore(item: ToDoItemEntity) {
        viewModelScope.launch {
            repository.restoreToDo(item.id)
            _statusMessage.value = "'${item.toDo ?: "To-Do"}' wiederhergestellt."
        }
    }

    fun permanentDelete(item: ToDoItemEntity) {
        viewModelScope.launch {
            repository.permanentDeleteToDo(item.id)
            _statusMessage.value = "To-Do dauerhaft gelöscht."
        }
    }

    fun emptyDeleted() {
        viewModelScope.launch {
            repository.emptyDeletedToDos()
            _statusMessage.value = "To-Do-Papierkorb geleert."
        }
    }

    fun createCategory(title: String) {
        viewModelScope.launch {
            val id = repository.createCategory(title)
            if (id > 0) {
                _statusMessage.value = "Liste '$title' erstellt."
            }
        }
    }

    companion object {
        // Legacy-Key aus To_Do_Home_PageModel.cs
        const val KEY_SHOW_COMPLETED = "To-Do Home Show Completed"
    }
}
