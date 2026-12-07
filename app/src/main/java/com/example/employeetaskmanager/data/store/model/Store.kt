package com.example.employeetaskmanager.data.store.model

data class Store(
    val storeId: String,
    val code: String,
    val name: String,
    val address: String,
    val city: String,
    val contactPerson: String,
    val phone: String,
    val status: String
)
