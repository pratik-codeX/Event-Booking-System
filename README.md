# Event Ticket Booking System (StagePass)

A full-stack Event Ticket Booking System built with **Java 21**, **Spring Boot 4.2.0**, **Spring Security + JWT**, **Spring Data JPA / Hibernate**, **PostgreSQL**, **React**, **Vite**, and **Tailwind CSS**.

---

## Project Overview

The system enables customers to register, sign in, browse and search upcoming events, book tickets with real-time seat validation, and manage or cancel their own bookings. Administrators can create, edit, delete events, and add seat inventory.

### Implemented Features
- **Authentication & Authorization:**
  - Public registration (`POST /api/auth/register`) and login (`POST /api/auth/login`) with BCrypt password hashing.
  - Registration always assigns `Role.USER`; clients cannot self-assign `ADMIN`.
  - Stateless JWT authentication (`HS256`, configurable expiration) and role-based access control (`USER`, `ADMIN`).
- **Event Management & Discovery:**
  - Public listing of upcoming events and dynamic multi-criteria search (`name`, `venue`, `category`, date range, and ticket price range).
  - Admin-only event creation, updates (including duplicate event code protection), deletion (blocked if bookings exist), and seat inventory additions.
- **Ticket Booking & Cancellation:**
  - Whole-number ticket bookings (`>= 1`) with server-side price snapshotting (`ticketPriceAtBooking`, `totalPrice`) and past-event rejection.
  - Concurrency-safe seat allocation using an atomic conditional database `UPDATE` inside `@Transactional` boundaries to prevent overselling.
  - Owner-only booking history (`GET /api/bookings/me`) and cancellation (`POST /api/bookings/{id}/cancel`) with atomic `CONFIRMED -> CANCELLED` state transitions and single-execution seat restoration.

---

## Architecture Overview

The backend is a **Layered Modular Monolith** structured by feature module (`auth`, `event`, `booking`, `user`, `config`, `exception`):

```text
React + Tailwind SPA (frontend/)
        │  HTTP / JSON + Authorization: Bearer <JWT>
        ▼
Spring Boot REST API (backend/)
  ├── Controller Layer   (DTO validation, HTTP mapping, SecurityContext principal)
  ├── Service Layer      (Business rules, @Transactional boundaries)
  ├── Repository Layer   (Spring Data JPA, Specifications, atomic conditional updates)
  └── PostgreSQL         (users, events, bookings)
```

Detailed architecture documents:
- [High-Level Design (HLD)](docs/HLD.md)
- [Low-Level Design (LLD)](docs/LLD.md)

---

## Technology Stack

| Layer | Technology |
|---|---|
| Language & Runtime | Java 21 |
| Backend Framework | Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `data-jpa`, `security`, `validation`) |
| JWT Library | JJWT `0.12.6` (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) |
| Database | PostgreSQL |
| Backend Testing | JUnit 5, Mockito, Spring MockMvc, `@SpringBootTest` |
| Frontend | React 19, React Router 7, Vite 6, Tailwind CSS 4 |

---

## Database Overview

Hibernate manages three core relational tables in PostgreSQL:
- **`users`**: `id`, `email` (unique), `password` (BCrypt hash), `role` (`USER` | `ADMIN`)
- **`events`**: `id`, `event_code` (unique), `name`, `venue`, `category`, `event_date_time`, `ticket_price`, `seats_available`
- **`bookings`**: `id`, `user_id` (FK → `users.id`), `event_id` (FK → `events.id`), `ticket_count`, `ticket_price_at_booking`, `total_price`, `booked_at`, `status` (`CONFIRMED` | `CANCELLED`)

### PostgreSQL Configuration
Default datasource settings in [backend/src/main/resources/application.properties](backend/src/main/resources/application.properties):
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/ticket_booking_db
spring.datasource.username=ticket_app
spring.datasource.password=${DB_PASSWORD}
```
Create the database and user locally (adjust password as needed):
```sql
CREATE USER ticket_app WITH PASSWORD 'your_postgres_password';
CREATE DATABASE ticket_booking_db OWNER ticket_app;
```

---

## Environment Variables

### Backend (Required)
Do not commit secrets or `.env` files. Export these variables in your shell before starting or testing the backend:

```bash
export DB_PASSWORD=your_postgres_password
export JWT_SECRET=your_base64_encoded_256bit_secret
```
*(Optional override for testing against another instance: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`.)*

### Frontend (`frontend/.env`)
```bash
cp frontend/.env.example frontend/.env
```
```env
VITE_API_BASE_URL=http://localhost:8080
```

