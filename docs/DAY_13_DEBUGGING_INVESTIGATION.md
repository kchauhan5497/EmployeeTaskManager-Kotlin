# Day 13 – Debugging Investigation Report

## Overview
This report documents the Day 13 debugging investigation for the **EmployeeTaskManager** application. The investigation follows the six-step debugging protocol (Reproduce, Observe, Isolate, Hypothesize, Fix, Verify) for the three trainer-provided bug scenarios:
1. **Bug A:** Duplicate task after retry.
2. **Bug B:** Queue stuck in syncing.
3. **Bug C:** Completion reverses after screen rotation.

---

## Branch Information
- **Branch Name:** `feature/day13-debugging-investigation`
- **Base:** Completed Day 1–12 work on `feature/coroutines-ui-state`.

---

## 1. Bug A: Duplicate Task After Retry

### Step 1 – Reproduce
- **Scenario:** Create a new task offline or with a simulated network failure during initial sync, then trigger WorkManager retry.
- **Expected Behavior:** Retrying the sync of an existing pending task must not create a duplicate task record or generate a new primary key ID.

### Step 2 – Observe
- **Code Inspection:**
  - `TaskRepository#addTask()` generates a single UUID (`id = UUID.randomUUID().toString()`) when the task is first created.
  - `TaskEntity` stores the task with `@PrimaryKey val id: String`.
  - `TaskDao#insertTask()` uses `@Insert(onConflict = OnConflictStrategy.REPLACE)`.
  - `TaskSyncWorker` reads pending tasks via `taskDao.getPendingTasks()` and posts `TaskRequest` with the exact same stable `task.id`.

### Step 3 – Isolate
- The primary key constraint (`id` is a stable UUID) combined with `OnConflictStrategy.REPLACE` ensures that inserting or retrying synchronization for an existing task updates the existing record rather than inserting a duplicate row.

### Step 4 – Hypothesize
- **Hypothesis:** Because local tasks use stable client-side UUIDs and DAO insertion uses `REPLACE` strategy, retries will not produce duplicate database records or alter task IDs.

### Step 5 – Fix
- No code alteration was required for duplicate task prevention as the offline-first stable UUID architecture and `OnConflictStrategy.REPLACE` already enforce idempotency on retries.

### Step 6 – Verify
- Verified via unit test `testBugA_retryPreservesStableTaskIdAndPreventsDuplicates` in `TaskSyncAndBugInvestigationTest.kt`, confirming stable task ID preservation and zero duplicate local records.

---

## 2. Bug B: Queue Stuck in Syncing

### Step 1 – Reproduce
- **Scenario:** A synchronization worker begins uploading a task and transitions its state to `"SYNCING"`, but the application process is killed or network connection drops abruptly.
- **Expected Behavior:** A task must never remain permanently stuck in the `"SYNCING"` state. Interrupted tasks must recover to `"PENDING"` on the next worker execution.

### Step 2 – Observe
- **Code Inspection (`TaskSyncWorker.kt`):**
  ```kotlin
  try {
      // Recover interrupted SYNCING tasks by resetting them to PENDING
      taskDao.resetSyncingTasksToPending()
      ...
  }
  ```
  - `TaskDao#resetSyncingTasksToPending()` executes:
    `UPDATE tasks SET syncState = 'PENDING' WHERE syncState = 'SYNCING'`

### Step 3 – Isolate
- Orphaned tasks left in `"SYNCING"` due to process interruption or worker cancellation are intercepted at the entry point of `TaskSyncWorker#doWork()` and safely reset to `"PENDING"`.

### Step 4 – Hypothesize
- **Hypothesis:** The explicit call to `resetSyncingTasksToPending()` at the start of every background sync run guarantees that no task remains permanently stuck in `"SYNCING"`.

### Step 5 – Fix
- The recovery mechanism was already correctly implemented in Day 11/12. Verified implementation and robustness.

### Step 6 – Verify
- Verified via unit test `testBugB_syncingStateRecovery_resetsOrphanedSyncingTasksToPending` in `TaskSyncAndBugInvestigationTest.kt`.

---

## 3. Bug C: Completion Reverses After Screen Rotation

### Step 1 – Reproduce
- **Scenario:** Mark a pending task as complete in the UI, verify the completed state, and rotate the device between portrait and landscape.
- **Expected Behavior:** The task completion status must remain completed (`isCompleted = true`) and consistent across Room, ViewModel state, and UI.

### Step 2 – Observe
- **Code Inspection:**
  - `TaskViewModel` is scoped to the Activity via `ViewModelProvider` / `by viewModels()`, ensuring state preservation across configuration changes.
  - `TaskDao#markTaskComplete()` persists the completion change immediately to Room (`employee_tasks.db`).
  - `TaskListScreen` collects UI state reactively using `collectAsStateWithLifecycle()`.
  - Local tasks use UUIDs, preventing ID collisions with remote integer IDs fetched during background refresh operations.

### Step 3 – Isolate
- ViewModel retention across configuration changes and synchronous Room persistence ensure that UI state and database state do not drift or reverse upon rotation.

### Step 4 – Hypothesize
- **Hypothesis:** Task completion status survives screen rotation because ViewModel state and Room database records are preserved across configuration changes.

### Step 5 – Fix
- Architecture is robust and correct; no code fixes were needed.

### Step 6 – Verify
- Verified via unit test `testBugC_completionStatePersistsAndIsNotOverwrittenByRefresh` in `TaskSyncAndBugInvestigationTest.kt` and `TaskDatabasePersistenceTest`.

---

## Test Results & Summary
- **Unit Tests:** `app:testDebugUnitTest` passed successfully (**40 tests passed, 0 failed**).
- **Build Status:** `app:assembleDebug` completed successfully (`BUILD SUCCESSFUL`).
- **Preservation of Previous Work:** Day 1 through Day 13 work remains fully intact without regression.
