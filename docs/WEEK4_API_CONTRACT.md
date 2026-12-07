# Store Visit Management System — REST API Contract

**Document Version:** 1.0  
**Date:** 2026-12-03 (Week 4 – Day 15)  
**Project:** `EmployeeTaskManager-Kotlin`  

---

## 1. Overview & Base Configuration

This document specifies the REST API contract for authentication, session handling, and assigned store retrieval in the Store Visit Management System. Synthetic mock data is used; no production credentials or real backend servers are accessed during development.

- **Base URL:** `https://api.storevisit.example.com/v1` (Mocked via `AuthApiService` & `StoreApiService`)
- **Content Type:** `application/json`
- **Authentication Header:** `Authorization: Bearer <auth_token>`

---

## 2. Endpoints Specification

### Endpoint 1: User Login (`POST /auth/login`)

Authenticates field representative credentials and issues an active session token.

#### Request Headers
```http
Content-Type: application/json
```

#### Request Body
```json
{
  "email": "user@company.com",
  "password": "password123"
}
```

#### Response Success (`HTTP 200 OK`)
```json
{
  "status": "success",
  "data": {
    "token": "mock-jwt-token-rep-101-xyz789",
    "user": {
      "id": "usr-101",
      "email": "user@company.com",
      "fullName": "Kiran Chauhan",
      "role": "Field Representative",
      "assignedRegion": "North Zone"
    }
  }
}
```

#### Response Unauthorized (`HTTP 401 Unauthorized`)
```json
{
  "status": "error",
  "errorCode": "INVALID_CREDENTIALS",
  "message": "Invalid email or password."
}
```

#### Response Bad Request (`HTTP 400 Bad Request`)
```json
{
  "status": "error",
  "errorCode": "VALIDATION_FAILED",
  "message": "Email and password fields are required."
}
```

---

### Endpoint 2: User Logout (`POST /auth/logout`)

Invalidates the active session token on the server.

#### Request Headers
```http
Authorization: Bearer mock-jwt-token-rep-101-xyz789
Content-Type: application/json
```

#### Request Body
```json
{}
```

#### Response Success (`HTTP 200 OK`)
```json
{
  "status": "success",
  "message": "Successfully logged out."
}
```

---

### Endpoint 3: Fetch Assigned Stores (`GET /stores/assigned`)

Retrieves the list of retail stores assigned to the authenticated field representative.

#### Request Headers
```http
Authorization: Bearer mock-jwt-token-rep-101-xyz789
```

#### Response Success (`HTTP 200 OK`)
```json
{
  "status": "success",
  "count": 4,
  "data": [
    {
      "storeId": "str-001",
      "code": "STR-NY-101",
      "name": "Central Retail Superstore",
      "address": "742 Evergreen Terrace",
      "city": "Springfield",
      "contactPerson": "Homer Simpson",
      "phone": "+1-555-0199",
      "status": "ACTIVE"
    },
    {
      "storeId": "str-002",
      "code": "STR-NY-102",
      "name": "Downtown Metro Hypermarket",
      "address": "123 Main Street",
      "city": "Metropolis",
      "contactPerson": "Lois Lane",
      "phone": "+1-555-0122",
      "status": "ACTIVE"
    },
    {
      "storeId": "str-003",
      "code": "STR-NY-103",
      "name": "Westside Express Mart",
      "address": "456 Oak Avenue",
      "city": "Springfield",
      "contactPerson": "Ned Flanders",
      "phone": "+1-555-0155",
      "status": "PENDING_AUDIT"
    },
    {
      "storeId": "str-004",
      "code": "STR-NY-104",
      "name": "Northside Corner Store",
      "address": "789 Pine Street",
      "city": "Shelbyville",
      "contactPerson": "Waylon Smithers",
      "phone": "+1-555-0188",
      "status": "ACTIVE"
    }
  ]
}
```

#### Response Error (`HTTP 500 Internal Server Error`)
```json
{
  "status": "error",
  "errorCode": "SERVER_ERROR",
  "message": "Failed to retrieve assigned stores. Please try again."
}
```

---

## 3. Client DTO Data Class Mapping

```kotlin
data class LoginRequestDto(
    val email: String,
    val password: String
)

data class LoginResponseDto(
    val status: String,
    val data: LoginDataDto?,
    val message: String? = null
)

data class LoginDataDto(
    val token: String,
    val user: UserDto
)

data class UserDto(
    val id: String,
    val email: String,
    val fullName: String,
    val role: String,
    val assignedRegion: String
)

data class StoreDto(
    val storeId: String,
    val code: String,
    val name: String,
    val address: String,
    val city: String,
    val contactPerson: String,
    val phone: String,
    val status: String
)
```
