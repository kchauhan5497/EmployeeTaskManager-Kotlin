# Employee Task Manager - REST API Contract

**Document Version:** 1.0
**Phase:** Day 7 — REST API Integration
**Project:** `EmployeeTaskManager-Kotlin`

---

## 1. Overview

This document specifies the REST API contract used for fetching remote tasks in the Employee Task Manager application. The application integrates with the JSONPlaceholder public REST API for todo items (`GET /todos`), utilizing Retrofit with Gson serialization and an offline-first Room caching strategy.

---

## 2. API Endpoint Specification

- **Provider / Service:** JSONPlaceholder (`https://jsonplaceholder.typicode.com`)
- **HTTP Method:** `GET`
- **Endpoint URL:** `https://jsonplaceholder.typicode.com/todos`
- **Query Parameters:** None
- **Headers:** `Content-Type: application/json`

---

## 3. Sample JSON Response (`HTTP 200 OK`)

```json
[
  {
    "userId": 1,
    "id": 1,
    "title": "delectus aut autem",
    "completed": false
  },
  {
    "userId": 1,
    "id": 2,
    "title": "quis ut nam facilis et officia qui",
    "completed": false
  },
  {
    "userId": 1,
    "id": 3,
    "title": "fugiat veniam minus",
    "completed": true
  }
]
```

---

## 4. Data Transfer Object (DTO) Model

The raw JSON response maps to `TaskResponse`:

```kotlin
data class TaskResponse(
    val userId: Int,
    val id: Int,
    val title: String,
    val completed: Boolean
)
```

---

## 5. Mapping Rules to Local Domain (`Task`) & Entity (`TaskEntity`)

When remote tasks are fetched successfully, they are mapped into local Room entities (`TaskEntity`) using the following rules:
- **`id`**: Converted from `Int` to `String` (e.g., `id.toString()`) to ensure unique string identification.
- **`title`**: Trimmed string title (`title.trim()`).
- **`description`**: Defaults to an empty string `""` since remote todo items do not provide a separate description.
- **`isCompleted`**: Mapped directly from `completed` boolean (`completed` $\rightarrow$ `isCompleted`).

---

## 6. Error Handling & Offline Fallback (Day 7 read path)

- **Network Failure / Offline (`IOException`):** The repository reports refresh failure; Room remains the local source of task data.
- **Server Errors (5xx / 4xx):** The refresh path reports failure and retains locally stored tasks.
- **Empty Response:** The repository processes an empty response without deleting existing local rows.

## 7. Day 11 Task Upload and Mock-Service Limitation

The Day 11 implementation adds `POST /todos` through `TaskApiService.createTask`. The request body contains the local task ID, title, and completion value. JSONPlaceholder is a mock API: a successful response is not proof of persistent storage. The service does not guarantee retention of a custom UUID or duplicate-free processing when a request is retried. Server persistence, idempotency, and end-to-end synchronization are **NOT VERIFIED**.
