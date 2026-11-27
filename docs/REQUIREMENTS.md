# Employee Task Manager - Requirements Document

**Document Version:** 1.3 (Day 6 API Planning & Requirements)  
**Phase:** Week 2 — Tuesday (Day 6): Design Before Implementation (API Integration Planning)  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Project Objective

The objective of the **Employee Task Manager** application is to provide a streamlined mobile interface for employees to view assigned tasks, create new tasks, update task completion status, and monitor task status in real time using modern Android and Jetpack Compose standards. 

Building upon the completed local Room persistence layer, **Day 6 planning** introduces requirements for asynchronous, API-backed task retrieval from a remote mock service using an offline-first architecture.

---

## 2. Scope

### In-Scope Capabilities (Week 1 & Day 4 Baseline)
- Displaying a list of employee tasks with titles, descriptions, and completion status.
- Interface for adding new tasks with validation.
- Marking pending tasks as complete.
- Persistent local storage via Room (`employee_tasks.db`).
- Visual status indicators distinguishing pending and completed tasks.
- Maintaining compatibility with existing Day 1 and Day 2 activity lifecycle tracking and logging.

### In-Scope Planning Capabilities (Day 6 API Integration)
- Planning remote task retrieval from a mock REST API endpoint (`GET /tasks`).
- Handling remote UI states: **Loading**, **Success**, **Empty**, **Offline / Network Failure**, and **Server Error (5xx)**.
- Defining offline-first caching where successful API responses populate the local Room database, ensuring seamless offline availability.

---

## 3. Functional Requirements

| Requirement ID | Component | Description |
| :--- | :--- | :--- |
| **FR-1** | Task List View | The system shall display a list of all current tasks showing their title, description, and status. |
| **FR-2** | Add Task | The system shall provide an input interface allowing employees to submit a new task with a title and optional description. |
| **FR-3** | Mark Complete | The system shall allow employees to mark a Pending task as Completed. Completion is one-way and idempotent. |
| **FR-4** | Status Visibility | The system shall visually distinguish between "Pending" and "Completed" tasks using clear status badges or indicators. |
| **FR-5** | Input Validation | The system shall reject blank or whitespace-only task titles after trimming. |
| **FR-6** | Remote Task Retrieval (New) | The system shall support fetching remote tasks from a mock backend API when network connectivity is available. |
| **FR-7** | Offline-First Caching (New) | The system shall cache fetched remote tasks into the local Room database so that tasks remain accessible offline. |
| **FR-8** | Remote UI States (New) | The system shall manage and render distinct UI states during remote synchronization: Loading indicator, Success list, Empty placeholder, Offline fallback notice, and Server Error alert. |

---

## 4. Non-Functional Requirements

| Requirement ID | Category | Description |
| :--- | :--- | :--- |
| **NFR-1** | Usability | The user interface shall use Jetpack Compose and Material 3 design principles for a clean, intuitive layout. |
| **NFR-2** | Performance | Task additions, remote synchronization, and status updates should occur without blocking the main UI thread. |
| **NFR-3** | Compatibility | The application shall be compatible with Android API 24+ (minSdk 24, targetSdk 37). |
| **NFR-4** | Architecture | Code shall follow separation of concerns separating Compose UI, State management, Repository abstraction, and Remote/Local data sources. |
| **NFR-5** | Preservation | Existing Day 1 and Day 2 functionality (Activity lifecycle callbacks, `MainActivity.kt` logging, and Toast handlers) and Day 4 Room persistence shall remain untouched and fully operational. |

---

## 5. User Stories

- **US-1 (View Tasks):**  
  *As an employee, I want to view my list of assigned tasks so that I can see what work needs to be done.*

- **US-2 (Add Task):**  
  *As an employee, I want to add a new task so that I can track additional work assigned to me.*

- **US-3 (Mark Task Complete):**  
  *As an employee, I want to mark a task as complete so that my task list reflects my progress.*

- **US-4 (See Task Status):**  
  *As an employee, I want to clearly see the status of each task so that I can distinguish between pending and completed tasks.*

- **US-5 (Fetch Remote Tasks - New):**  
  *As an employee, I want the app to fetch the latest tasks from the server when I open the screen, so that I always see up-to-date assignments.*

- **US-6 (Offline & Error Handling - New):**  
  *As an employee, I want the app to gracefully show cached tasks when I am offline or display an error message if the server fails, so that I am never left staring at a broken screen.*

---

## 6. Edge Cases & Remote UI States

1. **Empty Task List:**  
   When no tasks exist locally or remotely, the system displays an explicit empty state placeholder message (*"No tasks available"*).

2. **Empty Task Title:**  
   If an employee attempts to submit a task with an empty or whitespace-only title, the system blocks creation and displays an inline validation error (*"Task title cannot be empty"*).

