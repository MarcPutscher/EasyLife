package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DatabaseDataChecker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TransaktionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransaktionRepository

    val transaktionenPager: Flow<PagingData<TransaktionWithZweck>>

    init {
        val database = EasyLifeDatabase.getDatabase(application)
        repository = TransaktionRepository(database.transaktionDao())
        transaktionenPager = repository.activeTransaktionenWithZweckPager.cachedIn(viewModelScope)

        viewModelScope.launch {
            DatabaseDataChecker.runCheck(database)
        }
    }
}
