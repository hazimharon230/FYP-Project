# ODIS Backend (Spring Boot 3.x & Java 17)

Enterprise backend service for the ODIS system built with **Spring Boot 3.3.4**, **Java 17**, **Spring Data JPA**, **Spring Security 6**, and **MySQL**.

---

## 🛠️ Technology Stack

- **Java**: 17
- **Framework**: Spring Boot 3.3.4
- **Security**: Spring Security 6 (BCrypt, CORS, Role-based authorization)
- **Persistence**: Spring Data JPA / Hibernate
- **Database**: MySQL 8.x (`odis_db`)
- **Utilities**: Lombok, Jakarta Bean Validation
- **Mail**: Spring Boot Starter Mail

---

## 🚀 Getting Started

### 1. Prerequisites
- **Java 17+** (OpenJDK / Oracle JDK)
- **MySQL 8.x** running on `localhost:3306`
- **Maven 3.8+** (or IDE Maven integration)

### 2. MySQL Database Setup
Create the database in MySQL (or let the JDBC driver auto-create it):
```sql
CREATE DATABASE IF NOT EXISTS odis_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Update your database credentials in `src/main/resources/application.properties` (or via environment variables):
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/odis_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=root
```
*(If your root user has a different password, set `DB_PASSWORD` as an environment variable or edit the property directly).*

### 3. Run the Application
From the `backend` directory:
```bash
mvn clean spring-boot:run
```
The server will start on **`http://localhost:8080`**.

---

## 🔐 Default Administrator Account

On startup, `DataInitializer` seeds a default administrator if none exists:
- **Email**: `admin@odis.edu.my`
- **Password**: `admin123`
- **Role**: `ADMIN`
- **Staff ID**: `ADMIN001`
- **Department**: `Information Technology`

---

## 👥 Role Hierarchy & Roles

The system uses `RoleEnum`:
1. `APPLICANT` *(Default role for all new self-registrations)*
2. `SCHOOL_DEAN`
3. `INTEGRITY_UNIT`
4. `VC_OFFICE`
5. `ADMIN`

---

## 📡 REST API Documentation

### 1. Public Authentication Endpoints (`/api/auth/**`)
*Permitted publicly without authentication blockers.*

#### 🔹 Register New User
- **Method & URL**: `POST /api/auth/register`
- **Description**: Registers a new user. **Role is automatically enforced as `APPLICANT`**.
- **Request Body**:
```json
{
  "fullName": "Ahmad Albab",
  "email": "ahmad.albab@example.com",
  "password": "password123",
  "dateOfBirth": "1995-04-12",
  "tarikhLantikan": "2022-08-01",
  "staffId": "STF8821",
  "department": "Faculty of Computer Science"
}
```
- **Response** (`201 Created`):
```json
{
  "success": true,
  "message": "User registered successfully with role APPLICANT",
  "data": {
    "id": 2,
    "fullName": "Ahmad Albab",
    "email": "ahmad.albab@example.com",
    "dateOfBirth": "1995-04-12",
    "tarikhLantikan": "2022-08-01",
    "staffId": "STF8821",
    "department": "Faculty of Computer Science",
    "role": "APPLICANT",
    "createdAt": "2026-10-16 11:30:00",
    "updatedAt": "2026-10-16 11:30:00"
  },
  "timestamp": "2026-10-16 11:30:00"
}
```

#### 🔹 Login User
- **Method & URL**: `POST /api/auth/login`
- **Description**: Verifies credentials and returns user details and role.
- **Request Body**:
```json
{
  "email": "ahmad.albab@example.com",
  "password": "password123"
}
```
- **Response** (`200 OK`):
```json
{
  "message": "Login successful",
  "id": 2,
  "fullName": "Ahmad Albab",
  "email": "ahmad.albab@example.com",
  "role": "APPLICANT",
  "staffId": "STF8821",
  "department": "Faculty of Computer Science",
  "dateOfBirth": "1995-04-12",
  "tarikhLantikan": "2022-08-01"
}
```

---

### 2. Admin Management Endpoints (`/api/admin/**`)
*Protected. Requires `ADMIN` role. Can be accessed via Basic Auth (`admin@odis.edu.my:admin123`) or authenticated session.*

