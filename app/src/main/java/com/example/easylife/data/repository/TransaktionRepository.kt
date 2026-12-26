package com.example.easylife.data.repository

import android.content.Context
import android.net.Uri
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.dao.SaldoResult
import com.example.easylife.data.dao.TransaktionDao
import com.example.easylife.data.entity.TransaktionWithZweck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TransaktionRepository(private val transaktionDao: TransaktionDao) {

    val activeTransaktionenWithZweckPager: Flow<PagingData<TransaktionWithZweck>> = Pager(
        config = PagingConfig(
            pageSize = 50,
            enablePlaceholders = false,
            prefetchDistance = 15
        ),
        pagingSourceFactory = { transaktionDao.pagingSourceAllActiveWithZweck() }
    ).flow

    fun getFilteredTransaktionenPager(searchQuery: String?, accountFilter: Int): Flow<PagingData<TransaktionWithZweck>> {
        return Pager(
            config = PagingConfig(
                pageSize = 50,
                enablePlaceholders = false,
                prefetchDistance = 15
            ),
            pagingSourceFactory = { transaktionDao.pagingSourceFiltered(searchQuery, accountFilter) }
        ).flow
    }

    suspend fun getSaldoValues(cutoffTicks: Long): SaldoResult {
        return withContext(Dispatchers.IO) {
            transaktionDao.getSaldoValues(cutoffTicks)
        }
    }

    suspend fun importExternalDatabase(context: Context, uri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            EasyLifeDatabase.importDatabaseFromUri(context, uri)
        }
    }
}
