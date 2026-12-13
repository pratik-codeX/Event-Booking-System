# Test Execution Report

**Execution Date:** 2026-12-13  
**Backend Stack:** Java 21, Spring Boot 4.2.0, Maven Surefire 3.6.1, PostgreSQL 16 (`postgres:16-alpine` ephemeral test instance)  
**Frontend Stack:** React 19, Vite 6.4.6, Tailwind CSS 4.1.0

---

## 1. Backend Test Suite (`./mvnw test`)

- **Command:** `./mvnw test` (with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` configured for PostgreSQL 16)
- **Result:** `BUILD SUCCESS` — **65 tests run, 0 failures, 0 errors, 0 skipped** (total Maven build time: `12.411 s`)

| Test Suite | Category | Tests Run | Failures | Errors | Skipped | Elapsed |
|---|---|---:|---:|---:|---:|---:|
| `com.incubyte.ticketbooking.auth.AuthServiceTest` | Unit (Mockito) | 6 | 0 | 0 | 0 | 0.092 s |
| `com.incubyte.ticketbooking.auth.AuthControllerTest` | WebMvc Slice (`MockMvc`) | 4 | 0 | 0 | 0 | 0.499 s |
| `com.incubyte.ticketbooking.booking.SeatAvailabilityServiceTest` | Unit (Mockito) | 5 | 0 | 0 | 0 | 0.023 s |
| `com.incubyte.ticketbooking.booking.BookingServiceTest` | Unit (Mockito) | 6 | 0 | 0 | 0 | 0.644 s |
| `com.incubyte.ticketbooking.booking.CancellationServiceTest` | Unit (Mockito) | 6 | 0 | 0 | 0 | 0.025 s |
| `com.incubyte.ticketbooking.booking.BookingControllerTest` | WebMvc Slice (`MockMvc` + Security) | 7 | 0 | 0 | 0 | 0.965 s |
| `com.incubyte.ticketbooking.event.EventServiceTest` | Unit (Mockito) | 10 | 0 | 0 | 0 | 0.039 s |
| `com.incubyte.ticketbooking.event.EventControllerTest` | WebMvc Slice (`MockMvc` + Security + CORS) | 13 | 0 | 0 | 0 | 0.431 s |
| `com.incubyte.ticketbooking.TicketBookingApplicationTests` | Context Smoke (`@SpringBootTest` + PostgreSQL) | 1 | 0 | 0 | 0 | 0.015 s |
| `com.incubyte.ticketbooking.TicketBookingIntegrationTest` | End-to-End Integration (`@SpringBootTest` + `MockMvc` + PostgreSQL) | 5 | 0 | 0 | 0 | 3.503 s |
| `com.incubyte.ticketbooking.BookingConcurrencyIntegrationTest` | Multi-threaded Concurrency (`ExecutorService` + `CountDownLatch` + PostgreSQL) | 2 | 0 | 0 | 0 | 4.577 s |
| **Total** | | **65** | **0** | **0** | **0** | |

### Key Verified Integration & Concurrency Scenarios (PostgreSQL)
- **Full lifecycle:** User registration (`Role.USER`) → BCrypt login & JWT issuance → Admin event creation → Public listing & multi-filter search → Booking creation (`totalPrice` & `ticketPriceAtBooking` snapshot) → Admin price update (historical booking price snapshot preserved) → Owner cancellation & seat restoration → Second cancellation rejected (`409 Conflict`).
- **Insufficient seats:** Booking exceeding `seatsAvailable` returns `409 Conflict` and leaves `events.seats_available` and `bookings` unchanged.
- **Unauthorized cancellation (IDOR/BOLA):** Non-owner attempting `POST /api/bookings/{id}/cancel` receives `403 Forbidden`; booking remains `CONFIRMED` and seats remain unchanged.
- **Event deletion protection:** Deleting an event with existing bookings returns `409 Conflict`; deleting an unbooked event returns `204 No Content`.
- **Security enforcement:** `USER` receives `403 Forbidden` on admin endpoints (`POST/PUT/DELETE /api/events`, `add-seats`); missing, invalid, and expired JWTs receive `401 Unauthorized`.
- **Concurrent bookings (`BookingConcurrencyIntegrationTest`):** 12 concurrent threads attempting 1-ticket bookings against 5 available seats yielded **5 successes**, **7 `InsufficientSeatsException` failures**, **0 oversold seats** (`seatsAvailable == 0`), and **5 persisted bookings**.
- **Concurrent cancellations (`BookingConcurrencyIntegrationTest`):** 6 concurrent threads attempting to cancel the same 3-ticket booking yielded **1 success**, **5 `BookingAlreadyCancelledException` rejections**, and **exact single-time seat restoration** (`7 -> 10`).

---

## 2. Frontend Production Build (`npm run build`)

- **Command:** `cd frontend && npm run build` (`vite build`)
- **Result:** Succeeded in `964ms` with `0` build errors (`58 modules transformed`):
  - `dist/index.html` (`0.47 kB`)
  - `dist/assets/index-sp1FWBce.css` (`24.46 kB`)
  - `dist/assets/index-Cg8oXofx.js` (`312.37 kB`)

---

## 3. Known Verification Limitations

- Live interactive Chrome browser click-through against running backend/frontend servers was not executed inside this sandboxed session (Chrome remote debugging was not enabled on the host, and sandbox proxy rules blocked `curl` to `localhost:8080`/`5173`).
- End-to-end API behavior and React bundle compilation are verified via `@SpringBootTest` + `MockMvc` + PostgreSQL integration tests (`65/65` passing) and `vite build`, while live browser rendering and manual screenshots should be verified locally before submission.
