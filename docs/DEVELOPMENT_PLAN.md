# Employee Task Manager - Development Plan

**Document Version:** 1.4 (Day 6 API Integration Planning)  
**Phase:** Week 2 — Tuesday (Day 6): Design Before Implementation  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Project Objective & Core Baseline

The objective of Week 2 Day 6 development planning for **Employee Task Manager** is to design an asynchronous, API-backed task retrieval and synchronization mechanism using modern Android MVVM architecture, Retrofit/Ktor network abstractions, and offline-first Room caching.

> **Core Requirement Baseline:**  
> *"Employees must view tasks, add tasks, mark complete, see status, and sync tasks from a remote mock API with offline fallback."*

---

## 2. Current Project Architecture (As-Built Room Baseline)

The application currently operates on an as-built Room-backed MVVM architecture:
- **UI (`TaskListScreen.kt`):** Jetpack Compose screen with vertical scrolling via `LazyColumn`.
- **ViewModel (`TaskViewModel.kt`):** Activity-scoped state holder managing `TaskListUiState` and user actions.
- **Repository (`TaskRepository.kt`):** Bridges domain `Task` models and Room persistence entities (`TaskEntity` via `TaskDao`).
- **Database (`TaskDatabase.kt` & `TaskDao.kt`):** Room SQLite database (`employee_tasks.db`) providing reactive `Flow<List<TaskEntity>>`.

---

## 3. Proposed API Integration Architecture & Approach

To support remote task synchronization without losing offline capability or breaking existing Room persistence, we adopt the **Offline-First Repository Pattern**:

```mermaid
flowchart LR
    UI["TaskListScreen<br/>Compose UI"]
    VM["TaskViewModel<br/>Exposes State & UI Events"]
    REPO["TaskRepository<br/>Coordinates Remote API & Local Room"]
    API["Mock REST API<br/>GET /tasks"]
    DAO["TaskDao<br/>Room Database"]

    UI -->|"User Action / Refresh"| VM
    VM -->|"Request tasks"| REPO
    REPO -->|"1. Fetch remote tasks"| API
    API -->|"JSON Response"| REPO
    REPO -->|"2. Cache into Room"| DAO
    DAO -->|"3. Emit Flow<List<TaskEntity>>"| REPO
    REPO -->|"4. Flow<List<Task>>"| VM
    VM -->|"TaskListUiState"| UI
```

### Architectural Justification
- **Single Source of Truth:** The UI always observes the local Room database `Flow`. When the repository fetches tasks from the mock API, it updates Room, which in turn emits the fresh list to the ViewModel and UI. This guarantees instant load times and seamless offline support.
- **Resilience:** If network requests fail (offline or server error 500), the app continues functioning normally using the existing Room cache.

---

## 4. Proposed File Additions for Future Implementation

When implementation is approved by the trainer in future phases, the following components will be introduced:

| Component | Future File Path | Responsibility |
| :--- | :--- | :--- |
| **API Model** | `data/remote/model/TaskResponse.kt` | DTO (Data Transfer Object) representing remote JSON task response fields. |
| **API Service** | `data/remote/TaskApiService.kt` | Retrofit or Ktor interface defining REST endpoints (`GET /tasks`). |
| **Remote Data Source** | `data/remote/RemoteTaskDataSource.kt` | Wrapper executing network calls safely inside `withContext(Dispatchers.IO)` with exception handling. |
| **Network Monitor** | `util/NetworkConnectivityObserver.kt` | Optional utility monitoring active internet connectivity. |

---

## 5. Mock API Contract Specification

To plan network integration, we define the following mock REST API contract (assuming a standard JSON mock service such as MockAPI or JSONPlaceholder):

### Endpoint: `GET /tasks`
- **HTTP Method:** `GET`
- **Base URL:** `https://api.mockservicedemo.com/v1/`
- **Endpoint Path:** `tasks`
- **Query Parameters:** None required for basic task retrieval.

