package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.store.StoreRepository
import com.example.employeetaskmanager.data.store.model.Store
import com.example.employeetaskmanager.ui.store.StoreSelectionUiState
import com.example.employeetaskmanager.ui.store.StoreSelectionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoreSelectionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeStoreRepository: FakeStoreRepository
    private lateinit var fakeSessionManager: FakeSessionManager
    private lateinit var viewModel: StoreSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeStoreRepository = FakeStoreRepository()
        fakeSessionManager = FakeSessionManager()
        viewModel = StoreSelectionViewModel(fakeStoreRepository, fakeSessionManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadAssignedStores_emitsSuccessWithStoresList() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is StoreSelectionUiState.Success)
        val state = viewModel.uiState.value as StoreSelectionUiState.Success
        assertEquals(2, state.stores.size)
        assertEquals("Central Retail Superstore", state.stores.first().name)
    }

    @Test
    fun onSearchQueryChanged_filtersStoresCorrectly() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onSearchQueryChanged("Downtown")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as StoreSelectionUiState.Success
        assertEquals(1, state.filteredStores.size)
        assertEquals("Downtown Metro Hypermarket", state.filteredStores.first().name)
    }

    @Test
    fun selectStore_updatesSelectedStoreState() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val targetStore = fakeStoreRepository.storesList.first()
        viewModel.selectStore(targetStore)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(targetStore, viewModel.selectedStore.value)
        val state = viewModel.uiState.value as StoreSelectionUiState.Success
        assertEquals(targetStore, state.selectedStore)
    }

    @Test
    fun logout_clearsSessionAndResetsSelectedStore() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val targetStore = fakeStoreRepository.storesList.first()
        viewModel.selectStore(targetStore)

        var logoutCallbackCalled = false
        viewModel.logout { logoutCallbackCalled = true }

        assertTrue(logoutCallbackCalled)
        assertNull(fakeSessionManager.savedSession)
        assertNull(viewModel.selectedStore.value)
    }
}

class FakeStoreRepository : StoreRepository {
    val storesList = listOf(
        Store(
            storeId = "str-001",
            code = "STR-NY-101",
            name = "Central Retail Superstore",
            address = "742 Evergreen Terrace",
            city = "Springfield",
            contactPerson = "Homer Simpson",
            phone = "+1-555-0199",
            status = "ACTIVE"
        ),
        Store(
            storeId = "str-002",
            code = "STR-NY-102",
            name = "Downtown Metro Hypermarket",
            address = "123 Main Street",
            city = "Metropolis",
            contactPerson = "Lois Lane",
            phone = "+1-555-0122",
            status = "ACTIVE"
        )
    )

    override suspend fun getAssignedStores(): Result<List<Store>> {
        return Result.success(storesList)
    }
}
