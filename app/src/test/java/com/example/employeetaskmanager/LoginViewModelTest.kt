package com.example.employeetaskmanager

import com.example.employeetaskmanager.data.auth.AuthRepository
import com.example.employeetaskmanager.data.auth.SessionManager
import com.example.employeetaskmanager.data.auth.model.UserSession
import com.example.employeetaskmanager.ui.auth.LoginUiState
import com.example.employeetaskmanager.ui.auth.LoginViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeAuthRepository: FakeAuthRepository
    private lateinit var fakeSessionManager: FakeSessionManager
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuthRepository = FakeAuthRepository()
        fakeSessionManager = FakeSessionManager()
        viewModel = LoginViewModel(fakeAuthRepository, fakeSessionManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialInputs_haveDefaultMockCredentials() {
        assertEquals("user@company.com", viewModel.emailInput.value)
        assertEquals("password123", viewModel.passwordInput.value)
        assertEquals(LoginUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun login_blankInputs_setsValidationErrorAndErrorState() {
        viewModel.onEmailChanged("")
        viewModel.onPasswordChanged("")

        viewModel.login()

        assertEquals("Email and password fields cannot be empty.", viewModel.validationError.value)
        assertTrue(viewModel.uiState.value is LoginUiState.Error)
    }

    @Test
    fun login_validCredentials_savesSessionAndEmitsSuccessState() = runTest {
        viewModel.onEmailChanged("user@company.com")
        viewModel.onPasswordChanged("password123")

        viewModel.login()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is LoginUiState.Success)
        val session = (viewModel.uiState.value as LoginUiState.Success).session
        assertEquals("user@company.com", session.email)
        assertEquals(session, fakeSessionManager.savedSession)
    }

    @Test
    fun login_invalidCredentials_emitsErrorState() = runTest {
        fakeAuthRepository.shouldReturnError = true
        viewModel.onEmailChanged("invalid@company.com")
        viewModel.onPasswordChanged("wrongpassword")

        viewModel.login()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value is LoginUiState.Error)
        val errorState = viewModel.uiState.value as LoginUiState.Error
        assertEquals("Invalid email or password.", errorState.message)
    }
}

class FakeAuthRepository : AuthRepository {
    var shouldReturnError = false

    override suspend fun login(emailInput: String, passwordInput: String): Result<UserSession> {
        if (shouldReturnError) {
            return Result.failure(SecurityException("Invalid email or password."))
        }
        val mockSession = UserSession(
            userId = "usr-101",
            email = emailInput,
            fullName = "Kiran Chauhan",
            role = "Store Visitor",
            token = "mock-jwt-token"
        )
        return Result.success(mockSession)
    }

    override suspend fun logout(): Result<Unit> {
        return Result.success(Unit)
    }
}

class FakeSessionManager : SessionManager(null) {
    var savedSession: UserSession? = null

    override fun saveSession(session: UserSession) {
        savedSession = session
    }

    override fun getSession(): UserSession? {
        return savedSession
    }

    override fun isLoggedIn(): Boolean {
        return savedSession != null
    }

    override fun clearSession() {
        savedSession = null
    }
}
