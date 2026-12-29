package com.example.easylife

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.NotificationRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class Step20NotificationsAndMetadataTest {

    private lateinit var context: Context
    private lateinit var database: EasyLifeDatabase
    private lateinit var notificationRepository: NotificationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = EasyLifeDatabase.getDatabase(context)
        notificationRepository = NotificationRepository(context, database)
    }

    @Test
    fun notificationRepository_registerQueryAndRemove_worksWithRoomTable() {
        runBlocking {
            val testOrderId = 999888
            try {
                val futureDate = Date(System.currentTimeMillis() + 86_400_000L * 10)
                val insertedId = notificationRepository.registerAndScheduleForOrder(
                    orderId = testOrderId,
                    zweck = "Step20Miete",
                    lastOccurrenceDate = futureDate,
                    amountStr = "-750,00"
                )
                assertTrue(insertedId > 0L)

                val found = database.notificationDao().findByAuftragsId(testOrderId)
                assertNotNull(found)
                assertEquals(10000 + testOrderId, found!!.notificationId)

                val pendingList = notificationRepository.getAllPendingNotifications()
                assertTrue(pendingList.any { it.auftragsId == testOrderId })

                notificationRepository.removeNotificationForOrder(testOrderId)
                assertNull(database.notificationDao().findByAuftragsId(testOrderId))
            } finally {
                notificationRepository.removeNotificationForOrder(testOrderId)
            }
        }
    }
}
