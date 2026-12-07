package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.auth.AuthRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private lateinit var authRepository: AuthRepositoryImpl

    @Before
    fun setUp() {
        authRepository = AuthRepositoryImpl()
    }

    @Test
    fun login_emptyEmailOrPassword_returnsFailure() = runBlocking {
        val result1 = authRepository.login("", "password123")
        assertTrue(result1.isFailure)

        val result2 = authRepository.login("user@company.com", "")
        assertTrue(result2.isFailure)

        val result3 = authRepository.login("   ", "   ")
        assertTrue(result3.isFailure)
    }

    @Test
    fun login_validCredentials_returnsSuccessUserSession() = runBlocking {
        val result = authRepository.login("user@company.com", "password123")
        assertTrue(result.isSuccess)

        val session = result.getOrNull()
        assertTrue(session != null)
        assertEquals("user@company.com", session?.email)
        assertEquals("Store Visitor", session?.role)
        assertTrue(session?.token?.startsWith("mock-bearer-token-") == true)
    }

    @Test
    fun login_invalidTestCredentials_returnsFailureSecurityException() = runBlocking {
        val result = authRepository.login("invalid@company.com", "wrongpassword")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }

    @Test
    fun logout_returnsSuccess() = runBlocking {
        val result = authRepository.logout()
        assertTrue(result.isSuccess)
    }
}
