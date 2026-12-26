package com.example.easylife.data.dao

import android.content.Context
import android.net.Uri
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.easylife.data.entity.*
import java.io.FileOutputStream

@Database(
    entities = [
        TransaktionEntity::class,
        AuftragEntity::class,
        ZweckEntity::class,
        CategoryEntity::class,
        ToDoItemEntity::class,
        BudgetEntity::class,
        OvertimeItemEntity::class,
        NotificationEntity::class,
        HelperBalanceprofileEntity::class,
        SuggestionEntity::class,
        StylingprofileEntity::class,
        AppPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EasyLifeDatabase : RoomDatabase() {

    abstract fun transaktionDao(): TransaktionDao

    companion object {
        @Volatile
        private var INSTANCE: EasyLifeDatabase? = null

        fun getDatabase(context: Context): EasyLifeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EasyLifeDatabase::class.java,
                    "EasyLife.db"
                )
                    .createFromAsset("database/EasyLife-Backup-26.12.2026.db")
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun closeInstance() {
            synchronized(this) {
                INSTANCE?.let {
                    if (it.isOpen) {
                        it.close()
                    }
                }
                INSTANCE = null
            }
        }

        fun importDatabaseFromUri(context: Context, uri: Uri): Boolean {
            return try {
                closeInstance()
                val dbFile = context.getDatabasePath("EasyLife.db")
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    FileOutputStream(dbFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }
}
