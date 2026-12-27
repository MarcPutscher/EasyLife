package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.ToDoCreateResult
import com.example.easylife.data.repository.ToDoRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class Step10ToDoCrudTest {

    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: ToDoRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = EasyLifeDatabase.getDatabase(context)
        repository = ToDoRepository(database)
    }

    @Test
    fun fullToDoLifecycle_createDuplicateEditToggleSoftDeleteRestoreAndPermanentDelete() {
        runBlocking {
            val testTitle = "Step10TestAufgabe_${System.currentTimeMillis()}"
            var createdId = 0

            try {
                // 1. Create
                val createRes = repository.createToDo(
                    title = testTitle,
                    note = "Erste Notiz",
                    reminderDate = Date(),
                    isImportant = false,
                    categoryId = 0
                )
                assertTrue(createRes is ToDoCreateResult.Success)
                createdId = (createRes as ToDoCreateResult.Success).id.toInt()
                assertTrue(createdId > 0)

                // 2. Duplicate check (1:1 To_DoService.Add_To_Do)
                val dupRes = repository.createToDo(
                    title = testTitle,
                    note = "Doppelt",
                    reminderDate = null,
                    isImportant = false
                )
                assertTrue(dupRes is ToDoCreateResult.DuplicateTitle)

                // 3. Edit
                val loaded = database.toDoDao().getById(createdId)
                assertNotNull(loaded)
                assertTrue(
                    repository.updateToDo(
                        existing = loaded!!,
                        title = "${testTitle}_Bearbeitet",
                        note = "Aktualisierte Notiz",
                        reminderDate = null,
                        isImportant = true,
                        categoryId = 0
                    )
                )
                val afterEdit = database.toDoDao().getById(createdId)!!
                assertEquals("${testTitle}_Bearbeitet", afterEdit.toDo)
                assertEquals("Aktualisierte Notiz", afterEdit.note)
                assertEquals(0L, afterEdit.reminder)
                assertEquals(true, afterEdit.isImportant)

                // 4. Check off (Abhaken)
                repository.toggleDone(createdId, true)
                assertEquals(true, database.toDoDao().getById(createdId)?.isDone)
                repository.toggleDone(createdId, false)
                assertEquals(false, database.toDoDao().getById(createdId)?.isDone)

                // 5. Soft Delete + Restore
                repository.softDeleteToDo(createdId)
                val softDeleted = database.toDoDao().getById(createdId)!!
                assertEquals(true, softDeleted.isRemoved)
                assertTrue((softDeleted.selfDestructDate ?: 0L) > 0L)

                repository.restoreToDo(createdId)
                val restored = database.toDoDao().getById(createdId)!!
                assertFalse(restored.isRemoved == true)
                assertEquals(0L, restored.selfDestructDate)
            } finally {
                if (createdId > 0) {
                    repository.permanentDeleteToDo(createdId)
                    assertNull(database.toDoDao().getById(createdId))
                }
            }
        }
    }
}
