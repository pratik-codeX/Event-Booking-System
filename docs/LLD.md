# Low-Level Design (LLD)
## Event Ticket Booking System

## 1. Technology Stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 4.2.0 |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Authentication | Spring Security + JWT |
| Password Hashing | BCrypt |
| Testing | JUnit 5, Mockito |
| Frontend | React |
| Styling | Tailwind CSS |

## 2. Database Design

The application initially uses three primary entities: User, Event, and Booking.

### 2.1 User Entity

**Table:** `users`

| Field | Java Type | Constraint |
|---|---|---|
| id | Long | Primary key, generated |
| name | String | Not null |
| email | String | Not null, unique |
| password | String | Not null, stores password hash |
| role | Enum | USER or ADMIN |

Responsibilities:
- Store user account information.
- Associate users with their bookings.
- Identify the user's authorization role.

### 2.2 Event Entity

**Table:** `events`

| Field | Java Type | Constraint |
|---|---|---|
| id | Long | Primary key, generated |
| eventCode | String | Not null, unique |
| name | String | Not null |
| venue | String | Not null |
| category | String | Not null |
| eventDateTime | LocalDateTime | Not null |
| ticketPrice | BigDecimal | Not null, non-negative |
| seatsAvailable | Integer | Not null, non-negative |

Responsibilities:
- Store event information.
- Maintain the current ticket price.
- Maintain available seat count.
- Provide information for event search and booking.

### 2.3 Booking Entity

**Table:** `bookings`

| Field | Java Type | Constraint |
|---|---|---|
| id | Long | Primary key, generated |
| user | User | Many-to-one relationship |
| event | Event | Many-to-one relationship |
| ticketCount | Integer | At least 1 |
| ticketPriceAtBooking | BigDecimal | Price snapshot |
| totalPrice | BigDecimal | Actual booking total |
| bookedAt | LocalDateTime | Not null |
| status | Enum | CONFIRMED or CANCELLED |

Responsibilities:
- Record successful ticket purchases.
- Maintain the relationship between users and events.
- Preserve booking-time pricing.
- Track booking status.
- Support cancellation and booking history.

## 3. Entity Relationships

```text
+-------------------+
|       USER        |
+-------------------+
| id (PK)           |
| name              |
| email (UNIQUE)    |
| password          |
| role              |
+-------------------+
          |
          | 1
          |
          | N
+-------------------+
|      BOOKING      |
+-------------------+
| id (PK)           |
| user_id (FK)      |
| event_id (FK)     |
| ticket_count      |
| ticket_price      |
| total_price       |
| booked_at         |
| status            |
+-------------------+
          |
          | N
          |
          | 1
+-------------------+
|       EVENT       |
+-------------------+
| id (PK)           |
| event_code        |
| name              |
| venue             |
| category          |
| event_date_time   |
| ticket_price      |
| seats_available   |
+-------------------+
```

### Relationship rules

- User has a one-to-many relationship with Booking.
- Event has a one-to-many relationship with Booking.
- Booking has a many-to-one relationship with User.
- Booking has a many-to-one relationship with Event.

Foreign keys:
- `bookings.user_id` references `users.id`.
- `bookings.event_id` references `events.id`.

## 4. Java Package Structure

```text
com.incubyte.ticketbooking
│
├── config/
│
├── controller/
│
├── service/
│
├── repository/
│
├── entity/
│
├── dto/
│   ├── request/
│   └── response/
│
├── security/
│
├── exception/
│
└── TicketBookingApplication.java
```

### Package responsibilities

| Package | Responsibility |
|---|---|
| config | Application and security configuration |
| controller | REST API endpoints |
| service | Business logic and workflow coordination |
| repository | Database access |
| entity | JPA database entities |
| dto | Request and response objects |
| security | JWT and authentication components |
| exception | Custom exceptions and global exception handling |

## 5. Class Responsibilities

### 5.1 User Module

**User.java**
- Represents a registered user.
- Stores name, email, password hash and role.

**UserRepository.java**
- Find user by email.
- Check whether an email already exists.
- Persist user information.

**AuthService.java**
- Register new users.
- Validate registration details.
- Hash passwords.
- Authenticate login requests.
- Generate authentication tokens.

**AuthController.java**
- Handle registration requests.
- Handle login requests.
- Return appropriate responses.

### 5.2 Event Module

**Event.java**
- Represents an event and its available seats.

**EventRepository.java**
- Find events by ID and event code.
- Check event code uniqueness.
- Retrieve upcoming events.
- Support event search and filtering.

**EventService.java**
- Create events.
- Update event information.
- Delete eligible events.
- Add seats.
- Retrieve and search events.

**EventController.java**
- Expose event management and search APIs.

### 5.3 Booking Module

**Booking.java**
- Represents a ticket booking.
- Stores user, event, ticket count, price snapshot, total and status.

**BookingRepository.java**
- Save bookings.
- Find bookings by user.
- Find bookings by ID and owner.

**BookingService.java**
- Validate booking requests.
- Check event eligibility.
- Coordinate seat allocation.
- Calculate booking price.
- Create booking records.
- Retrieve a user's bookings.

