# Employee Task Manager — As-Built Architecture

**Document version:** 3.0
**Updated:** 2026-12-01
**Scope:** Current Day 11 implementation (Room Persistence + WorkManager Reliable Background Sync)

This document describes the as-built architecture present in the application source.

## Architecture overview

The app follows a single-Activity Compose UI with a ViewModel, repository, DAO, Room database, and WorkManager background synchronization:

```mermaid
flowchart LR
    UI["TaskListScreen<br/>Single screen-level LazyColumn"]
    VM["TaskViewModel<br/>TaskListUiState and UI actions"]
    REPO["TaskRepository<br/>Maps Task and TaskEntity"]
    DAO["TaskDao<br/>Room queries and Flow"]
    DB["TaskDatabase<br/>employee_tasks.db"]
    WM["WorkManager<br/>TaskSyncManager"]
    WORKER["TaskSyncWorker<br/>CoroutineWorker"]
    API["TaskApiService<br/>Retrofit API"]

    UI -->|"User actions"| VM
    VM -->|"Add or complete task"| REPO
    REPO -->|"Insert or update"| DAO
    DAO -->|"Room Flow<List<TaskEntity>>"| REPO
    REPO -->|"Flow<List<Task>>"| VM
    VM -->|"StateFlow<TaskListUiState>"| UI
    DAO --> DB
    REPO -->|"Schedule Sync"| WM
    WM -->|"Network Constraint: CONNECTED"| WORKER
    WORKER -->|"Fetch pending tasks"| DAO
    WORKER -->|"POST task data including client ID"| API
```

## Components

### Activity and dependency setup

`MainActivity` obtains the application-scoped `TaskDatabase` singleton, creates a `TaskRepository` from its `TaskDao` and application context, and supplies the repository through `TaskViewModelFactory` to an Activity-scoped `TaskViewModel`. It hosts `TaskListScreen` inside the app theme and `Scaffold`.

### UI — `TaskListScreen.kt`

The screen collects `TaskViewModel.uiState`. A single screen-level `LazyColumn` owns vertical scrolling, rendering task cards with pending or completed badges.

### ViewModel — `TaskViewModel.kt`

The ViewModel exposes `StateFlow<TaskListUiState>` to Compose, validating inputs, maintaining form state, and delegating task additions and completions.

### Repository — `TaskRepository.kt`

The repository observes `TaskDao.observeTasks()`, handles local task mutations (`addTask`, `markTaskComplete`), and triggers background synchronization scheduling via `TaskSyncManager.scheduleSync(context)`.

### Local data — `TaskDatabase`, `TaskDao`, and `TaskEntity`

- `TaskDatabase` is a Room database version `2` with `MIGRATION_1_2`.
- `TaskEntity` includes `id`, `title`, `description`, `isCompleted`, `updatedAt`, and `syncState` (`PENDING_INSERT`, `PENDING_UPDATE`, `PENDING`, `SYNCING`, `SYNCED`, `FAILED`).
- `TaskDao` provides observers, inserts, completion updates, and pending task queries (`getPendingTasks`, `updateSyncState`).

### WorkManager & Background Sync — `TaskSyncManager` & `TaskSyncWorker`

- **`TaskSyncManager`**: Schedules unique background work using `WorkManager.enqueueUniqueWork` with `ExistingWorkPolicy.KEEP` and a connected network constraint (`NetworkType.CONNECTED`).
- **`TaskSyncWorker`**: A `CoroutineWorker` that recovers orphaned `SYNCING` rows, processes pending local task changes, transitions them through `SYNCING`, posts task data including its local ID, and records `SYNCED` after a successful HTTP response. I/O errors, HTTP 5xx, 408, and 429 return `Result.retry()` after resetting the attempted row to `PENDING`; other HTTP 4xx responses mark it `FAILED`.

### Remote API guarantees

`TaskApiService` uses JSONPlaceholder, a mock API. The client sends the local task ID in the POST body, but this does not establish that the service persists the request, retains a custom UUID, or deduplicates repeated requests. Server-side persistence, idempotency, and duplicate-free retries are **NOT VERIFIED**. The app's local state transition and WorkManager retry policy do not by themselves guarantee server-side idempotency.

## Verification recorded

- **Build:** `app:assembleDebug` completed with `BUILD SUCCESSFUL`.
- **Unit tests:** `app:testDebugUnitTest` completed with `BUILD SUCCESSFUL`; Gradle reported 34 tests completed.
- **Instrumented tests:** `app:connectedDebugAndroidTest` completed with `BUILD SUCCESSFUL`; 3 tests, 0 failed, 0 ignored, on Pixel_4 AVD (API 35). Coverage included Room migration and persistence; it did not verify the full sync pipeline.
- **Manual emulator:** App launch, task-list rendering, and completion UI update were observed. Logcat showed WorkManager scheduling and worker result `SUCCESS`; Room state and server result were not read back. Offline recovery and manual task creation remain **NOT VERIFIED**.
