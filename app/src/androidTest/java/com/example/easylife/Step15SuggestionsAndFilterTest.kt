package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.SearchFilterConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Step15SuggestionsAndFilterTest {

    private lateinit var context: Context
    private lateinit var database: EasyLifeDatabase
    private lateinit var repository: TransaktionRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = EasyLifeDatabase.getDatabase(context)
        repository = TransaktionRepository(database)
    }

    @Test
    fun suggestionsCrudAndCaseInsensitiveDuplicateCheck_plusFilterPrefsPersistence() {
        runBlocking {
            val uniqueTerm = "Step15Suchbegriff_${System.currentTimeMillis()}"
            var insertedId: Int? = null

            try {
                // 1. Add suggestion
                assertTrue(repository.addSuggestion(uniqueTerm))
                // 2. Duplicate (different case) must be ignored
                assertFalse(repository.addSuggestion(uniqueTerm.lowercase()))

                val found = database.suggestionDao().findByValueIgnoreCase(uniqueTerm.uppercase())
                assertTrue(found != null)
                insertedId = found!!.id
                assertEquals(uniqueTerm, found.suggestionValue)

                // 3. Verify 7-switch Filter_Popup SharedPreferences persistence
                val prefs = context.getSharedPreferences("step15_filter_test_prefs", Context.MODE_PRIVATE)
                val cfg = SearchFilterConfig(searchNotiz = true, quersuche = true)
                SearchFilterConfig.saveTo(prefs, cfg)

                assertTrue(prefs.getBoolean("Filter_Activity", false))
                assertTrue(prefs.getBoolean("Search_For_Notiz", false))
                assertTrue(prefs.getBoolean("Quersuche", false))
                assertFalse(prefs.getBoolean("Search_For_Betrag", false))

                val loaded = SearchFilterConfig.loadFrom(prefs)
                assertEquals(cfg, loaded)
                prefs.edit().clear().apply()
            } finally {
                if (insertedId != null) {
                    repository.deleteSuggestion(insertedId)
                    assertTrue(database.suggestionDao().findByValueIgnoreCase(uniqueTerm) == null)
                }
            }
        }
    }
}