**CancellationService.java**
- Verify booking ownership.
- Validate cancellation eligibility.
- Update booking status.
- Coordinate seat restoration.

**SeatAvailabilityService.java**
- Allocate available seats safely.
- Restore seats during cancellation.
- Use database-level concurrency protection.

## 6. Important Service Method Responsibilities

Initial method design:

### AuthService

```java
register(RegisterRequest request)
login(LoginRequest request)
```

### EventService

```java
createEvent(CreateEventRequest request)
updateEvent(Long eventId, UpdateEventRequest request)
deleteEvent(Long eventId)
getUpcomingEvents()
searchEvents(EventSearchRequest request)
addSeats(Long eventId, Integer seats)
```

### BookingService

```java
bookTicket(Long eventId, Integer ticketCount, Long userId)
getMyBookings(Long userId)
```

### CancellationService

```java
cancelBooking(Long bookingId, Long userId)
```

### SeatAvailabilityService

```java
allocateSeats(Long eventId, Integer ticketCount)
restoreSeats(Long eventId, Integer ticketCount)
```

These signatures are preliminary. We may adjust them as implementation details become clear.

## 7. Booking Transaction Design

The booking workflow must maintain consistency between the event's available seats and the booking record.

### Transaction sequence

1. Validate the ticket count.
2. Retrieve the event.
3. Check that the event has not started.
4. Allocate seats using a concurrency-safe database operation.
5. Calculate the total price.
6. Create the booking record.
7. Commit the transaction.

If booking creation fails after seat allocation, the transaction must roll back the seat reduction.

### Seat allocation concept

Use a conditional database update:

```sql
UPDATE events
SET seats_available = seats_available - :ticketCount
WHERE id = :eventId
AND seats_available >= :ticketCount;
```

Check the affected row count:

- One row updated: allocation succeeded.
- Zero rows updated: event does not have sufficient available seats, or does not exist.

## 8. Cancellation Transaction Design

The cancellation workflow must prevent duplicate cancellation and duplicate seat restoration.

### Transaction sequence

1. Find the booking belonging to the authenticated user.
2. Verify that the booking is CONFIRMED.
3. Verify that the event has not started.
4. Change booking status to CANCELLED.
5. Restore the booked ticket count.
6. Commit the transaction.

If seat restoration fails, the booking status change must roll back.

Concurrent cancellation requests must be protected using an appropriate database locking or conditional-update strategy.

## 9. API Request and Response DTOs

Initial DTO design:

### RegisterRequest

```json
{
  "name": "Customer",
  "email": "customer@example.com",
  "password": "password123"
}
```

The client cannot assign its own role.

### LoginRequest

```json
{
  "email": "customer@example.com",
  "password": "password123"
}
```

### CreateEventRequest

```json
{
  "eventCode": "EVT001",
  "name": "Music Festival",
  "venue": "Pune",
  "category": "CONCERT",
  "eventDateTime": "2027-02-15T18:00:00",
  "ticketPrice": 500,
  "seatsAvailable": 100
}
```

### BookTicketRequest

```json
{
  "tickets": 2
}
```

### BookingResponse

```json
{
  "bookingId": 101,
  "eventId": 10,
  "ticketCount": 2,
  "ticketPriceAtBooking": 500,
  "totalPrice": 1000,
  "bookedAt": "2027-01-10T12:30:00",
  "status": "CONFIRMED"
}
```

## 10. Security Design

- Store passwords using BCrypt hashing.
- Authenticate users using JWT.
- Enforce administrator access on event management APIs.
- Derive the authenticated user identity from the security context.
- Never trust user IDs supplied by the client for ownership checks.
- Verify booking ownership before viewing or cancelling a booking.
- Validate all incoming request data.
- Do not expose internal exception details or password hashes in API responses.

## 11. Testing Strategy

Tests will be written before implementation.

### Authentication tests
- Register with valid information.
- Reject duplicate email.
- Reject invalid email.
- Reject blank password.
- Ensure password is not stored in plain text.
- Reject invalid login credentials.

### Event tests
- Create event successfully.
- Reject duplicate event code.
- Reject invalid ticket price.
- Reject negative seats.
- Reject unauthorized event creation.
- Search and filter events correctly.

### Booking tests
- Book available seats.
- Reject zero tickets.
- Reject negative tickets.
- Reject tickets exceeding available seats.
- Reject booking past events.
- Preserve ticket price at booking time.
- Verify seat count remains unchanged when booking fails.
- Prevent overselling under concurrent requests.

### Cancellation tests
- Cancel an owned booking.
- Reject cancellation by another user.
- Reject cancellation after the event starts.
- Reject repeated cancellation.
- Restore seats after successful cancellation.
- Roll back cancellation if seat restoration fails.
- Prevent duplicate seat restoration under concurrent cancellation.

## 12. Implementation Strategy

The application will be developed incrementally.

1. Project configuration and database verification.
2. User entity and registration.
3. Authentication and JWT.
4. Event management.
5. Event search and filtering.
6. Ticket booking.
7. Booking cancellation.
8. React frontend.
9. Integration testing.
10. Documentation and final submission.

Each feature follows Red-Green-Refactor.

No feature will be considered complete merely because its code compiles. Its behavior must be tested.
