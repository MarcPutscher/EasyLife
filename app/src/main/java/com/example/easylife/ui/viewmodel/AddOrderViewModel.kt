package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle

class AddOrderViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    val transaktionId: String? = savedStateHandle["transaktionId"]
    val orderId: String? = savedStateHandle["orderId"]
}
