# Employee Task Manager — Architecture & API Integration Design

**Document Version:** 2.1 (Day 6 API Integration Architecture & Design)  
**Phase:** Week 2 — Tuesday (Day 6): Design Before Implementation  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Architecture Overview

The **Employee Task Manager** application is structured around a modern Android **MVVM (Model-View-ViewModel)** architectural pattern combined with an **Offline-First Repository Pattern**. This ensures clean separation of concerns, reactive data propagation via Kotlin Coroutines and Flows, resilient local persistence via Room, and planned remote API synchronization.

```mermaid
flowchart LR
    UI["TaskListScreen<br/>Jetpack Compose UI"]
    VM["TaskViewModel<br/>Activity-scoped State Holder"]
    REPO["TaskRepository<br/>Offline-First Coordinator"]
    API["Mock REST API<br/>GET /tasks"]
    DAO["TaskDao<br/>Room Database Queries"]
    DB[(Room SQLite Database\nemployee_tasks.db)]

    UI -->|"User Action / Pull-to-Refresh"| VM
    VM -->|"Request task sync"| REPO
    REPO -->|"1. HTTP GET Request"| API
    API -->|"JSON Task List"| REPO
    REPO -->|"2. Upsert / Cache Tasks"| DAO
    DAO -->|"3. Room Flow<List<TaskEntity>>"| REPO
    REPO -->|"4. Flow<List<Task>>"| VM
    VM -->|"TaskListUiState (StateFlow)"| UI
    DAO -->|"SQLite Read/Write"| DB
```

---

## 2. Component Responsibilities

1. **View (`TaskListScreen.kt`):**
   - Pure declarative Jetpack Compose UI.
   - Collects `TaskViewModel.uiState` (`StateFlow<TaskListUiState>`).
   - Renders remote UI states: Loading progress indicator, Success task list (`LazyColumn`), Empty state placeholder, Offline banner, and Server Error alert snackbar.

2. **ViewModel (`TaskViewModel.kt`):**
   - Activity-scoped lifecycle state holder.
   - Manages UI state, form input validation, and user action dispatching.
   - Exposes reactive streams for task items and synchronization states (`isLoading`, `errorMessage`, `isOffline`).

3. **Repository (`TaskRepository.kt`):**
   - Single source of truth abstracting data origins.
   - Implements offline-first caching: triggers remote API fetches and stores results in the Room database, while exposing reactive streams directly from Room DAO.
   - Handles network exceptions (`IOException`, `HttpException`) by falling back gracefully to cached local data.

4. **Remote Data Source & API Service (`TaskApiService.kt`):**
   - Retrofit/Ktor network client interface defining REST endpoints (`GET /tasks`).
   - Executes HTTP requests on background IO threads (`Dispatchers.IO`).

5. **Local Persistence (`TaskDatabase.kt` & `TaskDao.kt`):**
   - Room SQLite database (`employee_tasks.db`) providing reactive `Flow<List<TaskEntity>>` streams and persistent offline storage.

---

## 3. Sequence Diagram (API Task Retrieval & Error Paths)

The following sequence diagram traces the complete lifecycle of task retrieval, covering success, loading, empty, offline fallback, and server-error paths:

