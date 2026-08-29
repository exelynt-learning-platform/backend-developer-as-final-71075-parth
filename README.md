<<<<<<< HEAD
# Resource Booking System

A RESTful **Resource Booking System** built with Spring Boot 3 / Java 17, securing all
endpoints with JWT-based authentication and role-based access control (RBAC). Users
can browse resources and manage their own reservations; administrators have full
CRUD control over resources and all reservations.

## Tech Stack

- Java 17, Spring Boot 3.3
- Spring Security 6 (stateless JWT auth)
- Spring Data JPA / Hibernate
- MySQL or PostgreSQL (switchable via env vars)
- `jjwt` for JWT generation/validation
- springdoc-openapi (Swagger UI)
- Bean Validation (Jakarta Validation)
- Lombok
- Maven

## Features

- `POST /auth/login` issues a JWT (subject = username, claim = role).
- Stateless security: every other endpoint is protected by a `JwtAuthenticationFilter`
  that reads the `Authorization: Bearer <token>` header.
- **RBAC**
  - `USER`: read-only on `/api/resources`; can create reservations and see/manage
    only their own reservations.
  - `ADMIN`: full CRUD on `/api/resources` and `/api/reservations` (any user's).
- The authenticated user's identity is **always** resolved server-side from the JWT
  principal — the reservation-creation payload has no `userId` field, so it cannot be
  spoofed by the client.
- Reservation statuses: `PENDING`, `CONFIRMED`, `CANCELLED`.
- `price` is stored as `DECIMAL(10,2)`.
- Filtering reservations by `status`, `minPrice`, `maxPrice`.
- Pagination via `page` / `size`, plus optional `sort` (Spring Data's standard
  `sort=field,direction` syntax), on both resources and reservations.
- Centralized validation and structured JSON error responses (400/401/403/404/409/500).
- Overlap protection: a resource cannot be double-booked for overlapping time ranges
  (cancelled reservations are excluded from the check).
- Startup data seeding of one `ADMIN` and one `USER` account plus sample resources.
- OpenAPI/Swagger UI and a ready-to-import Postman collection.

## Project Structure

```
src/main/java/com/bookingsystem
 ├─ config/         SecurityConfig, OpenApiConfig, DataSeeder
 ├─ controller/      AuthController, ResourceController, ReservationController
 ├─ dto/request/     LoginRequest, ResourceRequest, ReservationRequest, ...
 ├─ dto/response/    LoginResponse, ResourceResponse, ReservationResponse, ErrorResponse
 ├─ entity/          User, Role, Resource, Reservation, ReservationStatus
 ├─ exception/       GlobalExceptionHandler, ResourceNotFoundException, BadRequestException
 ├─ repository/      UserRepository, ResourceRepository, ReservationRepository
 ├─ security/        JwtUtil, JwtAuthenticationFilter, CustomUserDetailsService
 ├─ service/         AuthService, ResourceService, ReservationService, CurrentUserService
 └─ specification/   ReservationSpecification (dynamic filtering)
```

## Prerequisites

- JDK 17+
- Maven 3.8+
- A running MySQL 8+ or PostgreSQL 13+ instance

## Configuration (Environment Variables)

All configuration lives in `src/main/resources/application.yml` and is overridable via
environment variables. Copy `.env.example` to `.env` (or export the variables directly)
and adjust:

| Variable            | Default (PostgreSQL)                                 | Description                                   |
|---------------------|--------------------------------------------------------|------------------------------------------------|
| `SERVER_PORT`        | `8080`                                                 | HTTP port                                       |
| `DB_URL`              | `jdbc:postgresql://localhost:5432/booking_system`     | JDBC URL                                        |
| `DB_USERNAME`         | `postgres`                                             | DB username                                     |
| `DB_PASSWORD`         | `postgres`                                             | DB password                                     |
| `DB_DRIVER`           | `org.postgresql.Driver`                                | JDBC driver class                               |
| `DDL_AUTO`            | `update`                                               | Hibernate `ddl-auto` (`update`/`validate`/etc.) |
| `SHOW_SQL`            | `false`                                                | Log generated SQL                               |
| `JWT_SECRET`          | dev-only fallback (see `application.yml`)              | HMAC signing key, **must be ≥ 32 characters**   |
| `JWT_EXPIRATION_MS`   | `3600000` (1 hour)                                     | Token lifetime in milliseconds                  |
| `LOG_LEVEL`           | `INFO`                                                 | Log level for `com.bookingsystem`               |

### Using MySQL instead of PostgreSQL

Both drivers are bundled, so just point the env vars at MySQL:

```bash
export DB_URL="jdbc:mysql://localhost:3306/booking_system?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
export DB_USERNAME=root
export DB_PASSWORD=root
export DB_DRIVER=com.mysql.cj.jdbc.Driver
```

Create the database first (Hibernate will create/update the tables via `ddl-auto`, but
not the schema itself):

```sql
-- MySQL
CREATE DATABASE booking_system CHARACTER SET utf8mb4;

-- PostgreSQL
CREATE DATABASE booking_system;
```

## Running the Application

```bash
# 1. Set environment variables (or export them / use .env with your shell/IDE)
cp .env.example .env
# edit .env with your DB credentials

# 2. Build
mvn clean package -DskipTests

# 3. Run
mvn spring-boot:run
# or
java -jar target/resource-booking-system.jar
```

The app starts on `http://localhost:8080` (or `$SERVER_PORT`).

On first startup, `DataSeeder` inserts (idempotently — it checks first) seed users and
sample resources.

### Seed Users

| Username | Password    | Role  |
|----------|-------------|-------|
| `admin`  | `Admin@123` | ADMIN |
| `user`   | `User@123`  | USER  |

## API Documentation

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`
- **Postman**: import [`postman_collection.json`](./postman_collection.json). It
  includes a login request for both roles that automatically stores the returned JWT
  into collection variables (`{{adminToken}}` / `{{userToken}}`) used by the rest of
  the requests.

Click "Authorize" in Swagger UI and paste `Bearer <token>` (or just the raw token,
depending on your springdoc version) after logging in via `/auth/login`.

## API Overview

### Auth

| Method | Endpoint       | Access | Description        |
|--------|----------------|--------|---------------------|
| POST   | `/auth/login`  | Public | Returns a JWT       |

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}'
```

Response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "username": "admin",
  "role": "ADMIN",
  "expiresInMs": 3600000
}
```

Use it on subsequent requests: `Authorization: Bearer <token>`.

### Resources

| Method | Endpoint              | Access        | Notes                          |
|--------|-----------------------|---------------|----------------------------------|
| GET    | `/api/resources`      | Any authenticated user | Paginated (`page`, `size`, `sort`) |
| GET    | `/api/resources/{id}` | Any authenticated user |                                  |
| POST   | `/api/resources`      | ADMIN         | Create                           |
| PUT    | `/api/resources/{id}` | ADMIN         | Full update                      |
| DELETE | `/api/resources/{id}` | ADMIN         | Delete                           |

```bash
curl http://localhost:8080/api/resources?page=0&size=10&sort=name,asc \
  -H "Authorization: Bearer $USER_TOKEN"

