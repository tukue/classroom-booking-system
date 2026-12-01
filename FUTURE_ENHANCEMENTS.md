# Future enhancements for the web version

Status: proposed, outside the current console application and course requirements. Develop a web version by reusing the console application's domain model, application services, repository interfaces, and PostgreSQL rules. Keep the console interface available as another presentation adapter. The following frameworks and migration steps describe future work; they are not implemented features.

## Reuse the existing design

| Existing component | Role in the future web version |
| --- | --- |
| Domain records and customer abstractions | Reuse customer, classroom, booking, equipment, and room-requirement rules independently of the user interface. |
| `CustomerService`, `ClassroomService`, `RoomSearchService`, `BookingService`, and `BookingScheduleService` | Share application use cases between console and web controllers. Add authorization and transaction coordination at the application boundary as needed. |
| Repository interfaces | Keep persistence behind the existing contracts so both interfaces use the same booking behavior. |
| JDBC repositories and PostgreSQL schema | Reuse SQL, foreign keys, indexes, and the exclusion constraint that prevents overlapping bookings. Adapt connection handling for web transactions and pooling. |
| Console controllers and `ConsoleView` | Retain for console use; add separate HTTP controllers and web views. |
| `BookingTimeFormat` | Keep console-specific parsing in the console adapter. Define separate web input validation while preserving timezone-aware storage and explicit daylight-saving handling. |
| Domain and database tests | Retain their behavioral coverage and add HTTP, authorization, and concurrent-booking tests. |

Use a **modular monolith** with customer, classroom, and booking features in one deployable backend. Apply **ports and adapters** to separate console and HTTP entry points from application use cases; retain the **repository pattern**, **service layer**, and **MVC** at the presentation boundary. Use **dependency injection** to supply services and repositories, and request/response **DTOs** to keep HTTP contracts separate from domain objects. Microservices are unnecessary for the current scope.

## Framework and web behavior

Use Spring Boot with Spring MVC for the web adapter, Spring Security for authentication and authorization, Bean Validation for request validation, Spring JDBC for incremental reuse of existing SQL, and a managed HikariCP `DataSource` for connection pooling. Select a supported Spring Boot release compatible with Java 25; consult its [system requirements](https://docs.spring.io/spring-boot/system-requirements.html) when implementation begins.

Start with Thymeleaf views for room search, booking forms, and schedules. A React and TypeScript frontend is an alternative if interactive calendars justify a separate frontend build and API contract. In either approach, Java application services own booking rules.

Replace static `DatabaseManager` access with an injected connection provider. Make related repository operations participate in one service-level transaction. Keep PostgreSQL's overlap constraint as the final safeguard when two users submit the same room and timeslot; return a clear conflict response, such as HTTP `409`, to the losing request. Availability search alone cannot guarantee a successful reservation.

Map authenticated identities to booking users and enforce customer ownership and staff permissions on the backend. Supabase Auth is an optional identity provider; a JWT received by the Java backend does not automatically establish a user's identity for JDBC database policies.

## Future migration from Docker PostgreSQL to Supabase

Supabase would host the deployed web application's PostgreSQL database; the Java web backend still needs application hosting. Keep Docker PostgreSQL for isolated local development and CI. The current `DatabaseConfig` already supports `JDBC_URL`, `POSTGRES_USER`, and `POSTGRES_PASSWORD`, allowing a database migration independently of the web interface.

1. **Prepare schema management.** Introduce Flyway migrations for schema changes. Disable demonstration seeding outside development and replace automatic startup schema changes with a controlled deployment migration. Give the runtime application restricted database privileges and use a separate migration role.
2. **Provision staging.** Create a dedicated Supabase staging project, check PostgreSQL version compatibility, and verify `btree_gist` availability for the booking exclusion constraint. Use separate production credentials and data when production is introduced.
3. **Configure connectivity.** Obtain the actual connection details from Supabase. Use a direct connection when the hosting network supports it, or a session pooler where required by IPv4 connectivity. Configure TLS certificate verification, connection limits, and a bounded application pool. Store credentials in deployment secrets. Explicitly map the existing environment variables to Spring configuration or adopt `SPRING_DATASOURCE_*` settings.
4. **Control API exposure.** For backend-only database access, disable the Supabase Data API if unused or keep application tables outside exposed schemas. If browser access through Supabase APIs is introduced later, define grants and row-level security policies before exposing data. Keep backend authorization explicit for JDBC access.
5. **Rehearse the transfer.** Back up the local database and export only application schema objects and data, including the seed marker. Restore into an empty staging target without local ownership or grant assumptions, preserving Supabase-managed schemas. For existing data, define a Flyway baseline rather than replaying table-creation migrations against restored tables. For a fresh database, apply migrations directly.
6. **Verify staging.** Compare row counts, foreign keys, indexes, and time values. Exercise customer registration, availability search, booking creation, adjacent reservations, and concurrent overlapping submissions. Run destructive integration tests only against an isolated test database.
7. **Cut over.** Pause writes, take a final backup, transfer and validate data, update backend secrets, and smoke-test before reopening writes. Retain the old Docker volume for recovery. After Supabase accepts new writes, rollback must reconcile those writes rather than simply reconnecting to the old database.

Provider references: [database connections](https://supabase.com/docs/guides/database/connecting-to-postgres), [PostgreSQL migration](https://supabase.com/kb/guides/migrate-from-postgres), [extensions](https://supabase.com/docs/guides/database/extensions), and [API security](https://supabase.com/docs/guides/api/securing-your-api). Recheck provider guidance when implementing the migration.

## Delivery order and later improvements

Deliver the database migration and web adapter separately so each can be verified independently. First introduce migrations and environment separation, then rehearse Supabase connectivity and data transfer. Add web room search, booking creation, and schedules using the shared services. Before public deployment, complete authentication, authorization, monitoring, and a backup restoration rehearsal.

Later enhancements can include cancellation and rescheduling, audit history, bounded and paginated schedule endpoints, idempotency keys for repeated booking submissions, and accessible calendar navigation. Use optimistic locking when concurrent edits are introduced. If reliable notifications become a requirement, use a transactional outbox so a committed booking and its notification work are recorded together.
