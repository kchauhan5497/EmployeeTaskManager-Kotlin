# Employee Task Manager — As-Built Architecture

**Document version:** 3.0
**Updated:** 2026-11-18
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
    WORKER -->|"Idempotent sync"| API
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
- **`TaskSyncWorker`**: A `CoroutineWorker` that fetches pending local tasks, transitions their sync states (`PENDING` -> `SYNCING` -> `SYNCED`), handles idempotent synchronization, and applies exponential backoff retry criteria (`BackoffPolicy.EXPONENTIAL`) for transient network failures while gracefully capturing permanent client errors (`FAILED`).

## Verification recorded

- **Build:** `app:assembleDebug` succeeded.
- **Unit tests:** `app:testDebugUnitTest` completed successfully; **34 tests passed, 0 failed, 0 skipped**.
- **Instrumented tests:** `app:connectedDebugAndroidTest` completed successfully (including `TaskDatabaseMigrationTest` and `TaskDatabasePersistenceTest`).
