# High-Level Design (HLD)
## Event Ticket Booking System

**Project:** Incubyte TDD Kata – Event Ticket Booking System  
**Backend:** Java 21, Spring Boot  
**Frontend:** React, HTML5, CSS3, Tailwind CSS  
**Database:** PostgreSQL  
**Architecture:** Layered Modular Monolith  
**Authentication:** JWT-based authentication

---

## 1. Project Overview

The Event Ticket Booking System is a full-stack application that allows customers to discover upcoming events, book tickets, and manage their bookings.

Administrators can create, update, and delete events, as well as manage available seats.

The application consists of a React frontend, a Spring Boot REST API, and a PostgreSQL relational database.

## 2. System Objectives

- Provide secure user registration and login.
- Allow users to browse and search upcoming events.
- Allow authenticated users to book tickets.
- Prevent booking more tickets than available seats.
- Allow users to view and cancel their own bookings.
- Allow administrators to manage events and available seats.
- Maintain consistent booking and seat availability data.
- Provide meaningful validation and error responses.

## 3. Architecture Style

The application follows a **Layered Modular Monolith** architecture.

The backend is organized into separate layers with clearly defined responsibilities.

### Architecture Diagram

```text
+-----------------------------+
|       React Frontend        |
|                             |
| Login / Registration        |
| Event Dashboard             |
| Booking Management          |
| Admin Dashboard             |
+--------------+--------------+
               |
               | HTTP / JSON
               | JWT
               v
+-----------------------------+
|       Spring Boot API       |
|                             |
| +-------------------------+ |
| |    Controller Layer     | |
| +-------------------------+ |
|             |               |
|             v               |
| +-------------------------+ |
| |      Service Layer      | |
| +-------------------------+ |
|             |               |
|             v               |
| +-------------------------+ |
| |    Repository Layer     | |
| +-------------------------+ |
+--------------+--------------+
               |
               | JPA / Hibernate
               v
+-----------------------------+
|         PostgreSQL          |
|                             |
| Users                       |
| Events                      |
| Bookings                    |
+-----------------------------+
```

## 4. Major System Components

### 4.1 React Frontend

Responsible for:
- User registration and login.
- Displaying upcoming events.
- Searching and filtering events.
- Booking tickets.
- Displaying personal booking history.
- Cancelling eligible bookings.
- Providing administrator event management interfaces.

### 4.2 Spring Boot Backend

Responsible for:
- Exposing REST APIs.
- Validating incoming requests.
- Executing business rules.
- Managing authentication and authorization.
- Coordinating booking and cancellation workflows.
- Maintaining database consistency.

### 4.3 PostgreSQL Database

Provides persistent storage for:
- User accounts.
- Event information.
- Booking records.

An in-memory database will not be used.

## 5. Backend Layer Responsibilities

### Controller Layer

- Receives HTTP requests.
- Validates request structure.
- Calls the appropriate service.
- Returns HTTP responses.
- Does not contain business workflows.

### Service Layer

- Contains application business logic.
- Coordinates multiple repository operations.
- Enforces business rules.
- Manages transaction boundaries.
- Coordinates booking and cancellation operations.

### Repository Layer

- Handles database access.
- Uses Spring Data JPA.
- Provides data retrieval and persistence operations.

### Entity Layer

- Represents persistent database entities.
- Defines relationships between users, events, and bookings.

### DTO Layer

- Defines API request and response structures.
- Prevents direct exposure of persistence entities.
- Controls which fields clients can submit or receive.

## 6. Main Functional Modules

| Module | Responsibilities |
|---|---|
| Authentication | Registration, login, JWT |
| User Management | User information and roles |
| Event Management | Event CRUD and search |
| Booking Management | Ticket booking and booking history |
| Cancellation | Booking cancellation and seat restoration |
| Seat Management | Seat allocation and availability |

## 7. Database Overview

The initial database design contains three primary entities.

### User

Stores customer and administrator information.

### Event

Stores event details, ticket prices, and available seats.

### Booking

Stores the relationship between a user and an event, together with the purchase information.