curl -X POST http://localhost:8080/api/resources \
  -H "Authorization: Bearer $ADMIN_TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Room X","type":"ROOM","description":"","location":"HQ","capacity":8,"available":true}'
```

### Reservations

| Method | Endpoint                        | Access               | Notes                                                            |
|--------|----------------------------------|-----------------------|--------------------------------------------------------------------|
| POST   | `/api/reservations`              | USER / ADMIN          | Owner is always the JWT principal                                  |
| GET    | `/api/reservations`              | USER / ADMIN          | USER → own only; ADMIN → all. Filters + pagination + sorting        |
| GET    | `/api/reservations/{id}`         | Owner or ADMIN        | 403 if a USER requests someone else's reservation                  |
| PUT    | `/api/reservations/{id}`         | ADMIN                 | Update status/price/time/notes/resource                            |
| PATCH  | `/api/reservations/{id}/cancel`  | Owner or ADMIN        | Sets status to `CANCELLED`                                          |
| DELETE | `/api/reservations/{id}`         | ADMIN                 | Permanent delete                                                    |

Query params for `GET /api/reservations`:

- `status` — `PENDING` | `CONFIRMED` | `CANCELLED`
- `minPrice`, `maxPrice` — decimal bounds (inclusive)
- `page`, `size` — pagination (0-indexed page)
- `sort` — e.g. `sort=startTime,desc` or repeat for multi-field sort

```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Authorization: Bearer $USER_TOKEN" -H "Content-Type: application/json" \
  -d '{"resourceId":1,"startTime":"2027-01-10T09:00:00","endTime":"2027-01-10T11:00:00","price":49.99,"notes":"Planning session"}'

