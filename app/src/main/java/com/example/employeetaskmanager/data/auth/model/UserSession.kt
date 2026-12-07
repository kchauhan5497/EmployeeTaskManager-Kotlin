package com.example.employeetaskmanager.data.auth.model

data class UserSession(
    val userId: String,
    val email: String,
    val fullName: String,
    val role: String,
    val token: String,
    val loginTimestamp: Long = System.currentTimeMillis()
)
