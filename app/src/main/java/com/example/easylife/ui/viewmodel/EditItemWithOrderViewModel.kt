package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle

class EditItemWithOrderViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    val transaktionId: Int = savedStateHandle.get<Int>("transaktionId") ?: 0
    val orderId: Int = savedStateHandle.get<Int>("orderId") ?: 0
    val editId: Int = savedStateHandle.get<Int>("editId") ?: 1
}