curl "http://localhost:8080/api/reservations?status=PENDING&minPrice=10&maxPrice=200&page=0&size=10&sort=startTime,desc" \
  -H "Authorization: Bearer $USER_TOKEN"

curl -X PUT http://localhost:8080/api/reservations/1 \
  -H "Authorization: Bearer $ADMIN_TOKEN" -H "Content-Type: application/json" \
  -d '{"status":"CONFIRMED","price":59.99}'

curl -X PATCH http://localhost:8080/api/reservations/1/cancel \
  -H "Authorization: Bearer $USER_TOKEN"
```

## Error Responses

All errors return a consistent JSON body:

```json
{
  "timestamp": "2026-08-29T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/reservations",
  "details": ["endTime: must not be null"]
}
```

| Status | Cause                                                            |
|--------|--------------------------------------------------------------------|
| 400    | Bean validation failure, bad date range, overlapping booking        |
| 401    | Missing/invalid/expired JWT, bad login credentials                  |
| 403    | Authenticated but not authorized (e.g. USER accessing ADMIN routes, or another user's reservation) |
| 404    | Resource/Reservation not found                                      |
| 409    | Data integrity violation (e.g. duplicate username)                  |
| 500    | Unexpected server error                                             |

## Design Notes

- **Identity from JWT, not payload**: `ReservationRequest` intentionally has no
  `userId` field. `ReservationController` resolves the current `User` entity from the
  `Authentication` principal (`CurrentUserService`) and passes it into the service
  layer, so a USER can never create or view a reservation under another identity.
- **Ownership enforcement**: for `GET /api/reservations/{id}` and
  `PATCH /.../cancel`, the service layer checks `reservation.user.id == currentUser.id`
  for non-admins and throws `AccessDeniedException` (→ 403) otherwise. Listing
  (`GET /api/reservations`) applies the same restriction via a JPA `Specification`
  that adds a `user.id = :currentUserId` predicate for non-admins.
- **Full vs. partial reservation updates**: `PUT /api/reservations/{id}` is ADMIN-only
  and supports partial field updates (any omitted field is left unchanged); `PATCH
  /.../cancel` is the self-service action available to the owning USER.
- **Overlap prevention**: creating a reservation checks for existing, non-cancelled
  reservations on the same resource whose time range overlaps the requested one.

## Running Tests

```bash
mvn test
```

A minimal Spring context test (`BookingApplicationTests`) runs against an in-memory H2
database via the `test` profile, verifying that security, JPA, and JWT beans wire up
correctly without needing a real MySQL/PostgreSQL instance.

## Postman Quick Start

1. Import `postman_collection.json`.
2. Run **Auth → Login as Admin** and **Auth → Login as User** once each — this
   populates `{{adminToken}}` / `{{userToken}}`.
3. Run any other request; the collection already wires the right token into each
   request's `Authorization` header.
=======
# backend-developer-as-final-71075-parth
Final Project Assignment - This repository contains the complete final project code and documentation.
>>>>>>> 9ee840bfd5d0223e0ca9af63816b5c19100c1866
