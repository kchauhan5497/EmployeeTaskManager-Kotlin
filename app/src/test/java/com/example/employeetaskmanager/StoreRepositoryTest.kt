package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.store.StoreRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StoreRepositoryTest {

    private lateinit var storeRepository: StoreRepositoryImpl

    @Before
    fun setUp() {
        storeRepository = StoreRepositoryImpl()
    }

    @Test
    fun getAssignedStores_returnsNonEmptyStoreList() = runBlocking {
        val result = storeRepository.getAssignedStores()
        assertTrue(result.isSuccess)

        val stores = result.getOrNull()
        assertTrue(stores != null)
        assertEquals(4, stores?.size)
        assertEquals("Central Retail Superstore", stores?.first()?.name)
        assertEquals("STR-NY-101", stores?.first()?.code)
    }
}
