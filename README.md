# Classroom Booking System

A Java 25 console application for managing classroom availability and bookings for a facility with 20 training rooms. Customers may be companies or individuals. The system is designed to validate classroom capacity, equipment, accessibility, and booking conflicts, and persist data in PostgreSQL through JDBC.

The console application currently supports customer registration and listing, classroom management, availability search, booking creation, and views of upcoming bookings by classroom, customer, or across the system. Booking creation validates the selected customer and room, checks room requirements and availability, and persists the booking together with its booking user. PostgreSQL constraints provide a final safeguard against overlapping bookings.

## Requirements and design

- [Project scenario and functional requirements](PROJECT_SCENARIO.md)
- [Project requirements and submission checklist](PROJECT_REQUIREMENTS.md)
- [Requirement gaps and acceptance criteria](REQUIREMENT_GAPS.md)
- [UML class diagram and domain design](docs/uml-design.md)
- [MVC architecture and relational database model](docs/architecture.md)
- [Feature-by-feature implementation plan](docs/implementation-plan.md)
- [Prioritized improvements and their impact](IMPROVEMENTS.md)

## Implementation assessment

Assessment date: 2026-11-30. Compared the current source with [PROJECT_REQUIREMENTS.md](PROJECT_REQUIREMENTS.md) and [PROJECT_SCENARIO.md](PROJECT_SCENARIO.md). All 11 functional requirements have implementations wired into the application; no required functional feature was found to be wholly missing. The database verification was subsequently completed; execution results are recorded below.

| Required feature | Status | Implementation evidence |
| --- | --- | --- |
| Register company and individual customers | Implemented | `CustomerService`, `CustomerController`, and `JdbcCustomerRepository` register and reload both customer types. |
| Manage classrooms and their attributes | Implemented | `ClassroomService`, `ClassroomController`, and `JdbcClassroomRepository` provide create, list, update, and delete, including equipment links. |
| Search by time, capacity, equipment, and accessibility | Implemented | `RoomSearchService` filters rooms with streams and excludes overlapping bookings through `JdbcBookingAvailabilityRepository`. |
| Create bookings linked to a customer and booking user | Implemented | `BookingController`, `BookingService`, and `JdbcBookingRepository` validate room fit and persist the associations transactionally. |
| Optional booking comments | Implemented | The console accepts comments and `JdbcBookingRepository` saves them in `bookings.comments`. |
| Prevent overlapping bookings | Implemented | Service/repository conflict checks plus the PostgreSQL exclusion constraint in `schema.sql`; adjacent intervals are allowed. |
| View upcoming bookings for a classroom | Implemented | Menu option 8, `BookingScheduleController`, and `JdbcBookingScheduleRepository`. |
| View upcoming bookings for a customer | Implemented | Menu option 9 and the corresponding schedule query. |
| View all upcoming bookings | Implemented | Menu option 10; schedule queries filter by start time and order chronologically. |
| Persist and load data with SQL/JDBC | Implemented | Startup schema/seed initialization and JDBC repositories; customer/classroom operations demonstrate insert, update, delete, and retrieval. |
| Console interaction | Implemented | `Main` wires all controllers into `ConsoleMenu` and `ConsoleView`. |

### Remaining gaps and submission work

For this course project, **High** priority database verification is complete. The remaining active plan covers **Medium** priority schedule streams, UML alignment, and duplicate-query cleanup. All required features have source implementations; these improvements help verify and present that work. See [requirement gaps](REQUIREMENT_GAPS.md) and the [improvement plan](IMPROVEMENTS.md). Inventory replacement and a broader comment review are outside the active plan; the assessment observations below remain for transparency.

- **Database verification — complete.** On 2026-11-30, `bash scripts/verify-db.sh` passed a clean build against an isolated PostgreSQL 17 database: **54 tests passed, zero skipped, and 90.17% line coverage (890/987 lines)**. The configured 90% gate passed without changes to tests, production code, or the threshold. The earlier database-disabled run reached 43%; it did not represent full-suite coverage.
- **Streams for booking schedules — partial technical compliance.** Room search uses collections, streams, and lambdas. Production schedule filtering/sorting uses SQL `WHERE` and `ORDER BY`, rather than Java streams as requested under collections and functional programming. Schedule behavior exists; the specified Java technique is missing for this use case.
- **Detailed UML — partial documentation compliance.** The core diagram below reflects the current domain, but [docs/uml-design.md](docs/uml-design.md) still describes an abstract customer class, equipment enum, `LocalDateTime`, and service/repository methods that differ from the implementation. Update that document to match the sealed `Customer` interface, equipment records, `OffsetDateTime`, and separate schedule components. Its extra customer fields and equipment values are design drift, not requirements from the scenario.
- **Facility inventory — awaiting verified data.** The schema seeds 20 demonstration rooms and two equipment types. Verified facility names, capacities, equipment, and accessibility data have not been supplied. Classroom creation/deletion is supported; the scenario does not explicitly require enforcing exactly 20 records.
- **Code-quality cleanup — partial.** Upcoming-booking queries are duplicated across `BookingRepository`/`JdbcBookingRepository` and `BookingScheduleRepository`/`JdbcBookingScheduleRepository`; the running console uses the latter. Consolidate the unused production path to satisfy the requirement to avoid unnecessary methods. Some service/repository classes also lack the requested class-purpose comments.

