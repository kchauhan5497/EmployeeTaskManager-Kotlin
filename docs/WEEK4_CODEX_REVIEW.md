# Store Visit Management System — Day 15 Codex Review & Architectural Assessment

**Document Version:** 1.0  
**Date:** 2026-12-03 (Week 4 – Day 15)  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Executive Summary

A comprehensive architectural and design review was conducted for Day 15 of the **Store Visit Management System**. The assessment evaluated the planned authentication, session management, assigned store selection, state flow design, and backward compatibility with Week 1–3 task management components.

---

## 2. Review Findings & Identified Risks

### Category 1: Architectural & Session Management Weaknesses
- **Finding:** Storing raw authentication tokens or user credentials in unencrypted `SharedPreferences` introduces local security vulnerabilities if a device is rooted or compromised.
- **Decision & Resolution:** Implemented `SessionManager` wrapping `SharedPreferences` with private mode (`Context.MODE_PRIVATE`). Plaintext passwords are **never** stored in session state; only session tokens and public user profile details are retained.

### Category 2: UI State & Navigation Integrity
- **Finding:** Navigating between `LoginScreen`, `StoreSelectionScreen`, and `TaskListScreen` without clear backstack isolation could allow users to press the system Back button after logging out and re-enter authenticated screens.
- **Decision & Resolution:** Configured single top-level `StoreVisitApp` navigation state. Logging out clears session state and resets the UI route to `LoginScreen`, popping all previous backstack entries.

### Category 3: Database & Multi-Store Task Isolation
- **Finding:** Existing `TaskEntity` records in Room were not tagged with a `storeId`, meaning tasks from different stores could bleed into a single global task list.
- **Decision & Resolution:** Preserved existing Room database schema v2 for Day 15 to maintain 100% backward compatibility with Week 1–3 instrumented tests. In Day 16, a non-breaking Room migration (v2 $\rightarrow$ v3) will introduce `storeId: String? = null` to isolate store-specific tasks cleanly.

### Category 4: Testing & Concurrency Gaps
- **Finding:** Coroutine UI state changes in ViewModels (`LoginViewModel`, `StoreSelectionViewModel`) must be tested deterministically without depending on real Android main thread dispatchers.
- **Decision & Resolution:** Built unit tests utilizing Kotlin Coroutines `StandardTestDispatcher` and `FakeAuthRepository` / `FakeStoreRepository` to verify input validation, successful auth, failed auth, store searching, and session clearing.

---

## 3. Decision Log

| Decision ID | Decision Made | Rationale |
| :--- | :--- | :--- |
| **DEC-15-01** | Create isolated packages (`data/auth`, `data/store`, `ui/auth`, `ui/store`, `ui/navigation`) | Guarantees zero regression on existing Week 1–3 task management codebase. |
| **DEC-15-02** | Synthetic mock network delays (300ms) in mock repositories | Simulates realistic async network latency and exercises loading progress indicators in Compose UI. |
| **DEC-15-03** | Reactive `StateFlow` store filtering | Enables instant, smooth 60 FPS store search filtering as the user types without UI thread stutter. |
| **DEC-15-04** | Wrap `MainActivity` in `StoreVisitApp` | Maintains all Day 1 Activity lifecycle overrides (`onStart`, `onResume`), Logcat tags (`EmployeeApp`), and Day 2 Toast handlers (`showTaskDetailToast`). |

---

## 4. Verification Checklist

- [x] Architecture documents created (`WEEK4_ARCHITECTURE.md`, `WEEK4_REQUIREMENTS.md`, `WEEK4_DEVELOPMENT_PLAN.md`).
- [x] Mermaid diagrams created (`store-visit-architecture.mmd`, `store-visit-database.mmd`, `store-visit-sync-flow.mmd`).
- [x] REST API contract documented (`WEEK4_API_CONTRACT.md`).
- [x] Security assessment: No hardcoded real credentials; private session storage.
- [x] Unit test strategy established for Auth and Store Selection.