#### 🔹 Get All Users
- **Method & URL**: `GET /api/admin/users`
- **Description**: Returns a list of all registered users.
- **cURL Example**:
```bash
curl -u admin@odis.edu.my:admin123 http://localhost:8080/api/admin/users
```
- **Response** (`200 OK`):
```json
[
  {
    "id": 1,
    "fullName": "System Administrator",
    "email": "admin@odis.edu.my",
    "dateOfBirth": "1985-05-20",
    "tarikhLantikan": "2015-01-01",
    "staffId": "ADMIN001",
    "department": "Information Technology",
    "role": "ADMIN",
    "createdAt": "2026-10-16 11:29:00",
    "updatedAt": "2026-10-16 11:29:00"
  },
  {
    "id": 2,
    "fullName": "Ahmad Albab",
    "email": "ahmad.albab@example.com",
    "dateOfBirth": "1995-04-12",
    "tarikhLantikan": "2022-08-01",
    "staffId": "STF8821",
    "department": "Faculty of Computer Science",
    "role": "APPLICANT",
    "createdAt": "2026-10-16 11:30:00",
    "updatedAt": "2026-10-16 11:30:00"
  }
]
```

#### 🔹 Update User Role
- **Method & URL**: `PUT /api/admin/users/{id}/role`
- **Description**: Updates user role (Admin only).
- **Allowed Roles**: `APPLICANT`, `SCHOOL_DEAN`, `INTEGRITY_UNIT`, `VC_OFFICE`, `ADMIN`
- **cURL Example**:
```bash
curl -X PUT -u admin@odis.edu.my:admin123 \
  -H "Content-Type: application/json" \
  -d '{"role": "SCHOOL_DEAN"}' \
  http://localhost:8080/api/admin/users/2/role
```
- **Response** (`200 OK`):
```json
{
  "success": true,
  "message": "User role updated successfully to SCHOOL_DEAN",
  "data": {
    "id": 2,
    "fullName": "Ahmad Albab",
    "email": "ahmad.albab@example.com",
    "dateOfBirth": "1995-04-12",
    "tarikhLantikan": "2022-08-01",
    "staffId": "STF8821",
    "department": "Faculty of Computer Science",
    "role": "SCHOOL_DEAN",
    "createdAt": "2026-10-16 11:30:00",
    "updatedAt": "2026-10-16 11:35:00"
  },
  "timestamp": "2026-10-16 11:35:00"
}
```

#### 🔹 Delete User
- **Method & URL**: `DELETE /api/admin/users/{id}`
- **Description**: Deletes a user by their ID (Admin only).
- **cURL Example**:
```bash
curl -X DELETE -u admin@odis.edu.my:admin123 http://localhost:8080/api/admin/users/2
```
- **Response** (`200 OK`):
```json
{
  "success": true,
  "message": "User with ID 2 has been successfully deleted",
  "timestamp": "2026-10-16 11:36:00"
}
```

---

## 🌐 Angular (`http://localhost:4200`) Integration & CORS

CORS is pre-configured in `SecurityConfig.java` and `CorsConfig.java` to allow:
- **Origin**: `http://localhost:4200`
- **Methods**: `GET`, `POST`, `PUT`, `DELETE`, `PATCH`, `OPTIONS`
- **Headers**: `*`
- **Credentials**: `true`

### Angular HttpClient Example (`withCredentials` enabled):
```typescript
import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private baseUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  register(payload: any) {
    return this.http.post(`${this.baseUrl}/auth/register`, payload);
  }

  login(credentials: { email: string; password: string }) {
    return this.http.post(`${this.baseUrl}/auth/login`, credentials, {
      withCredentials: true // Preserves session cookie for subsequent requests
    });
  }

  getUsers() {
    return this.http.get(`${this.baseUrl}/admin/users`, {
      withCredentials: true
    });
  }

  updateUserRole(userId: number, role: string) {
    return this.http.put(`${this.baseUrl}/admin/users/${userId}/role`, { role }, {
      withCredentials: true
    });
  }

  deleteUser(userId: number) {
    return this.http.delete(`${this.baseUrl}/admin/users/${userId}`, {
      withCredentials: true
    });
  }
}
```
