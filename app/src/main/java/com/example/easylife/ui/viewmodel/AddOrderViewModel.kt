package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date

class AddOrderViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransaktionRepository

    private val _zweckeList = MutableStateFlow<List<ZweckEntity>>(emptyList())
    val zweckeList: StateFlow<List<ZweckEntity>> = _zweckeList.asStateFlow()

    init {
        val database = EasyLifeDatabase.getDatabase(application)
        repository = TransaktionRepository(database)
        loadZwecke()
    }

    private fun loadZwecke() {
        viewModelScope.launch {
            _zweckeList.value = repository.getAllZwecke()
        }
    }

    fun addNewZweck(name: String, isIncome: Boolean, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.addZweck(name, isIncome)
            if (success) loadZwecke()
            onResult(success)
        }
    }

    fun updateZweckCascading(zweckEntity: ZweckEntity, newName: String, isIncome: Boolean, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val count = repository.updateZweckCascading(zweckEntity, newName, isIncome)
            if (count >= 0) loadZwecke()
            onResult(count >= 0)
        }
    }

    fun deleteZweckCascading(zweckEntity: ZweckEntity, onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.softDeleteZweckCascading(zweckEntity)
            loadZwecke()
            onResult(count)
        }
    }

    fun createRecurringOrder(
        zweck: String,
        amount: Double,
        startDate: Date,
        notiz: String?,
        intervalType: String,
        speziell: String?,
        count: Int,
        isBriefumschlag: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val orderId = repository.createRecurringOrder(
                zweck = zweck,
                amount = amount,
                startDate = startDate,
                notiz = notiz,
                intervalType = intervalType,
                speziell = speziell,
                count = count,
                saldoVisibility = !isBriefumschlag
            )

            // Trigger notification
            try {
                val amountStr = String.format("%.2f", amount)
                NotificationScheduler.scheduleRecurringOrderNotification(
                    context = getApplication(),
                    orderId = orderId,
                    zweck = zweck,
                    amountStr = amountStr,
                    intervalType = intervalType
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }

            onComplete()
        }
    }
}