### Successful JSON Response (`HTTP 200 OK`)
```json
[
  {
    "id": "t-101",
    "title": "Prepare Q3 Presentation",
    "description": "Compile financial metrics and slides.",
    "isCompleted": false
  },
  {
    "id": "t-102",
    "title": "Review Code PRs",
    "description": "Check pull requests for security and lint warnings.",
    "isCompleted": true
  }
]
```

### Empty Response (`HTTP 200 OK`)
```json
[]
```

### Error Scenarios & Handling Strategy
1. **Network Failure / Offline (`IOException` / `UnknownHostException`):**
   - *Handling:* Caught in repository/data source; application falls back to Room cache and emits an offline warning state.
2. **Server Error (`HTTP 500 Internal Server Error`):**
   - *Handling:* Retrofit HttpException caught; logged to Logcat; application falls back to local Room database.
3. **Malformed JSON / Parsing Error (`JsonDataException`):**
   - *Handling:* Caught safely; prevents app crash; retains local fallback cache.

---

## 6. Error-Handling & Remote UI States Strategy

The `TaskListUiState` will be extended to support remote synchronization flags:
- `isLoading: Boolean` — indicates background or initial sync is in progress.
- `errorMessage: String?` — holds synchronization warning messages or validation errors.
- `isOffline: Boolean` — indicates network unavailability fallback mode.

---

## 7. Testing Strategy for API Integration

When future implementation begins, testing will encompass:
1. **MockWebServer Unit Tests:** Verify `TaskApiService` parses JSON responses correctly under HTTP 200, 500, and empty array conditions.
2. **Repository Sync Tests:** Test that successful API fetch updates Room DAO and offline fallback successfully returns cached Room tasks when network throws `IOException`.
3. **ViewModel UI State Tests:** Verify `TaskViewModel` correctly sets `isLoading`, updates tasks via Room `Flow`, and handles sync failure states.

---

## 8. Implementation Sequence (Future Roadmap)

1. **Phase 1 (Dependencies):** Add Retrofit, OkHttp, and Kotlinx Serialization / Gson dependencies to `app/build.gradle.kts` (upon trainer approval).
2. **Phase 2 (Remote Models & API Service):** Implement `TaskResponse` DTO and `TaskApiService` interface.
3. **Phase 3 (Remote Data Source):** Implement `RemoteTaskDataSource` with safe coroutine exception handling.
4. **Phase 4 (Repository Integration):** Update `TaskRepository` to coordinate API fetch and Room caching (offline-first sync).
5. **Phase 5 (ViewModel & UI States):** Update `TaskViewModel` and `TaskListScreen` to display loading indicators, success lists, and offline banners.
6. **Phase 6 (Testing & Verification):** Write MockWebServer unit tests and verify offline behavior on emulator.

---

## 9. Risks and Mitigations

| Risk | Impact | Mitigation Strategy |
| :--- | :--- | :--- |
| **Network Latency / Blocking Main Thread** | High | Enforce IO dispatchers (`Dispatchers.IO`) for all network operations. |
| **Data Conflict (Local vs Remote)** | Medium | Use Room upsert/replace strategy (`OnConflictStrategy.REPLACE`) keyed by task ID. |
| **Premature Coding Without Approval** | Critical | Enforce strict Day 6 planning boundary; **no Kotlin source code or Gradle dependency changes** will be made today. |

---

## 10. Review and Approval Status

| Status Category | Status |
| :--- | :--- |
| **Planning Status** | **DAY 6 API INTEGRATION PLANNED** |
| **Coding Status** | **NOT STARTED (Day 6 Design Only)** |
| **Codex Review** | **COMPLETED & REVISED** |
| **Trainer Approval** | **PENDING** |

---

## Verification & File Location Confirmation

- **Exact File Path:** `docs/DEVELOPMENT_PLAN.md`
- **Application Source Files Modified:** **0 application source files modified.**
