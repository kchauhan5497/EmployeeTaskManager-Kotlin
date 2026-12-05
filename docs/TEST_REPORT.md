# Day 14 – Automated Reliability Test Report

## 1. Test Environment
- **Project:** EmployeeTaskManager
- **Branch:** `feature/day14-reliability-tests`
- **Test Frameworks:** JUnit 4, Kotlin Coroutines Test (`StandardTestDispatcher`), Room Test Artifacts, WorkManager Test APIs.
- **Test Device / Emulator:** Android Emulator (`emulator-5554`, API 35 / Pixel_4 AVD).
- **Gradle Build Version:** Gradle 8.x, Android Gradle Plugin.

---

## 2. Test Categories & Test Names

### A. Room DAO Persistence Tests
- `TaskDatabasePersistenceTest#tasksAndCompletionStatusSurviveDatabaseReopen` (Instrumented)
- `TaskDatabaseMigrationTest#migration1To2_carriesOverTasks` (Instrumented)
- `TaskRepositoryTest#initialState_isEmpty` (Unit)
- `TaskRepositoryTest#addTask_validTitle_addsTaskToList` (Unit)

### B. WorkManager & Sync Reliability Tests
- `TaskReliabilityScenariosTest#scenario1_offlineCreateAndRestart_preservesPendingTaskAndSyncs`
- `TaskReliabilityScenariosTest#scenario2_networkLostDuringUpload_revertsToPendingAndAllowsRetry`
- `TaskReliabilityScenariosTest#scenario5_processDeathAndRecovery_recoversOrphanedSyncingTasks`

### C. API Error and Timeout Mapping Tests
- `TaskRepositoryRefreshTest#refreshTasks_ioFailureReturnsFailureWithOriginalException`
- `TaskRepositoryRefreshTest#refreshTasks_httpFailureReturnsFailureWithOriginalException`
- `TaskRepositoryRefreshTest#refreshTasks_cancellationIsRethrown`

### D. Duplicate Prevention & Stable ID Tests
- `TaskConcurrencyTest#test1_repeatedCompletionRequests_preventDuplicateOperations`
- `TaskSyncAndBugInvestigationTest#testBugA_retryPreservesStableTaskIdAndPreventsDuplicates`
- `TaskReliabilityScenariosTest#scenario3_repeatedTapsComplete_preventsDuplicateOperations`

### E. ViewModel State Transition & Rotation Tests
- `TaskViewModelStateTest` (Multiple loading, data, empty, and error state tests)
- `TaskReliabilityScenariosTest#scenario4_rotationDuringLoading_cancelsObsoleteAndPreservesState`

---

## 3. Test Execution Results

| Test Category | Total Executed | Passed | Failed | Blocked |
|---|---|---|---|---|
| **Unit Tests (`testDebugUnitTest`)** | 45 | 45 | 0 | 0 |
| **Instrumented Tests (`connectedDebugAndroidTest`)** | 3 | 3 | 0 | 0 |
| **Debug Build (`assembleDebug`)** | 1 | 1 | 0 | 0 |

---

## 4. Five Friday Failure Scenarios Execution

1. **Offline Create → Restart → Online Sync:**
   - *Expected:* Task saved to Room with pending state; database reopen restores task; sync successfully processes pending items when online.
   - *Result:* **PASSED** (Verified by `TaskReliabilityScenariosTest#scenario1` and `TaskDatabasePersistenceTest`).
2. **Network Lost During Upload:**
   - *Expected:* Network failure during upload catches `IOException`, retains task locally in `PENDING` state, and enables safe retry.
   - *Result:* **PASSED** (Verified by `TaskReliabilityScenariosTest#scenario2`).
3. **Repeated Taps:**
   - *Expected:* Rapid tapping of "Mark Complete" prevents duplicate execution via `completingTaskIds`, resulting in exactly one repository write.
   - *Result:* **PASSED** (Verified by `TaskConcurrencyTest`, `TaskSyncAndBugInvestigationTest`, and `TaskReliabilityScenariosTest#scenario3`).
4. **Rotation During Loading:**
   - *Expected:* Rotating or restarting operations cancels obsolete jobs (`refreshJob?.cancel()`), preventing stale results from overriding newer UI state.
   - *Result:* **PASSED** (Verified by `TaskConcurrencyTest` and `TaskReliabilityScenariosTest#scenario4`).
5. **App Process Death and Recovery:**
   - *Expected:* Tasks interrupted in `"SYNCING"` state are safely recovered to `"PENDING"` via `resetSyncingTasksToPending()`.
   - *Result:* **PASSED** (Verified by `TaskReliabilityScenariosTest#scenario5`).

---

## 5. Client vs. Server-Side Duplicate Prevention
- **Client-Side Idempotency:** The client generates a single stable UUID (`id = UUID.randomUUID().toString()`) upon task creation and uses Room DAO `@Insert(onConflict = OnConflictStrategy.REPLACE)`. Retries reuse this exact same stable ID.
- **Server-Side Limitations:** JSONPlaceholder is a mock REST API and does not guarantee server-side persistence or idempotency. Client-side protection prevents local duplication, but remote deduplication requires a backend supporting idempotency keys.