3. **Loading State:**  
   When fetching tasks from the mock API, a shimmer or circular progress indicator is displayed while preserving previously cached local tasks (stale-while-revalidate pattern) or presenting a full-screen loader if no cache exists.

4. **Network Failure / Offline State:**  
   When the device lacks internet connectivity, the repository catches the `IOException`, falls back gracefully to the local Room database cache, and displays a subtle offline banner while rendering locally available tasks.

5. **Server Error (5xx / 4xx):**  
   If the remote server returns a 500 Internal Server Error or 404 Not Found, the application logs the error, falls back to the local Room cache, and displays an informative snackbar or error banner (*"Unable to sync with server. Showing cached tasks."*).

6. **Malformed JSON / Invalid Response:**  
   If the API returns unexpected or malformed JSON data, the parser handles parsing exceptions safely without crashing the app, retaining local fallback data.

---

## 7. Acceptance Criteria

### AC-1: View Task List
- **Given** the employee opens the Task Manager application with existing tasks,
- **When** the task screen renders,
- **Then** all tasks are displayed in a scrollable list with their title, description, and status.

### AC-2: Empty Task List Display
- **Given** the task list contains zero tasks,
- **When** the screen renders,
- **Then** an empty state indicator with the text `"No tasks available"` is displayed.

### AC-3: Add Valid Task
- **Given** the employee is on the task input interface,
- **When** the employee enters `"Prepare Q3 Presentation"` into the title field and taps `"Add Task"`,
- **Then** the task is added to the list with `"Pending"` status, and the title input field is cleared.

### AC-4: Reject Blank Task Title
- **Given** the task title field is blank or contains only spaces,
- **When** the employee taps `"Add Task"`,
- **Then** the task is not added, and an error message `"Task title cannot be empty"` is displayed.

### AC-5: Mark Task as Complete
- **Given** a task in the list has status `"Pending"`,
- **When** the employee taps the `"Complete"` action button on that task,
- **Then** the task status updates to `"Completed"`, and its visual badge reflects completion.

### AC-6: Day 1 & Day 2 Preservation
- **Given** the app is compiled and launched,
- **When** `MainActivity` lifecycle events occur or Day 2 buttons are tapped,
- **Then** `Logcat` debug logs under tag `"EmployeeApp"` and Day 2 Toast handlers execute without errors or regression.

### AC-7: One-Way, Idempotent Completion
- **Given** a task is Pending,
- **When** the employee marks it complete,
- **Then** its status becomes Completed and remains Completed after any repeated completion action.

### AC-8: API Loading State (New)
- **Given** the app initiates a remote task fetch,
- **When** the network request is in flight,
- **Then** the UI reflects a loading state (e.g., refreshing indicator or shimmer) without freezing interaction.

### AC-9: Successful API Sync & Caching (New)
- **Given** the mock API returns a successful list of remote tasks,
- **When** the repository receives the response,
- **Then** tasks are saved into the local Room database and emitted reactively to the UI via Room `Flow`.

### AC-10: Offline Fallback (New)
- **Given** the device has no internet connection,
- **When** the app attempts to fetch remote tasks,
- **Then** the network exception is caught, cached Room tasks are displayed, and an offline notification banner is shown.

### AC-11: Server Error Handling (New)
- **Given** the server returns an HTTP 500 error,
- **When** task synchronization is attempted,
- **Then** the error is handled gracefully, local cached data is displayed, and a server error message is shown to the user.

---

## 8. Out-of-Scope Features

- Task Priority and Due Date Fields (Out of scope).
- User authentication and role-based access control (Admin vs. Employee).
- Real-time WebSockets or push notifications for server changes.

---

## 9. Assumptions and Constraints

### Data Persistence & API Assumptions
- **Mock API Service:** Assumes a standard REST mock API endpoint (e.g., JSONPlaceholder or MockAPI) returning JSON arrays of task objects.
- **Offline-First Principle:** Local Room database remains the single source of truth for the UI (`Flow<List<Task>>`), ensuring fast startup and offline resilience.
- **Planning Phase Constraint:** No actual networking code or dependencies will be added today (Day 6 planning only).

### Project Constraints
1. **Source Code Protection:** All existing Day 1, Day 2, and Day 4 implementations (`MainActivity.kt`, Room persistence, ViewModels, Compose UI) must remain 100% intact and functional.
2. **Build File Protection:** No edits to `app/build.gradle.kts`, `gradle/libs.versions.toml`, or `AndroidManifest.xml` during planning.
3. **Trainer Approval:** Trainer approval status remains **PENDING**.

---

## Verification & File Location Confirmation

- **Exact File Path:** `docs/REQUIREMENTS.md`
- **Application Source Files Modified:** **0 application source files modified.**
