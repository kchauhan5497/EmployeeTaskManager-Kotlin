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

## 6. Error Handling & Offline Fallback

- **Network Failure / Offline (`IOException`):** Caught safely by the repository; the application falls back to existing Room cached tasks (`employee_tasks.db`) and exposes an offline notification banner or message.
- **Server Errors (5xx / 4xx):** Caught via Retrofit/HttpException; logs the error and gracefully falls back to local Room database cache.
- **Empty Response:** Handled by Room upsert; if the server returns an empty list `[]`, local data remains intact or emits empty state.
