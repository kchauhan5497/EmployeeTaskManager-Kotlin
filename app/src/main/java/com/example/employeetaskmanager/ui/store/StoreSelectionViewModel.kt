package com.example.employeetaskmanager.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.employeetaskmanager.data.auth.SessionManager
import com.example.employeetaskmanager.data.auth.model.UserSession
import com.example.employeetaskmanager.data.store.StoreRepository
import com.example.employeetaskmanager.data.store.model.Store
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StoreSelectionViewModel(
    private val storeRepository: StoreRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<StoreSelectionUiState>(StoreSelectionUiState.Loading)
    val uiState: StateFlow<StoreSelectionUiState> = _uiState.asStateFlow()

    private val _userSession = MutableStateFlow<UserSession?>(sessionManager.getSession())
    val userSession: StateFlow<UserSession?> = _userSession.asStateFlow()

    private val _selectedStore = MutableStateFlow<Store?>(null)
    val selectedStore: StateFlow<Store?> = _selectedStore.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var allStores: List<Store> = emptyList()

    init {
        loadAssignedStores()
    }

    fun loadAssignedStores() {
        _uiState.value = StoreSelectionUiState.Loading
        viewModelScope.launch {
            storeRepository.getAssignedStores()
                .onSuccess { stores ->
                    allStores = stores
                    updateSuccessState()
                }
                .onFailure { exception ->
                    val errorMsg = exception.message ?: "Failed to fetch assigned stores."
                    _uiState.value = StoreSelectionUiState.Error(errorMsg)
                }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
        updateSuccessState()
    }

    fun selectStore(store: Store) {
        _selectedStore.value = store
        updateSuccessState()
    }

    fun clearSelectedStore() {
        _selectedStore.value = null
        updateSuccessState()
    }

    fun logout(onLoggedOut: () -> Unit) {
        sessionManager.clearSession()
        _userSession.value = null
        _selectedStore.value = null
        onLoggedOut()
    }

    private fun updateSuccessState() {
        val query = _searchQuery.value.trim().lowercase()
        val filtered = if (query.isEmpty()) {
            allStores
        } else {
            allStores.filter { store ->
                store.name.lowercase().contains(query) ||
                        store.code.lowercase().contains(query) ||
                        store.address.lowercase().contains(query) ||
                        store.city.lowercase().contains(query) ||
                        store.contactPerson.lowercase().contains(query)
            }
        }

        _uiState.value = StoreSelectionUiState.Success(
            stores = allStores,
            filteredStores = filtered,
            selectedStore = _selectedStore.value,
            searchQuery = _searchQuery.value
        )
    }
}
