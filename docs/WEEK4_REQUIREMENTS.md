# Store Visit Management System — Week 4 Requirements

**Document Version:** 1.0  
**Date:** 2026-12-03 (Week 4 – Day 15)  
**Project:** `EmployeeTaskManager-Kotlin` (`com.example.employeetaskmanager`)  

---

## 1. Project Overview

The **Store Visit Management System** extends the existing Employee Task Manager Android application to support retail field operations. Field representatives (store visitors) conduct physical audits, record store visits, track inventory/stock levels, and complete compliance tasks for assigned retail stores.

The system requires secure authentication, assigned store selection, offline-first visit tracking, and seamless background synchronization while preserving all previous Week 1–3 task management features.

---

## 2. User Roles

1. **Field Representative / Store Visitor (Primary Role):**
   - Logs into the mobile application using assigned credentials.
   - Views a list of assigned retail stores.
   - Searches and selects a target store for a visit.
   - Logs out securely to clear session state.
   - Accesses assigned tasks and store audit tools.

2. **Store Manager / Administrator (System Context):**
   - Assigns retail stores and audit schedules to field representatives via backend API.
   - Monitors visit compliance, task execution, and stock reports.

---

## 3. Functional Requirements (Day 15 Scope)

### FR-1: User Authentication (Login)
- **FR-1.1:** Display a clean, professional login interface rendered in Jetpack Compose.
- **FR-1.2:** Accept username/email and password inputs.
- **FR-1.3:** Perform client-side validation to ensure inputs are non-empty and non-whitespace before submitting.
- **FR-1.4:** Authenticate credentials against a mock REST API service (`AuthRepository`).
- **FR-1.5:** Support reactive UI states: `IDLE`, `LOADING` (with progress indicator), `SUCCESS` (session stored), and `ERROR` (inline error banner).
- **FR-1.6:** Securely persist the active session token, user ID, user name, and email locally via `SessionManager` (using `SharedPreferences`).
- **FR-1.7:** Auto-login on application launch if a valid, unexpired session exists.

### FR-2: Session Termination (Logout)
- **FR-2.1:** Provide an accessible Logout action in the top app bar / store header.
- **FR-2.2:** Clear active session tokens, cached user details, and selected store state upon logout.
- **FR-2.3:** Instantly navigate back to the Login screen upon logout.
- **FR-2.4:** Prevent unauthenticated navigation to store selection or task management screens once logged out.

### FR-3: Assigned Store Selection & Search
- **FR-3.1:** Fetch assigned retail stores for the authenticated user from the store repository / API.
- **FR-3.2:** Display assigned stores in a clean Compose `LazyColumn` showing Store Name, Code, Address, City, Contact Person, and Status badge.
- **FR-3.3:** Provide a search input field enabling real-time filtering of assigned stores by name, code, or address.
- **FR-3.4:** Support UI states: `LOADING` (skeleton/shimmer or spinner), `SUCCESS` (populated list), `EMPTY` (search result empty prompt), and `ERROR` (retry affordance).
- **FR-3.5:** Allow the field representative to tap and select a store.
- **FR-3.6:** Persist the selected store ID and details in memory/session and display the selected store banner prominently in the app.

### FR-4: Integration & Backward Compatibility
- **FR-4.1:** Preserve all existing Week 1–3 task management features (`TaskListScreen`, `TaskViewModel`, Room database, WorkManager sync).
- **FR-4.2:** Maintain all Day 1 & Day 2 Activity lifecycle callbacks (`onStart`, `onResume`, `onPause`, `onStop`), Logcat logging (`tag:EmployeeApp`), and Toast event handlers (`showTaskDetailToast`).

---

## 4. Non-Functional Requirements

- **NFR-1 (Security):** Never hardcode production credentials. Session tokens must be stored safely in private local storage (`SessionManager`).
- **NFR-2 (Performance):** UI state emissions via `StateFlow` must render at 60 FPS without UI thread blocking.
- **NFR-3 (Offline Resilience):** Session and store selection states must survive process destruction and screen rotation.
- **NFR-4 (Maintainability & Architecture):** Follow MVVM + Repository pattern with strict separation of UI, domain, and data layers.
- **NFR-5 (Testability):** Authentication validation, login flows, session clearing, and store filtering must be 100% unit testable using coroutine test dispatchers.

---

## 5. Scope of Day 15 Implementation

| Feature | Day 15 Status |
| :--- | :--- |
| Mock Authentication API & DTOs | **IN SCOPE** |
| Session Manager (Local Auth Persistence) | **IN SCOPE** |
| Login Composable Screen & ViewModel | **IN SCOPE** |
| Logout & Session Clearing | **IN SCOPE** |
| Assigned Store Model & Mock Store API | **IN SCOPE** |
| Store Selection Screen & ViewModel | **IN SCOPE** |
| Main Navigation Container (`StoreVisitApp`) | **IN SCOPE** |
| Unit Tests (Auth, Session, Store Selection) | **IN SCOPE** |
| Build & Regression Verification | **IN SCOPE** |
| Store Audit Checklist & Photo Capture | *Planned for Day 16–18* |
| Store Visit Room Database Schema & Worker | *Planned for Day 16–19* |

---

## 6. Acceptance Criteria

1. Entering blank email or password shows inline validation error `"Email and password cannot be empty"`.
2. Valid mock login (`user@company.com` / `password123` or any non-empty mock credentials) succeeds, saves session, and navigates to Assigned Stores.
3. Invalid login credentials return an error state displaying `"Invalid credentials"`.
4. Assigned stores load cleanly with search bar; typing in search bar filters stores dynamically.
5. Selecting a store updates selected store state and opens main workspace containing store summary and task manager.
6. Clicking Logout clears session data and immediately returns user to Login screen.
