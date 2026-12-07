# Store Visit Management System — Week 4 Development Plan

**Document Version:** 1.0  
**Date:** 2026-12-03 (Week 4 – Day 15)  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Development Overview & Milestones

Week 4 expands the **Employee Task Manager** into a complete **Store Visit Management System**. Development is structured across 5 daily milestones (Days 15–19) executed on isolated feature branches.

---

## 2. Day-by-Day Implementation Roadmap

```mermaid
timeline
    title Week 4 Development Roadmap
    Day 15 (Monday) : Foundation & Auth : Architecture Docs : Mock Auth & Session : Store Selection UI : Unit Tests
    Day 16 (Tuesday) : Store Visit Core : Visit Logging Domain : Room Schema v3 : Check-In/Check-Out Flow
    Day 17 (Wednesday) : Stock & Audit Data : Inventory Audit Form : Image Attachment Helper : Local Draft Storage
    Day 18 (Thursday) : Offline Sync & WorkManager : Visit Sync Worker : Background Upload : Conflict Resolution
    Day 19 (Friday) : Reports & Final Delivery : Store Visit Dashboard : End-to-End Reliability Suite : Final Submission
```

### Day 15 (Monday) — Foundation, Auth & Store Selection (TODAY)
- **Phase 1: Planning:** Create `WEEK4_REQUIREMENTS.md` and `WEEK4_DEVELOPMENT_PLAN.md`.
- **Phase 2: Design:** Create `WEEK4_ARCHITECTURE.md`, Mermaid diagrams (`store-visit-architecture.mmd`, `store-visit-database.mmd`, `store-visit-sync-flow.mmd`), and `WEEK4_API_CONTRACT.md`.
- **Phase 3: Codex Review:** Document design evaluation, risks, and mitigations in `WEEK4_CODEX_REVIEW.md`.
- **Phase 4: Implementation:**
  - Build `AuthRepository`, `AuthApiService` (mock), and `SessionManager`.
  - Build `LoginViewModel`, `LoginUiState`, and `LoginScreen`.
  - Build `StoreRepository`, `StoreApiService` (mock), `StoreSelectionViewModel`, and `StoreSelectionScreen`.
  - Wire `StoreVisitApp` top-level Compose navigation container.
  - Implement Unit Tests (`AuthRepositoryTest`, `LoginViewModelTest`, `StoreRepositoryTest`, `StoreSelectionViewModelTest`).
  - Verify build (`app:assembleDebug`) and non-regression of Week 1–3 features.

### Day 16 (Tuesday) — Store Visit Recording & Check-In Flow
- Define `StoreVisit` domain model and Room entity `StoreVisitEntity`.
- Implement Check-In and Check-Out timestamping with GPS/location metadata.
- Build `VisitRepository` and `VisitViewModel`.

### Day 17 (Wednesday) — Inventory Audit & Stock Collection
- Implement stock audit form (SKU count, out-of-stock flags, promotional displays).
- Build local draft saving in Room database.

### Day 18 (Thursday) — Offline Visit Sync & WorkManager
- Build `StoreVisitSyncWorker` (`CoroutineWorker`) for background uploading of completed store visits.
- Handle retry policies, offline queueing, and network constraints.

### Day 19 (Friday) — Dashboard, Reports & Final Delivery
- Build Store Visit Summary Dashboard and audit compliance report.
- Execute automated end-to-end reliability tests and finalize submission package.

---

## 3. Dependencies & Architecture Isolation

To prevent breaking existing Week 1–3 functionality:
- New features are organized into isolated packages under `com.example.employeetaskmanager`:
  - `data/auth/` (Auth model, SessionManager, AuthRepository)
  - `data/store/` (Store model, StoreRepository)
  - `ui/auth/` (LoginScreen, LoginViewModel)
  - `ui/store/` (StoreSelectionScreen, StoreSelectionViewModel)
  - `ui/navigation/` (`StoreVisitApp`, `Screen` routes)
- Existing `data/local/` (TaskDatabase, TaskDao, TaskEntity), `data/repository/TaskRepository`, and `ui/screens/TaskListScreen` remain untouched and functional.

---

## 4. Risk Analysis & Mitigation Strategies

| Risk | Severity | Impact | Mitigation Strategy |
| :--- | :--- | :--- | :--- |
| **1. Regression of Week 1–3 Task Features** | High | Existing task features break when adding navigation | Encapsulate new screens in `StoreVisitApp` container; run existing unit and instrumented tests. |
| **2. Session Insecurity** | Medium | User credentials or tokens leaked | Use `SessionManager` wrapping private `SharedPreferences`; never store plaintext passwords. |
| **3. UI State Loss on Rotation** | Medium | Login form input or store search text lost on rotation | Scope ViewModels to Activity / Compose navigation backstack entry. |
| **4. Network Latency / Mock Failure** | Low | UI hangs during login or store fetch | Enforce coroutine `Dispatchers.IO` with artificial delay simulation and error handling wrappers. |

---

## 5. Verification & Testing Strategy

- **Unit Tests:** `AuthRepositoryTest`, `LoginViewModelTest`, `StoreRepositoryTest`, `StoreSelectionViewModelTest`.
- **Build Verification:** Execute `./gradlew app:assembleDebug` and `./gradlew app:testDebugUnitTest`.
- **Manual Emulator Verification:** Verify login, session retention, store search/filtering, store selection, and logout.
