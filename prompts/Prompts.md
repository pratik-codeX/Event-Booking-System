Purpose
-------
This file contains a small, curated set of representative prompts describing the
AI-assisted work used while building StagePass (Event Ticket Booking System).

Important:
These are selected/curated prompts for documentation. They are NOT complete
ChatGPT/Codex conversation exports and must not be represented as full chat
history. If the assessment requires original AI conversation history, include
the original unmodified exports separately wherever available.

PROMPT 1 — PROJECT REQUIREMENTS AND IMPLEMENTATION PLAN
------------------------------------------------------
Act as a senior software engineer and help me plan an Event Ticket Booking
System from the assessment requirements.

First inspect the existing repository and identify what is already implemented.
Do not overwrite working code or assume the repository is empty. Break the
requirements into backend, frontend, database, security, testing, and
documentation tasks. Propose a practical implementation order and identify
important business rules and edge cases before making changes.

Keep the design understandable and maintainable. Explain major decisions and
call out any requirement that is ambiguous instead of silently guessing.

PROMPT 2 — BACKEND BOOKING AND CANCELLATION
-------------------------------------------
Inspect the existing Spring Boot backend and implement the event ticket booking
and cancellation workflows in the existing project structure.

Requirements:
- A user can book one or more tickets for an upcoming event.
- Reject zero/negative ticket quantities and quantities greater than available
  seats.
- A failed booking must not reduce the available seat count.
- Prevent overselling when multiple users attempt to book the remaining seats
  concurrently.
- Store the booking owner, event, ticket count, booking time, status, and the
  ticket price used at booking time.
- Calculate and persist the total booking price.
- Allow only the booking owner to cancel, and only before the event starts.
- Reject repeated cancellation and restore seats exactly once.
- Derive the user identity from the authenticated security context, not from a
  user ID supplied by the client.

Use appropriate transaction boundaries and database-level conditional updates
where needed to protect seat availability and cancellation state. Add tests
for validation, ownership, rollback, and concurrent requests. Explain how the
implementation prevents race conditions.

PROMPT 3 — EVENT MANAGEMENT AND SEARCH
--------------------------------------
Inspect the existing event module and implement the required event-management
features without duplicating existing functionality.

Support:
- Public retrieval of upcoming events.
- Admin-only event creation, update, deletion, and adding seats.
- Search/filtering by the supported event fields, including name, venue,
  category, date range, and price range.
- Validation of event data and uniqueness of the event code, including during
  updates.
- Safe handling of events that already have booking records.

Keep controller, service, repository, DTO, and persistence responsibilities
separate. Add tests for normal cases, invalid input, authorization, and relevant
database constraints. Explain any decisions that affect existing bookings or
historical records.

PROMPT 4 — REACT USER AND ADMIN FLOWS
-------------------------------------
Inspect the existing React frontend and connect the required user journeys to
the real backend APIs.

Implement or complete:
- Registration and login.
- Authenticated access to protected pages.
- Upcoming event listing and search/filter controls.
- Ticket quantity selection and booking.
- A My Bookings page with booking status and cancellation where permitted.
- Admin event creation, editing, deletion, and adding seats.
- Clear loading, empty, validation, and API-error states.
- Responsive layouts.

Reuse the existing project structure and components where practical. Do not
replace real API integration with hard-coded mock data. Keep authentication
handling consistent with the backend security design. Run the frontend build
and report any checks that could not be completed.

PROMPT 5 — TESTING, SECURITY REVIEW, AND DOCUMENTATION
------------------------------------------------------
Review the completed StagePass implementation against the assessment
requirements.

Check:
- Authentication and role-based endpoint access.
- Booking validation, seat consistency, and transaction rollback.
- Concurrent booking attempts and repeated cancellation attempts.
- Booking ownership and cancellation time restrictions.
- Event search, event-code uniqueness, and deletion constraints.
- Frontend integration and production build.
- Setup instructions, environment variables, API documentation, architecture
  documents, and test report.

Add or improve automated tests for gaps you find. Do not claim a test passed
unless it was actually executed successfully. Distinguish automated test
results from manual browser testing, and clearly list anything that remains
unverified. Avoid unrelated refactoring.

END