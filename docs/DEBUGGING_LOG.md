# Debugging and Verification Log

## Day 7 REST API Integration & Warning Investigation Log — 2026-11-20

### 1. Warning Investigation: "Function refreshTasks is never used"
- **Investigation:** Investigated the static analysis warning `Function refreshTasks is never used` reported for `TaskRepository.refreshTasks()`.
- **Finding:** Determined to be a **harmless IDE false positive**. The function is actively called by `TaskViewModel.refreshTasks()` during ViewModel initialization (`init`) and manually via the **"Sync API"** button in `TaskListScreen.kt`. Static inspection tools failed to trace the coroutine flow across packages, but compilation and execution succeed fully.

### 2. Build and Automated Tests Verification
- **PASS:** `.\gradlew.bat app:assembleDebug` completed successfully with exit code 0 and `BUILD SUCCESSFUL`.
- **PASS:** `.\gradlew.bat app:testDebugUnitTest` executed successfully; **13 passed, 0 failed** (`TaskRepositoryTest`, `TaskViewModelTest`, `ExampleUnitTest`).
- **PASS:** Offline-first caching verified: repository coordinates API fetch with Room upsert, falling back to local cache on network exception.

---

## Latest verification after the landscape scrolling fix — 2026-11-18

### Build and automated tests

- **PASS:** `.\gradlew.bat app:assembleDebug` completed successfully after the scrolling change.
- **PASS:** `.\gradlew.bat app:testDebugUnitTest --rerun-tasks` completed with exit code 0 and `BUILD SUCCESSFUL`; Gradle reported 13 tests completed (5 repository, 7 ViewModel, 1 example).
- **PASS:** `.\gradlew.bat app:connectedDebugAndroidTest` completed with exit code 0 and `BUILD SUCCESSFUL` on the connected emulator.
- The instrumented suite contains one test, `tasksAndCompletionStatusSurviveDatabaseReopen`. It inserts pending and completed rows, completes a row, closes and reopens the same uniquely named Room database, then verifies the rows and completion state.
- **NOT TESTED:** End-to-end application behavior after killing and relaunching the app. The instrumented test reopens a test database; it does not kill or relaunch the app or exercise the production `employee_tasks.db` singleton path.

### Landscape scrolling and orientation checks

- **PASS:** Deployed the updated app to the emulator. In landscape, the screen's single scrollable container included the Toast action, form, summary, and task cards. A vertical swipe revealed the summary and list; a further swipe advanced through task cards.
- **PASS:** The updated portrait screen also exposed the same screen-level scrollable container and task content.
- The implementation keeps the form and summary in the header item of the screen-level `LazyColumn`; task cards remain keyed lazy items in that list. No nested lazy list is used.

### Other recorded emulator checks

- **PASS (previous same-day emulator check):** A valid task was added and the title field cleared; blank-title submission displayed `Task title cannot be empty` without increasing the task count.
- **PASS (previous same-day emulator check):** Marking a pending task complete changed its badge to Completed and removed its completion action.
- **PASS (previous same-day emulator check):** Task and completion state remained after rotating landscape and back to portrait.
- **PASS:** Tapping the Day 2 action logged `onTaskDetailButtonClicked` and `showTaskDetailToast`; lifecycle logs under `EmployeeApp` were visible during launch and rotation.
- **NOT TESTED:** The transient Toast overlay itself was not captured onscreen.

### Current architecture and traceability

The current application source uses Room via `TaskDatabase`, `TaskDao`, and `TaskRepository`. `docs/ARCHITECTURE.md` now describes this as-built implementation. Day 3 planning documents retain the earlier in-memory proposal as planning history; they should not be read as a description of the current storage implementation.
