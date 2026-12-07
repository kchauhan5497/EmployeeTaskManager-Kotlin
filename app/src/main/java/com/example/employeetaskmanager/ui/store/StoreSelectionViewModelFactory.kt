package com.example.employeetaskmanager.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.employeetaskmanager.data.auth.SessionManager
import com.example.employeetaskmanager.data.store.StoreRepository

class StoreSelectionViewModelFactory(
    private val storeRepository: StoreRepository,
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StoreSelectionViewModel::class.java)) {
            return StoreSelectionViewModel(storeRepository, sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