```mermaid
sequenceDiagram
    autonumber
    actor User as Employee / User
    participant UI as TaskListScreen (Compose)
    participant VM as TaskViewModel
    participant REPO as TaskRepository
    participant API as Mock REST API
    participant DAO as TaskDao (Room)

    User->>UI: Opens Task List Screen
    UI->>VM: init / refreshTasks()
    VM->>UI: Update state: isLoading = true
    UI->>UI: Render Loading State (Shimmer / Progress)
    
    alt Network Available (Success / Empty Path)
        VM->>REPO: refreshTasksFromApi()
        REPO->>API: GET /tasks
        alt HTTP 200 OK (Tasks Found)
            API-->>REPO: JSON Task Array (Success)
            REPO->>DAO: insertTasks(TaskEntity list)
            DAO-->>REPO: Room Flow Emits Updated Tasks
            REPO-->>VM: Flow<List<Task>> emitted
            VM-->>UI: Update state: isLoading = false, tasks = List, isOffline = false
            UI->>UI: Render Success Task List
        else HTTP 200 OK (Empty Array)
            API-->>REPO: [] (Empty JSON)
            REPO->>DAO: Clear or retain cache
            REPO-->>VM: Flow emits empty list
            VM-->>UI: Update state: isLoading = false, tasks = [], empty state shown
            UI->>UI: Render Empty State Placeholder
        end
    else Network Failure / Offline Path
        REPO->>API: GET /tasks (Throws IOException)
        API-->>REPO: Connection Timeout / Offline
        Note over REPO,DAO: Fallback to Local Cache (Offline-First)
        DAO-->>REPO: Room Flow emits cached TaskEntity list
        REPO-->>VM: Flow<List<Task>> (Cached Data)
        VM-->>UI: Update state: isLoading = false, isOffline = true, errorMessage = "Offline mode: Showing cached tasks"
        UI->>UI: Render Cached Tasks + Offline Banner
    else Server Error Path (HTTP 5xx)
        REPO->>API: GET /tasks (Returns HTTP 500)
        API-->>REPO: HTTP 500 Internal Server Error
        Note over REPO,DAO: Fallback to Local Cache on Server Error
        DAO-->>REPO: Room Flow emits cached TaskEntity list
        REPO-->>VM: Flow<List<Task>> (Cached Data)
        VM-->>UI: Update state: isLoading = false, errorMessage = "Server error. Showing cached tasks."
        UI->>UI: Render Cached Tasks + Error Snackbar
    end
```

---

## 4. Room and API Coexistence Strategy

To ensure robust performance and zero data loss during network transitions:
- **Offline-First Principle:** The local Room database serves as the permanent source of truth for the UI (`Flow<List<Task>>`).
- **Caching on Sync:** When network requests succeed, incoming API tasks are upserted into Room (`OnConflictStrategy.REPLACE`).
- **Seamless Fallback:** If the API is unreachable or returns a server error, the app relies transparently on Room cache data, ensuring the user can always view and interact with their tasks without interruption.

---

## 5. Cursor Plan Review Summary

- **Files Proposed to Create (Future):** `TaskResponse.kt`, `TaskApiService.kt`, `RemoteTaskDataSource.kt`.
- **Files Proposed to Update (Future):** `TaskRepository.kt`, `TaskViewModel.kt`, `TaskListScreen.kt`.
- **Tests Required:** MockWebServer unit tests, repository sync/cache tests, and ViewModel state error-handling tests.
- **Implementation Order:** Dependencies $\rightarrow$ API Models & Service $\rightarrow$ Remote Data Source $\rightarrow$ Repository Sync Logic $\rightarrow$ ViewModel States $\rightarrow$ UI Render States.
- **Risks Addressed:** Main-thread blocking prevented via `Dispatchers.IO`; race conditions prevented via StateFlow and Room Flow collection.

---

## 6. Codex Independent Review & Findings

Codex independently reviewed the Day 6 API integration plan and identified the following architectural considerations, which have been incorporated:
1. **Network Timeout & Retry Handling:** Added explicit requirements for OkHttp timeout configurations and safe exception handling (`IOException`, `HttpException`).
2. **Conflict Resolution Strategy:** Specified that remote upserts use `OnConflictStrategy.REPLACE` keyed by unique task IDs to prevent duplication during sync.
3. **Stale-While-Revalidate UX:** Confirmed that UI should continue displaying cached Room tasks while background network synchronization is in flight, avoiding abrupt full-screen flashing.

---

## 7. Trainer Approval Status

- **Trainer Approval:** **PENDING**
- **Implementation Status:** **DESIGN ONLY (No Code Written Today)**

---

## Verification & File Location Confirmation

- **Exact File Path:** `docs/ARCHITECTURE.md`
- **Application Source Files Modified:** **0 application source files modified.**
