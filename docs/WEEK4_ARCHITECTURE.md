# Store Visit Management System — Architecture Specification

**Document Version:** 1.0  
**Date:** 2026-12-03 (Week 4 – Day 15)  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Architectural Pattern & Overview

The **Store Visit Management System** follows the standard Android MVVM (Model-View-ViewModel) architecture paired with an Offline-First Repository pattern.

```mermaid
flowchart TD
    subgraph UI Layer [Jetpack Compose UI]
        APP["StoreVisitApp<br/>Navigation Host"]
        LOGIN_UI["LoginScreen<br/>Credentials Form & State Banners"]
        STORE_UI["StoreSelectionScreen<br/>Store Search & Selection List"]
        TASK_UI["TaskListScreen<br/>Week 1-3 Task Manager"]
    end

    subgraph State Holder Layer [ViewModels & StateFlow]
        LOGIN_VM["LoginViewModel<br/>StateFlow<LoginUiState>"]
        STORE_VM["StoreSelectionViewModel<br/>StateFlow<StoreSelectionUiState>"]
        TASK_VM["TaskViewModel<br/>StateFlow<TaskListUiState>"]
    end

    subgraph Data & Domain Layer [Repositories & Managers]
        SESSION["SessionManager<br/>SharedPreferences Auth Persistence"]
        AUTH_REPO["AuthRepository<br/>Mock Auth API Client"]
        STORE_REPO["StoreRepository<br/>Mock Store API & Cache"]
        TASK_REPO["TaskRepository<br/>Room Database & Background Sync"]
    end

    APP --> LOGIN_UI
    APP --> STORE_UI
    APP --> TASK_UI

    LOGIN_UI --> LOGIN_VM
    STORE_UI --> STORE_VM
    TASK_UI --> TASK_VM

    LOGIN_VM --> AUTH_REPO
    LOGIN_VM --> SESSION
    STORE_VM --> STORE_REPO
    STORE_VM --> SESSION
    TASK_VM --> TASK_REPO
```

---

## 2. Layer Responsibilities

### A. UI Layer (Jetpack Compose)
- **`StoreVisitApp`**: Single root composable managing navigation routes (`Login`, `StoreSelection`, `TaskWorkspace`).
- **`LoginScreen`**: Displays email/username input, password input, inline error messages, and loading progress indicators.
- **`StoreSelectionScreen`**: Displays search bar, assigned store list cards (with Store Name, Address, City, Contact Person, Status badge), empty state, and active selected store banner.
- **`TaskListScreen`**: Preserved Week 1–3 screen displaying task creation and completion list.

### B. State Holder Layer (ViewModels & StateFlow)
- **`LoginViewModel`**: Validates input fields, handles login requests asynchronously via Coroutines, updates `LoginUiState`, and persists session upon authentication.
- **`StoreSelectionViewModel`**: Fetches assigned stores, maintains `StoreSelectionUiState`, filters store list dynamically based on user search query, and manages active store selection.

### C. Data & Repository Layer
- **`SessionManager`**: Encapsulates `SharedPreferences` to manage local session lifecycle (`saveSession`, `clearSession`, `isLoggedIn`, `getUserSession`).
- **`AuthRepository`**: Simulates authentication backend network requests, validating credentials against synthetic mock accounts.
- **`StoreRepository`**: Provides assigned retail store data, supporting search filtering and local cache retrieval.

---

## 3. Session Management & Authentication Flow

1. **Launch Check**: Upon app startup, `StoreVisitApp` queries `SessionManager.isLoggedIn()`.
2. **If Authenticated**: Directs user to `StoreSelectionScreen` (or `TaskWorkspace` if a store is selected).
3. **If Unauthenticated**: Displays `LoginScreen`.
4. **Login Process**:
   - User inputs credentials $\rightarrow$ `LoginViewModel.login(email, password)`.
   - `AuthRepository.login()` executes synthetic network authentication.
   - On Success: `AuthToken` and `UserSession` returned $\rightarrow$ `SessionManager.saveSession(...)` $\rightarrow$ UI updates state to `SUCCESS` $\rightarrow$ Navigates to `StoreSelectionScreen`.
5. **Logout Process**:
   - User taps Logout $\rightarrow$ `SessionManager.clearSession()` $\rightarrow$ State transitions to Unauthenticated $\rightarrow$ Instantly returns to `LoginScreen`.

---

## 4. Store Selection & Filter Mechanics

- Assigned stores are fetched via `StoreRepository.getAssignedStores()`.
- Search query (`searchQuery: StateFlow<String>`) filters the list in real-time across multiple fields:
  ```kotlin
  val filteredStores = stores.filter { store ->
      store.name.contains(query, ignoreCase = true) ||
      store.code.contains(query, ignoreCase = true) ||
      store.address.contains(query, ignoreCase = true) ||
      store.city.contains(query, ignoreCase = true)
  }
  ```
- Selecting a store persists `selectedStore` in `StoreSelectionViewModel` and updates the app header banner.

---

## 5. Offline-First Design & Error Handling

- **Session Survival**: Session token and user info are stored locally in `SharedPreferences`, surviving app process restarts.
- **Error Boundaries**:
  - Network/API errors map to user-friendly messages (e.g. `"Invalid email or password"`, `"Unable to fetch assigned stores. Please check your network connection."`).
  - Input validation errors render inline without sending unnecessary network requests.
