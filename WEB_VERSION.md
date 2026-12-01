# Rental application web version

This document records the team's proposed architecture and delivery approach for the classroom rental application's web version. The scope covers customer registration, classroom availability, reservations, and schedules. The web version builds on the console application's domain model, application services, repository interfaces, and PostgreSQL rules. The console remains available as another presentation adapter. The web application and managed database migration remain proposed enhancements outside the implemented console application and current course requirements.

## Shared application design

| Existing component | Role in the web version |
| --- | --- |
| Domain records and customer abstractions | Customer, classroom, booking, equipment, and room-requirement rules remain independent of the user interface. |
| `CustomerService`, `ClassroomService`, `RoomSearchService`, `BookingService`, and `BookingScheduleService` | Console and web controllers share application use cases, with authorization and transaction coordination at the application boundary. |
| Repository interfaces | Existing persistence contracts allow both interfaces to use the same booking behavior. |
| JDBC repositories and PostgreSQL schema | SQL, foreign keys, indexes, and the booking overlap constraint carry forward. Connection handling requires adaptation for web transactions and pooling. |
| Console controllers and `ConsoleView` | The console presentation remains separate from the proposed HTTP controllers and web views. |
| `BookingTimeFormat` | Console parsing stays in the console adapter. Web input has its own validation, with the same timezone-aware storage and explicit daylight-saving handling. |
| Domain and database tests | Existing behavioral coverage forms the baseline, extended by HTTP, authorization, and concurrent-booking tests. |

The proposed architecture is a **modular monolith** with customer, classroom, and booking features in one deployable backend. **Ports and adapters** separate console and HTTP entry points from application use cases. The **repository pattern** and **service layer** preserve the existing boundaries, with **MVC** at the presentation boundary. **Dependency injection** supplies services and repositories, while request/response **DTOs** separate HTTP contracts from domain objects. Microservices are unnecessary for the current scope.

## Framework and web behavior

The proposed stack combines Spring Boot and Spring MVC for the web adapter, Spring Security for authentication and authorization, Bean Validation for request validation, Spring JDBC for reuse of existing SQL, and a managed HikariCP `DataSource` for connection pooling. The Spring Boot version remains an implementation decision, subject to Java 25 compatibility and the supported releases listed in its [system requirements](https://docs.spring.io/spring-boot/system-requirements.html).

Thymeleaf is the initial frontend proposal for room search, booking forms, and schedules because it keeps the UI and backend in one deployable application. A React and TypeScript frontend is an alternative if interactive calendars justify a separate frontend build and API contract. In either approach, Java application services own booking rules.

The web design replaces static `DatabaseManager` access with an injected connection provider. Related repository operations participate in one service-level transaction. PostgreSQL's overlap constraint remains the final safeguard when two users submit the same room and timeslot, with an HTTP `409 Conflict` response for the unsuccessful request. Availability search alone cannot guarantee a successful reservation.

Authenticated identities map to booking users, and the backend enforces customer ownership and staff permissions. Supabase Auth is an optional identity provider; a JWT received by the Java backend does not automatically establish a user's identity for JDBC database policies.

## Migration from Docker PostgreSQL to Supabase

Supabase is the proposed managed PostgreSQL host for the deployed web application. The Java backend requires separate application hosting, while Docker PostgreSQL remains the local development and CI database. The existing `DatabaseConfig` supports `JDBC_URL`, `POSTGRES_USER`, and `POSTGRES_PASSWORD`, so database hosting and the web interface can evolve independently.

The migration has seven stages, each with a defined outcome:

| Stage | Team approach and expected outcome |
| --- | --- |
| Schema management | Flyway owns versioned schema changes through controlled deployment migrations. Demonstration seeding is limited to development. Separate migration and runtime roles keep schema privileges out of the running application. |
| Staging environment | A dedicated Supabase project provides a rehearsal environment with separate credentials and data. PostgreSQL version compatibility and `btree_gist` support are prerequisites because the booking exclusion constraint depends on them. |
| Connectivity | The backend uses a direct connection when supported by the hosting network, with a session pooler as an alternative for IPv4 connectivity. TLS certificate verification, a bounded application pool, and deployment secrets form the connection configuration. Existing environment variables require explicit Spring configuration mapping unless replaced by `SPRING_DATASOURCE_*`. |
| API exposure | Database access is through the Java backend. The Supabase Data API can remain disabled when unused, or application tables can reside outside exposed schemas. Any later browser access through Supabase APIs requires explicit grants and row-level security policies. JDBC access retains backend authorization. |
| Data transfer rehearsal | An application-scoped backup and restore transfers schema objects, data, and the seed marker into an empty staging target while preserving Supabase-managed schemas. Local ownership and grants are excluded. Restored databases need an agreed Flyway baseline; fresh databases can be initialized through migrations. |
| Validation | Acceptance covers matching row counts, foreign keys, indexes, time values, customer registration, availability search, and booking creation. Adjacent bookings remain valid, and concurrent overlapping submissions produce only one successful reservation. Destructive tests run against an isolated test database. |
| Cutover and recovery | A write pause allows a final backup, transfer, validation, configuration switch, and smoke test before writes resume. The original Docker volume remains available for recovery. Once Supabase receives new writes, rollback includes reconciliation of those writes. |

Provider references: [database connections](https://supabase.com/docs/guides/database/connecting-to-postgres), [PostgreSQL migration](https://supabase.com/kb/guides/migrate-from-postgres), [extensions](https://supabase.com/docs/guides/database/extensions), and [API security](https://supabase.com/docs/guides/api/securing-your-api). Endpoint details and provider capabilities remain subject to verification during implementation.

## Delivery order and later improvements

The proposed delivery sequence separates database migration from the web adapter so each can be verified independently. Schema migrations and environment separation come first, followed by Supabase connectivity and data-transfer rehearsal. Web room search, booking creation, and schedules then build on the shared services. Public deployment depends on completed authentication, authorization, monitoring, and a successful backup restoration rehearsal.

Later enhancements can include cancellation and rescheduling, audit history, bounded and paginated schedule endpoints, idempotency keys for repeated booking submissions, and accessible calendar navigation. Optimistic locking is a candidate for handling concurrent edits. A transactional outbox would support reliable notifications by recording a committed booking and its notification work together.
