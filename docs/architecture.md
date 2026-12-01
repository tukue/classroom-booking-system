# Classroom Rental App Architecture

The application is a console-based Java program using MVC at the presentation boundary, with a small DDD-inspired domain model. Application services coordinate use cases, repository interfaces abstract persistence, JDBC repository classes execute SQL, and a relational database stores customers, booking users, classrooms, equipment, and bookings.

## Runtime architecture

```mermaid
flowchart TB
    Operator[Facility company booking user]

    subgraph Application[Java application]
        subgraph Presentation[View and Controller]
            Menu[ConsoleMenu<br/>dispatches actions]
            View[ConsoleView<br/>prompts and output]
            CustomerController[CustomerController]
            ClassroomController[ClassroomController]
            BookingController[BookingController]
            RoomSearchController[RoomSearchController]
            ScheduleController[BookingScheduleController]
        end

        subgraph Model[Model: domain and application services]
            Domain[Customer, Classroom, Booking<br/>RoomRequirements, Equipment]
            CustomerService[Customer service<br/>register company or individual]
            ClassroomService[Classroom service<br/>manage 20 classrooms]
            RoomSearch[Room search service<br/>availability and requirements]
            BookingService[Booking service<br/>create booking]
            ScheduleService[Booking schedule service<br/>filter and sort upcoming bookings]
        end

        subgraph Persistence[Persistence abstraction]
            CustomerRepo[CustomerRepository]
            ClassroomRepo[ClassroomRepository]
            BookingRepo[BookingRepository]
            ScheduleRepo[BookingScheduleRepository]
            AvailabilityRepo[BookingAvailabilityRepository]
        end

        subgraph JdbcLayer[JDBC implementations]
            JdbcCustomer[JdbcCustomerRepository]
            JdbcClassroom[JdbcClassroomRepository]
            JdbcBooking[JdbcBookingRepository]
            JdbcAvailability[JdbcBookingAvailabilityRepository]
            DatabaseManager[DatabaseManager singleton<br/>creates JDBC connections]
        end
    end

    subgraph Docker[Docker Compose]
        DB[(PostgreSQL 17 container)]
    end

    subgraph SharedBackend[Optional shared team environment]
        Supabase[(Supabase managed PostgreSQL)]
    end

    Operator --> Menu
    Menu --> View
    Menu --> CustomerController
    Menu --> ClassroomController
    Menu --> BookingController
    Menu --> RoomSearchController
    Menu --> ScheduleController

    CustomerController --> CustomerService
    ClassroomController --> ClassroomService
    BookingController --> BookingService
    RoomSearchController --> RoomSearch
    ScheduleController --> ScheduleService

    CustomerService --> Domain
    ClassroomService --> Domain
    RoomSearch --> Domain
    BookingService --> Domain

    CustomerService --> CustomerRepo
    ClassroomService --> ClassroomRepo
    RoomSearch --> ClassroomRepo
    RoomSearch --> AvailabilityRepo
    BookingService --> CustomerRepo
    BookingService --> ClassroomRepo
    BookingService --> BookingRepo
    ScheduleService --> ScheduleRepo

    CustomerRepo -. implemented by .-> JdbcCustomer
    ClassroomRepo -. implemented by .-> JdbcClassroom
    BookingRepo -. implemented by .-> JdbcBooking
    ScheduleRepo -. implemented by .-> JdbcBooking
    AvailabilityRepo -. implemented by .-> JdbcAvailability
    JdbcCustomer --> DatabaseManager
    JdbcClassroom --> DatabaseManager
    JdbcBooking --> DatabaseManager
    JdbcAvailability --> DatabaseManager
    DatabaseManager --> DB
    DatabaseManager -. JDBC_URL override .-> Supabase
```

### MVC responsibilities

- **View — `ConsoleView`:** displays the menu, prompts for input, formats search results and bookings, and reports validation errors. It contains no booking or SQL rules.
- **Controllers — customer, classroom, booking, and schedule controllers:** translate console input into service calls, select the relevant use case, and pass results/errors back to the view. Controllers do not contain SQL or domain rules.
- **Model — domain objects and application services:** stores customer/classroom/booking state and enforces booking/search rules. Services coordinate repository calls; JDBC repositories implement persistence.

### Design principles

- **DDD (lightweight):** keep the problem model focused on `Customer`, `Classroom`, `Booking`, `RoomRequirements`, and `Equipment`. Treat `Booking`, `Customer`, and `Classroom` as aggregate roots, and have services coordinate invariants that require checking existing bookings. Keep repository interfaces near the model boundary; JDBC details stay in infrastructure.
- **SOLID:** **Single responsibility** keeps console controllers, application services, domain objects, and JDBC repositories focused. **Open/closed** keeps customer-specific behavior behind the `Customer` abstraction instead of spreading type checks across services. **Liskov substitution** requires both customer subtypes to work wherever a `Customer` is expected. **Interface segregation** keeps customer, classroom, and booking persistence contracts separate. **Dependency inversion** makes services depend on repository interfaces, with JDBC implementations supplied at startup.
- **KISS:** use a small console MVC, a few domain/services/repositories, and only the tables required by the supplied scope. Avoid adding authentication, web controllers, recurring bookings, cancellation workflows, or other unrequested features.
- **Singleton:** use one `DatabaseManager` instance as the JDBC connection factory/configuration holder. It creates a fresh `Connection` per unit of work; never share a live JDBC `Connection` as a singleton. Obtain it once during application startup and pass it into JDBC repositories.

### Console time conversion

