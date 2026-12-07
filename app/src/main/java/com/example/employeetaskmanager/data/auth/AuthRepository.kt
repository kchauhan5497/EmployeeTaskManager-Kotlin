package com.example.employeetaskmanager.data.auth

import com.example.employeetaskmanager.data.auth.model.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

interface AuthRepository {
    suspend fun login(emailInput: String, passwordInput: String): Result<UserSession>
    suspend fun logout(): Result<Unit>
}

class AuthRepositoryImpl : AuthRepository {

    override suspend fun login(emailInput: String, passwordInput: String): Result<UserSession> =
        withContext(Dispatchers.IO) {
            val email = emailInput.trim()
            val password = passwordInput.trim()

            if (email.isEmpty() || password.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Email and password cannot be empty."))
            }

            // Simulate synthetic API network delay
            delay(300)

            // Synthetic authentication rule: Reject explicit invalid test credentials if provided
            if (email.equals("invalid@company.com", ignoreCase = true) || password == "wrongpassword") {
                return@withContext Result.failure(SecurityException("Invalid email or password."))
            }

            val mockSession = UserSession(
                userId = "usr-${UUID.randomUUID().toString().take(8)}",
                email = email,
                fullName = if (email.contains("@")) email.substringBefore("@").replace(".", " ").capitalizeWords() else "Field Representative",
                role = "Store Visitor",
                token = "mock-bearer-token-${UUID.randomUUID()}"
            )

            Result.success(mockSession)
        }

    override suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        delay(100)
        Result.success(Unit)
    }

    private fun String.capitalizeWords(): String =
        split(" ").joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }
}
