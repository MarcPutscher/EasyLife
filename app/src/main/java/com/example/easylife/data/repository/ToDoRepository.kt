package com.example.easylife.data.repository

import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.CategoryEntity
import com.example.easylife.data.entity.ToDoItemEntity
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date

data class ToDoSection(
    val title: String,
    val items: List<ToDoItemEntity>
)

sealed class ToDoCreateResult {
    data class Success(val id: Long) : ToDoCreateResult()
    data object EmptyTitle : ToDoCreateResult()
    data object DuplicateTitle : ToDoCreateResult()
}

object ToDoGrouper {

    fun groupActiveToDos(
        items: List<ToDoItemEntity>,
        showCompleted: Boolean,
        selectedCategoryId: Int? = null,
        searchQuery: String = "",
        today: Date = Date()
    ): List<ToDoSection> {
        val trimmedQuery = searchQuery.trim()
        val filtered = items.filter { item ->
            val matchesCat = selectedCategoryId == null || item.categoryId == selectedCategoryId
            val matchesQuery = trimmedQuery.isEmpty() ||
                (item.toDo?.contains(trimmedQuery, ignoreCase = true) == true) ||
                (item.note?.contains(trimmedQuery, ignoreCase = true) == true)
            matchesCat && matchesQuery
        }

        val todayStartTicks = DateTimeUtils.dateToTicks(today)
        val tomorrowDate = Calendar.getInstance().apply {
            time = today
            add(Calendar.DAY_OF_YEAR, 1)
        }.time
        val tomorrowStartTicks = DateTimeUtils.dateToTicks(tomorrowDate)
        val dayAfterTomorrowDate = Calendar.getInstance().apply {
            time = today
            add(Calendar.DAY_OF_YEAR, 2)
        }.time
        val dayAfterTomorrowStartTicks = DateTimeUtils.dateToTicks(dayAfterTomorrowDate)

        val openItems = filtered.filter { it.isDone != true }
        val doneItems = filtered.filter { it.isDone == true }

        val overdue = mutableListOf<ToDoItemEntity>()
        val todayList = mutableListOf<ToDoItemEntity>()
        val tomorrowList = mutableListOf<ToDoItemEntity>()
        val later = mutableListOf<ToDoItemEntity>()
        val noDate = mutableListOf<ToDoItemEntity>()

        for (item in openItems) {
            val rem = item.reminder ?: 0L
            when {
                rem <= 0L -> noDate.add(item)
                rem < todayStartTicks -> overdue.add(item)
                rem < tomorrowStartTicks -> todayList.add(item)
                rem < dayAfterTomorrowStartTicks -> tomorrowList.add(item)
                else -> later.add(item)
            }
        }

        val sections = mutableListOf<ToDoSection>()
        if (overdue.isNotEmpty()) sections.add(ToDoSection("Überfällig (Einst)", overdue))
        if (todayList.isNotEmpty()) sections.add(ToDoSection("Heute", todayList))
        if (tomorrowList.isNotEmpty()) sections.add(ToDoSection("Morgen", tomorrowList))
        if (later.isNotEmpty()) sections.add(ToDoSection("Später", later))
        if (noDate.isNotEmpty()) sections.add(ToDoSection("Kein Datum", noDate))
        if (showCompleted && doneItems.isNotEmpty()) {
            sections.add(ToDoSection("Fertig", doneItems))
        }

        return sections
    }
}

class ToDoRepository(private val database: EasyLifeDatabase) {

    private val toDoDao = database.toDoDao()
    private val categoryDao = database.categoryDao()

    fun observeActiveToDos(): Flow<List<ToDoItemEntity>> = toDoDao.observeActiveToDos()

    fun observeDeletedToDos(): Flow<List<ToDoItemEntity>> = toDoDao.observeDeletedToDos()

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    suspend fun createToDo(
        title: String,
        note: String?,
        reminderDate: Date?,
        isImportant: Boolean,
        categoryId: Int = 0
    ): ToDoCreateResult = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@withContext ToDoCreateResult.EmptyTitle

        val existing = toDoDao.findActiveByTitle(cleanTitle)
        if (existing != null) return@withContext ToDoCreateResult.DuplicateTitle

        val reminderTicks = if (reminderDate != null) DateTimeUtils.dateToTicks(reminderDate) else 0L
        val displayDate = if (reminderDate != null) DateTimeUtils.formatDatumanzeige(reminderDate) else null

        val entity = ToDoItemEntity(
            id = 0,
            toDo = cleanTitle,
            reminder = reminderTicks,
            selfDestructDate = 0L,
            datumanzeige = displayDate,
            timeanzeige = null,
            pseudoDate = displayDate,
            viewDate = displayDate,
            isImportant = isImportant,
            isRemoved = false,
            isDone = false,
            isSelect = false,
            timeSelect = false,
            note = note?.trim()?.ifBlank { null },
            categoryId = categoryId,
            itemBackgroundColor = "#e3f2ff"
        )

        ToDoCreateResult.Success(toDoDao.insert(entity))
    }

    suspend fun updateToDo(
        existing: ToDoItemEntity,
        title: String,
        note: String?,
        reminderDate: Date?,
        isImportant: Boolean,
        categoryId: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@withContext false

        val reminderTicks = if (reminderDate != null) DateTimeUtils.dateToTicks(reminderDate) else 0L
        val displayDate = if (reminderDate != null) DateTimeUtils.formatDatumanzeige(reminderDate) else null

        val updated = existing.copy(
            toDo = cleanTitle,
            note = note?.trim()?.ifBlank { null },
            reminder = reminderTicks,
            datumanzeige = displayDate,
            pseudoDate = displayDate,
            viewDate = displayDate,
            isImportant = isImportant,
            categoryId = categoryId
        )
        toDoDao.update(updated)
        true
    }

    suspend fun toggleDone(id: Int, isDone: Boolean) = withContext(Dispatchers.IO) {
        toDoDao.setDone(id, isDone)
    }

    suspend fun toggleImportant(id: Int, isImportant: Boolean) = withContext(Dispatchers.IO) {
        toDoDao.setImportant(id, isImportant)
    }

    suspend fun softDeleteToDo(id: Int) = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 30) }
        val selfDestructTicks = DateTimeUtils.dateToTicks(cal.time)
        toDoDao.softDelete(id, selfDestructTicks)
    }

    suspend fun restoreToDo(id: Int) = withContext(Dispatchers.IO) {
        toDoDao.restore(id)
    }

    suspend fun permanentDeleteToDo(id: Int) = withContext(Dispatchers.IO) {
        toDoDao.permanentDelete(id)
    }

    suspend fun emptyDeletedToDos() = withContext(Dispatchers.IO) {
        toDoDao.emptyDeletedToDos()
    }

    suspend fun createCategory(title: String, colorHex: String = "#1565C0"): Long = withContext(Dispatchers.IO) {
        val clean = title.trim()
        if (clean.isEmpty()) return@withContext -1L
        categoryDao.insert(
            CategoryEntity(
                title = clean,
                color = colorHex,
                count = 0,
                isSelect = false
            )
        )
    }

    suspend fun deleteCategory(id: Int) = withContext(Dispatchers.IO) {
        categoryDao.deleteById(id)
    }
}
