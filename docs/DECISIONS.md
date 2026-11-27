# Architecture & Design Decisions

## D7-1: Retrofit with Gson for REST API Integration
- **Decision:** Integrated Retrofit (`2.9.0`) with Gson converter for fetching remote task items from JSONPlaceholder (`GET /todos`).
- **Rationale:** Retrofit provides a clean, robust, type-safe HTTP client architecture that integrates seamlessly with Kotlin coroutines (`suspend` functions).

## D7-2: Offline-First Repository Pattern with Room Caching
- **Decision:** Implemented `refreshTasks()` in `TaskRepository` to fetch remote tasks from the API, map them to Room entities, and upsert them into the local Room database (`employee_tasks.db`).
- **Rationale:** Room remains the single source of truth for the UI (`Flow<List<Task>>`). This ensures instant app startup, offline availability, and resilience against network failures or server outages.

## D7-3: ViewModel StateFlow with Loading and Error Handling
- **Decision:** Extended `TaskListUiState` to include `isLoading` and `errorMessage` flags, supporting Loading, Content, and Error UI states.
- **Rationale:** Provides clear user feedback during background API synchronization while maintaining previously cached tasks (stale-while-revalidate / graceful fallback pattern).