`BookingTimeFormat` keeps input/display formatting in the presentation layer. Booking and search select a date first (`today` explicitly or `YYYY-MM-DD`), followed by start and end times (`H:MM` or `HH:MM`). The console resolves `today` in `Europe/Stockholm` and stores that date immediately so revisiting prompts cannot change it at midnight. Both times use the selected date, and the end must be later on the same day. The view displays full dates and padded hours without seconds or offsets. The adapter uses `Europe/Stockholm` rules and rejects invalid or ambiguous local times around daylight-saving transitions. Services and JDBC continue to use `OffsetDateTime`/`TIMESTAMPTZ`; no schema or stored-data conversion is required.

### Schedule queries

`BookingScheduleService` reads an injected clock and calls the matching all-upcoming, classroom, or customer method on `BookingScheduleRepository`. A single `JdbcBookingRepository` implements both booking and schedule ports. Its shared query helper binds the cutoff and optional classroom/customer ID, so scoped requests do not retrieve unrelated bookings. Streams recheck the inclusive cutoff and sort by start instant, with booking UUID text as a stable tie-breaker. Controllers delegate to services. Existing composite indexes support scoped lookups; a `starts_at` index supports the full-system cutoff query. The all-upcoming view intentionally includes every future reservation, without an arbitrary date limit. See the [current UML](uml-design.md) for signatures and flows.

### Request flow

1. `ConsoleView` gathers the requested date/time range, capacity, equipment, accessibility needs, customer, booking user, and optional comments.
2. A controller translates the input to a request and calls `RoomSearchService`, which checks classroom attributes and existing bookings.
3. The controller presents matching rooms. When a room is selected, it calls `BookingService` to validate again and save the booking.
4. JDBC repositories use parameterized SQL and a transaction for the conflict check and booking insert. Results return through the controller to the console view.

## Relational data model

```mermaid
erDiagram
    CUSTOMERS {
        uuid customer_id PK
        varchar customer_type
        varchar display_name
        varchar email
        varchar phone
    }

    BOOKING_USERS {
        uuid booking_user_id PK
        varchar name
        varchar email
    }

    CLASSROOMS {
        uuid classroom_id PK
        varchar name
        int seating_capacity
        boolean accessible
    }

    EQUIPMENT {
        uuid equipment_id PK
        varchar name UK
    }

    CLASSROOM_EQUIPMENT {
        uuid classroom_id PK, FK
        uuid equipment_id PK, FK
    }

    BOOKINGS {
        uuid booking_id PK
        uuid customer_id FK
        uuid booking_user_id FK
        uuid classroom_id FK
        timestamptz starts_at
        timestamptz ends_at
        text comments
    }

    CUSTOMERS ||--o{ BOOKINGS : has
    BOOKING_USERS ||--o{ BOOKINGS : creates
    CLASSROOMS ||--o{ BOOKINGS : reserved_for
    CLASSROOMS ||--o{ CLASSROOM_EQUIPMENT : has
    EQUIPMENT ||--o{ CLASSROOM_EQUIPMENT : assigned_to
```

`CLASSROOM_EQUIPMENT` represents the many-to-many relationship between rooms and equipment. A booking references exactly one customer, one booking user, and one classroom. Equipment and accessibility requirements are matched against classroom data when searching and validating the booking. The classroom table is not constrained to exactly 20 rows so the inventory can be managed. `src/main/resources/db/seed.sql` currently contains clearly labeled demonstration room attributes because the facility's verified inventory was not included in the requirements; replace them when the actual inventory is provided.

The application uses PostgreSQL through the PostgreSQL JDBC driver. Docker Compose runs the database and stores its data in the named `classroom-booking-data` volume. Copy `.env.example` to `.env`, set a non-empty `POSTGRES_PASSWORD`, then start/stop the database with `docker compose up -d database` and `docker compose down`. The application has no default database password and fails clearly when `POSTGRES_PASSWORD` is missing.

From the Java application running on the host, the default JDBC URL is `jdbc:postgresql://localhost:5433/classroom_booking`. `DatabaseManager` reads `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, and `POSTGRES_PASSWORD` from the process environment; `JDBC_URL` can override the generated URL. In WSL, load local settings with `set -a && source .env && set +a` before running Maven. The database service is health-checked before use.

## Possible shared database for team testing

The current setup uses PostgreSQL in local Docker Compose. If the team later wants a shared development/testing database, it can provision a dedicated Supabase project. Supabase provides managed PostgreSQL; the Java application would continue to use the PostgreSQL JDBC driver and repositories, with no Supabase-specific client or API dependency. Developers could point the existing connection factory at Supabase by setting `JDBC_URL`, `POSTGRES_USER`, and `POSTGRES_PASSWORD` in their local, Git-ignored `.env` file. For example, use a JDBC URL in this form, filled with the project's connection details:

```text
JDBC_URL=jdbc:postgresql://<supabase-host>:5432/postgres?sslmode=require
POSTGRES_USER=<supabase-database-user>
POSTGRES_PASSWORD=<supabase-database-password>
```

Use a dedicated development/testing project rather than a production database: schema initialization creates/updates tables and seed data, and integration tests insert and delete test records. Keep GitHub Actions on its isolated PostgreSQL service so each CI run does not depend on shared team data or network availability. Local Docker Compose remains available for offline development.

To initialize the schema and run the console readiness check from WSL:

```bash
docker compose up -d database
set -a && source .env && set +a
mvn compile exec:java
```

Run the PostgreSQL integration check from WSL with the `.env` credentials loaded into Maven's environment:

```bash
set -a && source .env && set +a
mvn -Ddb.integration=true verify
```

That verification also enforces at least 90% line coverage and writes the report to `target/site/jacoco/index.html`.