OOP abstractions, immutable domain records, repository interfaces, exception-based validation/persistence errors, and JDBC resource management are present. Git history contains focused feature commits and feature-branch merges into `main`, including customer registration, classroom management, room search, booking creation, and schedule views.

Booking cancellation, rescheduling, recurrence, authentication, customer editing/deletion through the console, and equipment-catalog editing are not implemented console features. They are outside the supplied functional requirements and should only be added if the scope changes. Customer update/delete persistence methods already exist.

## Technology

- Java 25 and Maven
- PostgreSQL 17
- JDBC PostgreSQL driver
- Docker Compose for the local database
- JUnit 5 and JaCoCo for testing and line-coverage enforcement

## Run locally (WSL)

1. Copy `.env.example` to `.env` and set a non-empty `POSTGRES_PASSWORD`.
2. Start PostgreSQL:

   ```bash
   docker compose up -d database
   ```

3. Export the `.env` settings into the shell and initialize/check the database:

   ```bash
   set -a && source .env && set +a
   mvn compile exec:java
   ```

The local PostgreSQL port is `5433`. On startup, the application initializes the schema and applies idempotent seed data. The 20 seeded classrooms and their attributes are demonstration inventory; replace them with the facility's verified inventory when available. The application supports classroom creation and deletion, so 20 is not enforced as a fixed maximum.

## Console features

Use the menu to:

- Register company and individual customers and list registered customers.
- List, create, update, and delete classrooms, including capacity, equipment, and accessibility attributes.
- Search for rooms by time range, capacity, required equipment, and accessibility.
- Create a booking for a registered customer, with a booking-user identity and optional comments.
- View upcoming bookings by classroom, by customer, or across the system.

Booking times are entered as ISO-8601 date-times with an offset, for example `2026-12-01T09:00+01:00`.

Stop PostgreSQL with:

```bash
docker compose down
```

## Tests and coverage

For a full local verification with Java 25, Maven, Docker, and Docker Compose installed:

```bash
bash scripts/verify-db.sh
```

This starts an isolated PostgreSQL 17 database on an available localhost port, waits for readiness, and runs `mvn -Ddb.integration=true clean verify`. It generates a temporary password and removes the test container and data afterward, including when verification fails. It does not need `.env` or use the development database. The clean build ensures coverage is measured from this run only.

Run the console customer-booking flow tests without starting PostgreSQL:

```bash
mvn -Dtest=ConsoleMenuTest test
```

The automated console test exercises customer registration, qualifying-room selection, and booking creation, then checks the menu output and saved customer. Unit tests cover domain validation and service behavior. The broader test suite can be run with:

```bash
mvn test
```

Database integration tests are skipped by default; `mvn test` alone does not verify PostgreSQL behavior. To use an already configured **development/test database** instead of the isolated runner, start PostgreSQL and load `.env`:

```bash
set -a && source .env && set +a
mvn -Ddb.integration=true clean verify
```

The Maven build enforces a minimum of 90% line coverage during `verify`. JaCoCo writes its report to `target/site/jacoco/index.html`. Integration tests exercise console customer registration, room search, and booking creation against PostgreSQL, and check repeatable schema initialization, seeded classroom/equipment relationships, email uniqueness, and booking-overlap constraints.

## UML class diagram

```mermaid
classDiagram
    class Customer {
        <<interface>>
        +UUID id()
        +String name()
        +String email()
    }
    class CompanyCustomer
    class IndividualCustomer
    class BookingUser {
        +UUID id
        +String name
        +String email
    }
    class Classroom {
        +UUID id
        +String name
        +int seatingCapacity
        +Set~Equipment~ equipment
        +boolean accessible
        +meetsRequirements(RoomRequirements) boolean
    }
    class Equipment {
        +UUID id
        +String name
    }
    class RoomRequirements {
        +int requiredCapacity
        +Set~Equipment~ requiredEquipment
        +boolean accessibilityRequired
    }
    class Booking {
        +UUID id
        +UUID customerId
        +UUID bookingUserId
        +UUID classroomId
        +OffsetDateTime startsAt
        +OffsetDateTime endsAt
        +String comments
        +overlaps(start, end) boolean
    }

    Customer <|.. CompanyCustomer
    Customer <|.. IndividualCustomer
    Classroom "1" o-- "0..*" Equipment : has
    Customer "1" <-- "0..*" Booking : customer
    BookingUser "1" <-- "0..*" Booking : created by
    Classroom "1" <-- "0..*" Booking : reserved
```

The original detailed design, including services, repository abstractions, and the console booking flow, is in [docs/uml-design.md](docs/uml-design.md). It needs the updates identified in the implementation assessment above.

## Git workflow

Implement one feature at a time on a short-lived branch from `main`. Keep commits small and focused, with messages that explain the change. After review and verification, merge the completed feature branch back into `main`. See the [implementation plan](docs/implementation-plan.md) for the planned feature sequence.
