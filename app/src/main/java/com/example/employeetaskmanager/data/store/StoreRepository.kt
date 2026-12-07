package com.example.employeetaskmanager.data.store

import com.example.employeetaskmanager.data.store.model.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

interface StoreRepository {
    suspend fun getAssignedStores(): Result<List<Store>>
}

class StoreRepositoryImpl : StoreRepository {

    private val syntheticStores = listOf(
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
        ),
        Store(
            storeId = "str-003",
            code = "STR-NY-103",
            name = "Westside Express Mart",
            address = "456 Oak Avenue",
            city = "Springfield",
            contactPerson = "Ned Flanders",
            phone = "+1-555-0155",
            status = "PENDING_AUDIT"
        ),
        Store(
            storeId = "str-004",
            code = "STR-NY-104",
            name = "Northside Corner Store",
            address = "789 Pine Street",
            city = "Shelbyville",
            contactPerson = "Waylon Smithers",
            phone = "+1-555-0188",
            status = "ACTIVE"
        )
    )

    override suspend fun getAssignedStores(): Result<List<Store>> = withContext(Dispatchers.IO) {
        delay(300) // Simulate network delay
        Result.success(syntheticStores)
    }
}