---

## Setup & Run Instructions

### 1. Backend
```bash
cd backend
export DB_PASSWORD=your_postgres_password
export JWT_SECRET=your_base64_encoded_256bit_secret
./mvnw spring-boot:run
```
Backend API runs at `http://localhost:8080`.

### 2. Frontend
```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```
Frontend SPA runs at `http://localhost:5173`.

### 3. Production Frontend Build
```bash
cd frontend
npm run build
```

---

## API Endpoint Documentation

### Authentication (Public)
| Method | Endpoint | Auth | Request Body | Response |
|---|---|---|---|---|
| `POST` | `/api/auth/register` | Public | `{ "email", "password" }` | `200 OK` (assigns `USER` role) |
| `POST` | `/api/auth/login` | Public | `{ "email", "password" }` | `200 OK` `{ "token" }` |

### Events
| Method | Endpoint | Auth | Purpose |
|---|---|---|---|
| `GET` | `/api/events` | Public | List upcoming events sorted by date/time |
| `GET` | `/api/events/search` | Public | Filter by `name`, `venue`, `category`, `startDate`, `endDate`, `minPrice`, `maxPrice`, `upcomingOnly` |
| `POST` | `/api/events` | `ADMIN` | Create a new event (`201 Created`, `409` on duplicate `eventCode`) |
| `PUT` | `/api/events/{id}` | `ADMIN` | Update an existing event (`200 OK`, `409` on duplicate `eventCode`) |
| `DELETE` | `/api/events/{id}` | `ADMIN` | Delete an event (`204 No Content`, `409` if bookings exist) |
| `POST` | `/api/events/{id}/add-seats` | `ADMIN` | Add seats to an existing event (`{ "seats": N }`, `N >= 1`) |

### Bookings & Cancellations
| Method | Endpoint | Auth | Purpose |
|---|---|---|---|
| `POST` | `/api/events/{id}/book` | `USER` / `ADMIN` | Book `{ "tickets": N }` (`N >= 1`) atomically (`201 Created`) |
| `GET` | `/api/bookings/me` | `USER` / `ADMIN` | List bookings belonging to the authenticated JWT user |
| `POST` | `/api/bookings/{id}/cancel` | `USER` / `ADMIN` | Cancel own `CONFIRMED` booking before event start & restore seats (`403` for non-owners, `409` if already cancelled) |

---

## Test Execution Commands

### Full Backend Suite (Unit + WebMvc Slice + PostgreSQL Integration & Concurrency Tests)
With PostgreSQL running and `DB_PASSWORD` / `JWT_SECRET` exported:
```bash
cd backend
./mvnw test
```

### Unit & Controller Slice Tests Only (No Database Required)
```bash
cd backend
./mvnw test -Dtest="*ServiceTest,*ControllerTest"
```

See [TEST_REPORT.md](TEST_REPORT.md) for the recorded test execution results.

---

## Screenshots

*No screenshots are committed yet.* After starting both the backend and frontend locally, capture and place screenshots under `docs/screenshots/` (for example: Events Dashboard, Booking & My Bookings, and Admin Dashboard) and link them here before submission.

---

## My AI Usage

- **Tools Used:** ChatGPT (initial architecture discussion, HLD/LLD drafting, Spring Boot learning notes, and early authentication/event foundation) and Antigravity / Gemini coding assistant (controller slice tests, JWT setup steps, booking/cancellation backend, event management/search endpoints, PostgreSQL integration and concurrency tests, and React/Tailwind frontend implementation).
- **How AI Assisted:**
  - Helped design the layered modular monolith structure in [docs/HLD.md](docs/HLD.md) and [docs/LLD.md](docs/LLD.md), including price snapshotting and atomic SQL seat allocation.
  - Accelerated writing JUnit 5 / Mockito unit tests, Spring Boot 4 `@WebMvcTest` slices, `@SpringBootTest` PostgreSQL integration and `CountDownLatch` concurrency tests, and the React + Tailwind SPA connected to the backend APIs.
- **What I Reviewed & Verified:**
  - Reviewed Spring Security route rules to ensure `PUT`/`DELETE`/`add-seats` event mutations are restricted to `ADMIN` while `GET` event endpoints remain public and booking ownership is derived from the JWT security context.
  - Checked PostgreSQL compatibility for dynamic event search (`Specification<Event>` instead of nullable JPQL parameters) and verified atomic seat allocation and single-execution cancellation against a real PostgreSQL instance.
  - Note: Original unmodified AI conversation exports should be placed in `prompts/` prior to final submission.
