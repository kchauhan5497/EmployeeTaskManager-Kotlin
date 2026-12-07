package com.example.employeetaskmanager.ui.store

import com.example.employeetaskmanager.data.store.model.Store

sealed interface StoreSelectionUiState {
    object Loading : StoreSelectionUiState
    data class Success(
        val stores: List<Store>,
        val filteredStores: List<Store>,
        val selectedStore: Store? = null,
        val searchQuery: String = ""
    ) : StoreSelectionUiState
    data class Error(val message: String) : StoreSelectionUiState
}
