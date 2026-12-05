# Employee Task Manager

An Android application developed using **Kotlin, Android Studio, Jetpack Compose, Room Database, Retrofit, WorkManager, and Kotlin Coroutines** to streamline task assignment, status updates, and workflow management between administrators and employees.

![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple?style=flat-square&logo=kotlin)
![Android SDK](https://img.shields.io/badge/Platform-Android-green?style=flat-square&logo=android)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue?style=flat-square&logo=jetpackcompose)
![Room](https://img.shields.io/badge/Database-Room-4285F4?style=flat-square&logo=android)
![Retrofit](https://img.shields.io/badge/Networking-Retrofit-009688?style=flat-square)
![WorkManager](https://img.shields.io/badge/Background-WorkManager-FF6F00?style=flat-square)
![Coroutines](https://img.shields.io/badge/Concurrency-Coroutines%20%26%20Flow-7F52FF?style=flat-square)
![Gradle](https://img.shields.io/badge/Build-Gradle%20Kotlin%20DSL-02569B?style=flat-square&logo=gradle)

---

## Table of Contents

- [Project Overview](#project-overview)
- [Technologies & Tools](#technologies--tools)
- [Architecture](#architecture)
- [Documentation Links](#documentation-links)
- [Project Directory Structure](#project-directory-structure)
- [Installation & Setup](#installation--setup)
- [Application Execution](#application-execution)
- [Development Progress & Checklist](#development-progress--checklist)
- [Day 2 Development Details](#day-2-development-details)
- [Home to Task Details Button Click Flow](#home-to-task-details-button-click-flow)
- [Testing & Verification](#testing--verification)
- [API Limitations & Remote Guarantees](#api-limitations--remote-guarantees)
- [Submission Information](#submission-information)
- [Developer Information](#developer-information)

---

## Project Overview

The **Employee Task Manager** mobile application simplifies workflow coordination between management and team members. Built using modern Android MVVM architecture, declarative UI with Jetpack Compose, local Room database persistence, WorkManager background synchronization, and Kotlin Coroutines, this application provides a robust, offline-first platform for creating tasks, tracking completion progress, recovering from network interruptions, and synchronizing data seamlessly.

---

## Technologies & Tools

The application utilizes modern Android stack technologies:

- **Kotlin:** Primary programming language leveraging modern syntax and coroutine primitives.
- **Jetpack Compose:** Declarative UI framework with Material 3 components.
- **MVVM (Model-View-ViewModel):** Architectural pattern isolating UI, state management, and repository logic.
- **Room Database:** Local SQLite abstraction library (`employee_tasks.db`, Schema v2) providing reactive `Flow` queries.
- **Retrofit:** Type-safe HTTP REST client for network communications.
- **WorkManager:** Background work scheduler managing resilient network synchronization jobs.
- **Kotlin Coroutines:** Asynchronous programming framework for non-blocking UI state flow and background work.
- **StateFlow:** Lifecycle-aware reactive state holder exposing `TaskListUiState` to Jetpack Compose.
- **Gradle Kotlin DSL:** Type-safe build configuration management (`build.gradle.kts`).

---

## Architecture

The app follows a single-Activity MVVM architecture backed by Room (`employee_tasks.db`), Retrofit, and WorkManager:

```mermaid
flowchart TD
    subgraph UI Layer [Compose UI]
        UI["TaskListScreen<br/>Single screen-level LazyColumn"]
    end

    subgraph State Layer [ViewModel & StateFlow]
        VM["TaskViewModel<br/>Exposes StateFlow<TaskListUiState>"]
    end

    subgraph Data Layer [Repository & Models]
        REPO["TaskRepository<br/>Maps Task and TaskEntity"]
    end

    subgraph Local Storage [Room Database]
        DAO["TaskDao<br/>Room queries & Flow<List<TaskEntity>>"]
        DB[(TaskDatabase<br/>employee_tasks.db v2)]
    end

    subgraph Background Sync [WorkManager]
        SCHEDULER["TaskSyncManager<br/>Schedules Unique Work"]
        WM["WorkManager<br/>Connected Network Constraint"]
        WORKER["TaskSyncWorker<br/>CoroutineWorker"]
    end

    subgraph Remote API [Network]
        API["TaskApiService<br/>Retrofit REST Client"]
        REMOTE["JSONPlaceholder API"]
    end

    UI -->|"User Actions"| VM
    VM -->|"StateFlow<TaskListUiState>"| UI
    VM -->|"Add/Complete Task"| REPO
    REPO -->|"Insert / Update Entity"| DAO
    DAO --> DB
    DAO -->|"Flow<List<TaskEntity>>"| REPO
    REPO -->|"Flow<List<Task>>"| VM
    REPO -->|"Trigger Sync"| SCHEDULER
    SCHEDULER --> WM
    WM --> WORKER
    WORKER -->|"Fetch Pending Rows"| DAO
    WORKER -->|"POST Task Data"| API
    API --> REMOTE
```

### Component Breakdown
- **UI (`TaskListScreen.kt`):** Single-screen Jetpack Compose UI owning screen-level vertical scrolling, input fields, status badges, empty states, loading indicators, and slow API / error banners.
- **ViewModel (`TaskViewModel.kt`):** Holds and exposes `StateFlow<TaskListUiState>`, validates inputs, manages job cancellation via `refreshJob?.cancel()`, tracks request generations to prevent race conditions, and guards against duplicate completions via `completingTaskIds`.
- **Repository (`TaskRepository.kt`):** Serves as the single source of truth, observing Room DAO `Flow`, mapping between domain `Task` and `TaskEntity`, executing local mutations, and triggering background sync via `TaskSyncManager`.
- **Local Persistence (`TaskDatabase`, `TaskDao`, `TaskEntity`):** Room database version `2` with `MIGRATION_1_2`. Stores tasks with client-generated UUIDs and synchronization status (`PENDING`, `SYNCING`, `SYNCED`, `FAILED`).
- **Background Sync (`TaskSyncManager`, `TaskSyncWorker`):** Schedules unique background jobs (`ExistingWorkPolicy.KEEP`) requiring `NetworkType.CONNECTED`. `TaskSyncWorker` automatically recovers orphaned `SYNCING` tasks to `PENDING` upon execution, transmits pending items, and applies exponential backoff retries on transient network errors.
- **Remote API (`TaskApiService`):** Retrofit API interface connecting to JSONPlaceholder for task retrieval and upload operations.

---

## Documentation Links

All technical specifications, architectural decisions, debugging investigations, and testing reports are accessible via the project documentation links below:

- [As-Built Architecture (`docs/ARCHITECTURE.md`)](docs/ARCHITECTURE.md)
- [Day 3 Development Plan (`docs/DEVELOPMENT_PLAN.md`)](docs/DEVELOPMENT_PLAN.md)
- [Docs Project Status (`docs/CURRENT_STATUS.md`)](docs/CURRENT_STATUS.md)
- [Docs Debugging Log (`docs/DEBUGGING_LOG.md`)](docs/DEBUGGING_LOG.md)
- [Automated Test Report (`docs/TEST_REPORT.md`)](docs/TEST_REPORT.md)
- [Offline Sync Diagram (`docs/diagrams/offline-sync.mmd`)](docs/diagrams/offline-sync.mmd)
- [REST API Contract (`docs/API_CONTRACT.md`)](docs/API_CONTRACT.md)
- [Day 12 Coroutines & UI State (`docs/DAY_12_COROUTINES_UI_STATE.md`)](docs/DAY_12_COROUTINES_UI_STATE.md)
- [Day 13 Debugging Investigation (`docs/DAY_13_DEBUGGING_INVESTIGATION.md`)](docs/DAY_13_DEBUGGING_INVESTIGATION.md)
- [Day 14 Code Review (`docs/DAY_14_CODE_REVIEW.md`)](docs/DAY_14_CODE_REVIEW.md)

---

## Project Directory Structure

```text
EmployeeTaskManager/
│
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/employeetaskmanager/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── local/
│       │   │   │   │   ├── TaskDao.kt
│       │   │   │   │   ├── TaskDatabase.kt
│       │   │   │   │   └── TaskEntity.kt
│       │   │   │   ├── model/
│       │   │   │   │   └── Task.kt
│       │   │   │   ├── remote/
│       │   │   │   │   ├── TaskApiService.kt
│       │   │   │   │   └── model/TaskResponse.kt
│       │   │   │   ├── repository/
│       │   │   │   │   └── TaskRepository.kt
│       │   │   │   └── sync/
│       │   │   │       ├── TaskSyncManager.kt
│       │   │   │       └── TaskSyncWorker.kt
│       │   │   └── ui/
│       │   │       ├── screens/
│       │   │       │   └── TaskListScreen.kt
│       │   │       ├── theme/
│       │   │       └── viewmodel/
│       │   │           ├── TaskViewModel.kt
│       │   │           └── TaskViewModelFactory.kt
│       │   └── AndroidManifest.xml
│       ├── test/java/com/example/employeetaskmanager/
│       │   ├── FakeTaskDao.kt
│       │   ├── TaskConcurrencyTest.kt
│       │   ├── TaskReliabilityScenariosTest.kt
│       │   ├── TaskRepositoryRefreshTest.kt
│       │   ├── TaskRepositoryTest.kt
│       │   ├── TaskSyncAndBugInvestigationTest.kt
│       │   ├── TaskViewModelStateTest.kt
│       │   └── TaskViewModelTest.kt
│       └── androidTest/java/com/example/employeetaskmanager/
│           ├── TaskDatabaseMigrationTest.kt
│           └── TaskDatabasePersistenceTest.kt
├── docs/
│   ├── API_CONTRACT.md
│   ├── ARCHITECTURE.md
│   ├── CODEX_REVIEW.md
│   ├── CURRENT_STATUS.md
│   ├── DAY_12_COROUTINES_UI_STATE.md
│   ├── DAY_13_DEBUGGING_INVESTIGATION.md
│   ├── DAY_14_CODE_REVIEW.md
│   ├── DEBUGGING_LOG.md
│   ├── DECISIONS.md
│   ├── DEVELOPMENT_PLAN.md
│   ├── REQUIREMENTS.md
│   ├── TEST_REPORT.md
│   └── diagrams/
│       ├── architecture.mmd
│       └── offline-sync.mmd
├── AGENTS.md
├── build.gradle.kts
├── settings.gradle.kts
├── CODE_WALKTHROUGH.md
├── CURRENT_STATUS.md
├── DEBUGGING_LOG.md
└── README.md
```

---

## Installation & Setup

1. **Install Android Studio:** Ensure Android Studio (Ladybug 2024.2+ or newer) is installed with Android SDK API 35.
2. **Clone the Repository:**
   ```bash
   git clone https://github.com/kchauhan5497/EmployeeTaskManager-Kotlin.git
   cd EmployeeTaskManager-Kotlin
   ```
3. **Open Project:** Open Android Studio, select **Open**, and choose the `EmployeeTaskManager` root directory.
4. **Gradle Sync:** Allow Android Studio to complete the Gradle sync automatically.
5. **Build Project via Command Line:**
   ```bash
   ./gradlew app:assembleDebug
   ```
   *Generated Debug APK location:*
   `app/build/outputs/apk/debug/app-debug.apk`

---

## Application Execution

1. **Configure Emulator / Physical Device:** Launch an Android Virtual Device (AVD, e.g., Pixel 4 on API 35) or connect a physical device with USB Debugging enabled.
2. **Run Application via Gradle / IDE:**
   - In Android Studio: Select `app` run configuration and click **Run** (`Shift + F10`).
   - Via Gradle CLI:
     ```bash
     ./gradlew installDebug
     ```
3. **Logcat Monitoring:** Open Logcat in Android Studio and filter by `tag:EmployeeApp` to observe lifecycle events, repository operations, and background worker activity.

---

## Development Progress & Checklist

- [x] **Day 1: Project Setup & Environment Configuration**
  - Android Studio project initialization.
  - Gradle Kotlin DSL build configuration (`build.gradle.kts`).
  - Initial repository structure setup.

- [x] **Day 2: Activity Lifecycle, Debugging Lab & Button Event Flow**
  - Override Activity lifecycle callbacks (`onCreate`, `onStart`, `onResume`, `onPause`, `onStop`).
  - `MainActivity` setup using `ComponentActivity` and Jetpack Compose `Scaffold`.
  - Logcat debug logging under tag `"EmployeeApp"`.
  - 4-step debugging lab methodology (Reproduce → Observe → Isolate → Verify).
  - Syntax error resolution for top-level function scoping.
  - Live breakpoint debugging during runtime and stack frame inspection.
  - Home screen button click event flow and Toast notification implementation.
  - Technical walkthrough document (`CODE_WALKTHROUGH.md`).

- [x] **Day 3: Plan Before Coding**
  - Requirements, user stories, edge cases, and acceptance criteria documented.
  - Architecture planning documents created (`docs/REQUIREMENTS.md`, `docs/DEVELOPMENT_PLAN.md`, `docs/ARCHITECTURE.md`).

- [x] **Day 4: Build the First Feature, Debug and Deliver**
  - Implemented initial MVVM architecture and UI state flow.
  - Verified core features: Add Task with validation, scrollable task list, status counters, and one-way completion logic.

- [x] **Day 5: Room Database & Entity Setup**
  - Integrated Room persistence library (`employee_tasks.db`).
  - Implemented `TaskEntity` data class with client UUID primary keys and `TaskDao` interface.

- [x] **Day 6: Repository Layer Refactoring & Offline First Architecture**
  - Refactored `TaskRepository` to observe Room DAO `Flow<List<TaskEntity>>`.
  - Established offline-first data flow so UI reflects local Room state instantly.

- [x] **Day 7: REST API Integration with Retrofit**
  - Created `TaskApiService` with Retrofit interface mapping JSONPlaceholder `GET /todos`.
  - Defined `TaskResponse` DTO and implemented remote-to-local task mapping.

- [x] **Day 8: Debugging Lab & Issue Resolution**
  - Investigated and fixed list state emission issues and error propagation boundaries.

- [x] **Day 9: Testing & Delivery Milestone**
  - Executed 34 unit tests and instrumented Room database persistence tests.
  - Generated debug APK (`app-debug.apk`).

- [x] **Day 10: Room Schema Version 2 Migration**
  - Added `syncState` enum field to `TaskEntity` (`PENDING`, `SYNCING`, `SYNCED`, `FAILED`).
  - Implemented and verified Room database migration `MIGRATION_1_2`.

- [x] **Day 11: Reliable Background Synchronization with WorkManager**
  - Implemented `TaskSyncManager` and `TaskSyncWorker` (`CoroutineWorker`).
  - Configured unique work policy `ExistingWorkPolicy.KEEP` with `NetworkType.CONNECTED` constraints and exponential backoff retry.

- [x] **Day 12: Coroutines & UI State Enhancement**
  - Unified state holder using `StateFlow<TaskListUiState>`.
  - Added duplicate tap protection via `completingTaskIds`.
  - Implemented obsolete coroutine job cancellation (`refreshJob?.cancel()`) with request generation tracking.
  - Added non-blocking slow API experiment simulation (6-second artificial delay).

- [x] **Day 13: Debugging Investigation & Fix Verification**
  - Investigated 3 trainer-provided bug scenarios:
    - *Bug A:* Duplicate task after retry (enforced idempotency via stable client UUIDs and `OnConflictStrategy.REPLACE`).
    - *Bug B:* Queue stuck in syncing (implemented startup recovery `resetSyncingTasksToPending()`).
    - *Bug C:* Completion reverses after screen rotation (verified ViewModel lifecycle retention and immediate Room persistence).
  - Passed 40 unit tests covering concurrency and bug scenarios.

- [x] **Day 14: Automated Reliability Tests & Final Delivery**
  - Created comprehensive automated reliability test suite (`TaskReliabilityScenariosTest.kt`) verifying all 5 Friday failure scenarios.
  - Executed full unit test suite (**45 passed, 0 failed**) and instrumented test suite (**3 passed, 0 failed**).
  - Generated final code review and reliability report (`docs/DAY_14_CODE_REVIEW.md` and `docs/TEST_REPORT.md`).

---

## Day 2 Development Details

### Activity Lifecycle Implementation

`MainActivity.kt` overrides key Android Activity lifecycle callbacks to monitor activity state transitions:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    android.util.Log.d("EmployeeApp", "MainActivity started")
    enableEdgeToEdge()
    setContent {
        EmployeeTaskManagerTheme {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Greeting(name = "Android", modifier = Modifier.padding(innerPadding))
            }
        }
    }
}

override fun onStart() {
    super.onStart()
    android.util.Log.d("EmployeeApp", "Activity Started")
}

override fun onResume() {
    super.onResume()
    android.util.Log.d("EmployeeApp", "Activity Resumed")
}

override fun onPause() {
    super.onPause()
    android.util.Log.d("EmployeeApp", "Activity Paused")
}

override fun onStop() {
    super.onStop()
    android.util.Log.d("EmployeeApp", "Activity Stopped")
}
```

### Four-Step Debugging Methodology

During Day 2 development, a 4-step debugging process was applied to isolate and resolve compilation scope errors:

1. **Reproduce:** Triggered compilation failure where `override` functions were declared outside `class MainActivity`.
2. **Observe:** Examined compiler errors: `Modifier 'override' is not applicable to 'top level function'`.
3. **Isolate:** Identified a misplaced closing brace `}` ending `class MainActivity` prematurely before callback declarations.
4. **Verify:** Encapsulated lifecycle methods within `class MainActivity` and verified build success via `./gradlew app:assembleDebug`.

---

## Home to Task Details Button Click Flow

### UI Implementation & Layout
A button labeled **"Task Detail Button Click"** is placed on the Home screen inside the `Greeting` composable function (`MainActivity.kt`). It is centered vertically below the text message inside a Jetpack Compose `Column` container.

### Functions & Responsibilities

| Function Name | Location | Responsibility | Logcat Log Message |
| :--- | :--- | :--- | :--- |
| `Greeting(...)` | `MainActivity.kt` | `@Composable` UI component rendering the Home screen layout. | N/A |
| `Button(onClick)` | `MainActivity.kt` | Event callback lambda capturing touch events. | `"Button onClick triggered"` |
| `onTaskDetailButtonClicked(...)` | `MainActivity.kt` | Intermediate handler function delegating event execution. | `"onTaskDetailButtonClicked called"` |
| `showTaskDetailToast(...)` | `MainActivity.kt` | Utility function displaying the Android Toast popup. | `"showTaskDetailToast called - displaying Toast"` |

### Execution Step Sequence

```text
User Taps "Task Detail Button Click"
  │
  ├──► Greeting(...) [Composable UI Component]
  │
  ├──► Button(onClick) [Event Callback Lambda] ──► Log: "Button onClick triggered"
  │
  ├──► onTaskDetailButtonClicked(...) [Handler Function] ──► Log: "onTaskDetailButtonClicked called"
  │
  └──► showTaskDetailToast(...) [Toast Utility] ──► Log: "showTaskDetailToast called - displaying Toast"
         │
         └──► Toast: "Button is clicked!" displayed on screen
```

---

## Testing & Verification

The application is thoroughly verified using unit tests, instrumented Android tests, and automated reliability scenarios. All test counts reflect verified execution results recorded in `docs/TEST_REPORT.md`.

### Test Execution Results

| Test Category | Command | Total Executed | Passed | Failed | Status |
|---|---|---|---|---|---|
| **Debug Build Verification** | `./gradlew app:assembleDebug` | 1 | 1 | 0 | **PASSED** |
| **Unit Test Suite** | `./gradlew app:testDebugUnitTest` | 45 | 45 | 0 | **PASSED** |
| **Instrumented Android Tests** | `./gradlew app:connectedDebugAndroidTest` | 3 | 3 | 0 | **PASSED** |

### Automated Reliability Scenarios (`TaskReliabilityScenariosTest.kt`)

1. **Offline Create → Restart → Online Sync:** Verified local persistence of pending tasks, state survival across database reopening, and successful background sync when online. (`PASSED`)
2. **Network Lost During Upload:** Simulated network failure (`IOException`), verified retention of task in `PENDING` state, and confirmed exponential backoff retry handling. (`PASSED`)
3. **Repeated Taps:** Verified that rapid repeated taps on completion are intercepted by `completingTaskIds`, preventing duplicate repository writes. (`PASSED`)
4. **Rotation During Loading:** Verified that slow loading/refresh operations are safely cancelled (`refreshJob?.cancel()`) and UI state remains consistent across rotations. (`PASSED`)
5. **App Process Death and Recovery:** Verified that tasks left in `SYNCING` state due to process termination are automatically recovered to `PENDING` via `resetSyncingTasksToPending()`. (`PASSED`)

### Running Tests Locally

- **Execute Unit Tests:**
  ```bash
  ./gradlew app:testDebugUnitTest
  ```
- **Execute Instrumented Tests (Requires Running Emulator/Device):**
  ```bash
  ./gradlew app:connectedDebugAndroidTest
  ```
- **Build Debug APK:**
  ```bash
  ./gradlew app:assembleDebug
  ```

---

## API Limitations & Remote Guarantees

The `TaskApiService` interacts with JSONPlaceholder (`https://jsonplaceholder.typicode.com`), a mock REST service:

- **Client-Side Guarantees:** The application guarantees client-side idempotency. Every task created locally receives a single, stable UUID (`id = UUID.randomUUID().toString()`). Local Room insertions use `OnConflictStrategy.REPLACE`, ensuring that sync retries update existing records rather than creating duplicate local tasks.
- **Server-Side Limitations:** JSONPlaceholder is a mock API. A successful `HTTP 201 Created` or `HTTP 200 OK` POST response does **NOT** establish persistent server-side storage. The mock service does not retain client-supplied UUIDs or guarantee duplicate-free processing upon retry. Production deployments require a dedicated backend supporting server-side idempotency keys.

---

## Submission Information

- **GitHub Repository:** [https://github.com/kchauhan5497/EmployeeTaskManager-Kotlin.git](https://github.com/kchauhan5497/EmployeeTaskManager-Kotlin.git)
- **Active Submission Branch:** `feature/day14-reliability-tests`
- **Latest Commit Hash:** `884c5d2` (`884c5d2891396a5f78235213606f52aa8e7a0e5b`)
- **Debug APK Location:**  
  Building the project via `./gradlew app:assembleDebug` produces the output APK at:  
  `app/build/outputs/apk/debug/app-debug.apk`
- **Testing Evidence & Presentation Artifacts:**
  - Testing Evidence Word Document: `EmployeeTaskManager_Testing_Evidence.docx/Testing Evidence..docx`
  - Background Sync Presentation: `presentation/submission/Day11_Reliable_Background_Sync_Presentation.pptx`

---

## Developer Information

- **Developer:** [kchauhan5497](https://github.com/kchauhan5497)
- **Repository:** [EmployeeTaskManager-Kotlin](https://github.com/kchauhan5497/EmployeeTaskManager-Kotlin)