A booking stores the ticket price and total price at booking time so that historical booking information does not change when the event's current price changes.

### Entity Relationships

```text
USER
 |
 | 1
 |
 | N
BOOKING
 |
 | N
 |
 | 1
EVENT
```

- One user can have multiple bookings.
- One event can have multiple bookings.
- Each booking belongs to one user and one event.

## 8. Authentication and Authorization

The application uses token-based authentication with JWT.

### Authentication

- Users register with their account details.
- Passwords are stored using secure password hashing.
- Users authenticate through the login API.
- Successful authentication provides a JWT.

### Authorization

- Normal users can access permitted customer functionality.
- Administrators can manage events.
- Users can access only their own booking records.
- The backend independently enforces authorization rules.

Frontend restrictions are not considered security enforcement.

## 9. Important Business Workflows

### 9.1 Ticket Booking

```text
Client Request
     |
     v
Booking Controller
     |
     v
Booking Service
     |
     v
Validate Request
     |
     v
Check Event
     |
     v
Validate Event Date
     |
     v
Allocate Available Seats
     |
     v
Calculate Booking Total
     |
     v
Save Booking
     |
     v
Commit Transaction
```

Booking creation and seat reduction must participate in the same database transaction.

### 9.2 Ticket Cancellation

```text
Client Request
     |
     v
Booking Controller
     |
     v
Cancellation Service
     |
     v
Verify Ownership
     |
     v
Check Booking Status
     |
     v
Check Event Start Time
     |
     v
Mark Booking Cancelled
     |
     v
Restore Available Seats
     |
     v
Commit Transaction
```

Cancellation and seat restoration must participate in the same database transaction.

### 9.3 Concurrency Management

The system must prevent multiple concurrent booking requests from reserving the same available seats.

Seat allocation will use a database-level concurrency-safe operation.

Duplicate cancellation must not restore seats more than once.

Idempotency protection for repeated booking requests will also be considered.

## 10. API Modules

| Module | Endpoint | Purpose |
|---|---|---|
| Auth | POST /api/auth/register | Register user |
| Auth | POST /api/auth/login | Authenticate user |
| Events | POST /api/events | Create event (Admin) |
| Events | GET /api/events | List upcoming events |
| Events | GET /api/events/search | Search and filter events |
| Events | PUT /api/events/{id} | Update event (Admin) |
| Events | DELETE /api/events/{id} | Delete event (Admin) |
| Events | POST /api/events/{id}/add-seats | Add seats (Admin) |
| Bookings | POST /api/events/{id}/book | Book tickets |
| Bookings | GET /api/bookings/me | View own bookings |
| Bookings | POST /api/bookings/{id}/cancel | Cancel own booking |

## 11. Non-Functional Considerations

### Security
- Password hashing.
- JWT validation.
- Role-based authorization.
- Booking ownership verification.
- Input validation.
- Safe error responses.

### Reliability
- Transaction management.
- Database constraints.
- Concurrency-safe seat allocation.
- Duplicate cancellation prevention.

### Maintainability
- Separation of concerns.
- SOLID principles where appropriate.
- Meaningful class and method names.
- Automated tests.
- Small, descriptive Git commits.

### Testability
- Unit tests for business rules.
- Repository tests for persistence behavior.
- Integration tests for API workflows.
- Tests for failure scenarios and edge cases.

## 12. Development Approach

The project will follow Test-Driven Development:

1. Red: Write a failing test.
2. Green: Implement the minimum code to pass.
3. Refactor: Improve the implementation without breaking tests.

AI tools may assist with learning, design discussions, testing, debugging, and implementation. All AI usage will be documented according to the assessment requirements.

## 13. Out of Scope

The initial implementation will not introduce:
- Microservices.
- Distributed messaging.
- Payment gateway integration.
- Redis caching.
- Complex distributed infrastructure.

These are unnecessary for the current assessment requirements.

## 14. Future Improvements

Potential improvements after core requirements are complete:
- Automated deployment.
- CI/CD pipeline.
- Improved observability and logging.
- More advanced search capabilities.
- Additional booking protections and monitoring.
