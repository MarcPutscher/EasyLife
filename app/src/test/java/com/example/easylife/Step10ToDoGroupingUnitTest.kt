package com.example.easylife

import com.example.easylife.data.entity.ToDoItemEntity
import com.example.easylife.data.repository.ToDoGrouper
import com.example.easylife.data.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Step10ToDoGroupingUnitTest {

    private fun dateAt(year: Int, month: Int, day: Int) = Calendar.getInstance().apply {
        clear()
        set(year, month, day, 12, 0, 0)
    }.time

    @Test
    fun groupActiveToDos_groupsByDateBucketsAndRespectsShowCompletedFlag() {
        val today = dateAt(2026, Calendar.DECEMBER, 27)
        val yesterday = dateAt(2026, Calendar.DECEMBER, 26)
        val tomorrow = dateAt(2026, Calendar.DECEMBER, 28)
        val nextWeek = dateAt(2027, Calendar.JANUARY, 3)

        val items = listOf(
            ToDoItemEntity(id = 1, toDo = "Steuererklärung", reminder = DateTimeUtils.dateToTicks(yesterday), isDone = false, categoryId = 1),
            ToDoItemEntity(id = 2, toDo = "Einkaufen", reminder = DateTimeUtils.dateToTicks(today), isDone = false, categoryId = 1),
            ToDoItemEntity(id = 3, toDo = "Arzt anrufen", reminder = DateTimeUtils.dateToTicks(tomorrow), isDone = false, categoryId = 2),
            ToDoItemEntity(id = 4, toDo = "Urlaub planen", reminder = DateTimeUtils.dateToTicks(nextWeek), isDone = false, categoryId = 2),
            ToDoItemEntity(id = 5, toDo = "Buch lesen", reminder = 0L, isDone = false, categoryId = 1),
            ToDoItemEntity(id = 6, toDo = "Erledigte Aufgabe", reminder = DateTimeUtils.dateToTicks(today), isDone = true, categoryId = 1)
        )

        val withoutDone = ToDoGrouper.groupActiveToDos(items, showCompleted = false, today = today)
        assertEquals(listOf("Überfällig (Einst)", "Heute", "Morgen", "Später", "Kein Datum"), withoutDone.map { it.title })
        assertFalse(withoutDone.any { it.title == "Fertig" })

        val withDone = ToDoGrouper.groupActiveToDos(items, showCompleted = true, today = today)
        assertEquals(6, withDone.size)
        assertEquals("Fertig", withDone.last().title)
        assertEquals(listOf("Erledigte Aufgabe"), withDone.last().items.map { it.toDo })

        // Category + Search filter
        val filtered = ToDoGrouper.groupActiveToDos(
            items = items,
            showCompleted = true,
            selectedCategoryId = 2,
            searchQuery = "Urlaub",
            today = today
        )
        assertEquals(1, filtered.size)
        assertTrue(filtered.first().items.single().toDo == "Urlaub planen")
    }
}
