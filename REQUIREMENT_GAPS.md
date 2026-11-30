# Requirement gaps

Assessment date: 2026-11-30. Sources: [project requirements](PROJECT_REQUIREMENTS.md), [scenario](PROJECT_SCENARIO.md), current application code, and the local Maven verification result.

All 11 scenario features have source implementations connected to the console. The remaining work builds on that progress: verify database behavior and make the implementation easier to demonstrate and explain. The active course plan covers High priority GAP-01 and Medium priority GAP-02 through GAP-04.

## Course improvement priorities

| ID | Requirement or expectation | Current gap and evidence | Impact | Acceptance criteria |
| --- | --- | --- | --- | --- |
| GAP-01 | Verify SQL/JDBC behavior and meet the implementation plan's 90% line-coverage target | `mvn verify` ran 41 passing tests and skipped 13 integration tests. Coverage was 43%, so verification failed. Tests require `-Ddb.integration=true`; local database configuration was absent. See [pom.xml](pom.xml) and [integration tests](src/test/java/com/classroombooking/infrastructure/database/DatabaseIntegrationTest.java). | Database behavior and full-suite coverage remain unverified locally. The default build does not pass the coverage gate. This is not evidence that the full suite fails. | Run PostgreSQL-enabled verification with zero failures/errors and no skipped integration tests; achieve at least 90% coverage without lowering the threshold. Record the result. |
| GAP-02 | Demonstrate collections, streams, and lambdas for filtering/sorting upcoming bookings where appropriate | Search uses streams; production schedules use SQL filtering/sorting in [JdbcBookingScheduleRepository](src/main/java/com/classroombooking/infrastructure/persistence/JdbcBookingScheduleRepository.java). | Schedule functionality exists, but the Java technique requested for this use case is absent. | Demonstrate appropriate stream-based schedule filtering/sorting in production code, preserve efficient data retrieval, and test time boundaries, chronological ordering, and classroom/customer scope. |
| GAP-03 | Provide a UML class diagram reflecting the implementation | [Detailed UML](docs/uml-design.md) shows an abstract customer class, equipment enum, `LocalDateTime`, and methods that differ from current code. The README core diagram is closer to the implementation. | Design documentation may mislead reviewers and future developers. | Align diagrams and accompanying prose with the sealed customer interface, records, `OffsetDateTime`, actual repository/service methods, and schedule components; remove obsolete design decisions. |
| GAP-04 | Avoid unused methods and unnecessary code | Schedule queries appear in both [JdbcBookingRepository](src/main/java/com/classroombooking/infrastructure/persistence/JdbcBookingRepository.java) and [JdbcBookingScheduleRepository](src/main/java/com/classroombooking/infrastructure/persistence/JdbcBookingScheduleRepository.java); the console uses the latter. | Duplicate behavior increases maintenance and the chance of divergence. No current functional failure was established. | Consolidate schedule query logic, update consumers/tests, and preserve all three schedule views. |

The streams wording includes “where appropriate”; GAP-02 records a conservative reading of the assignment, rather than a defect in the existing SQL schedule behavior.

## Outside the active course plan

A broader review of class-purpose comments (previously GAP-05) is deferred as a Low priority improvement. Some classes lack these comments, so the original documentation expectation is still only partially met. Add useful comments when touching code, without expanding this focused plan.

### Demonstration inventory

The [seed inventory](src/main/resources/db/seed.sql) contains 20 demonstration classrooms and two equipment types. This is suitable for a clearly labeled course demonstration. Verified facility data would be needed for real deployment, which is outside this plan. The scenario does not explicitly require enforcing a fixed total of 20 records.

## Implemented requirements

Customer registration, classroom CRUD, availability search, customer/user-linked booking creation, optional comments, overlap prevention, all three upcoming schedule views, SQL/JDBC persistence, and console interaction are implemented. Repository interfaces, customer polymorphism, immutable domain records, exception handling, and JDBC resource management are present. Git history contains focused commits and feature-branch merges into `main`.

This assessment does not mark the submission checklist complete: full verification and the High/Medium improvements remain open; deferred observations are retained for transparency.

## Next implementation order

1. Establish the full PostgreSQL test/coverage baseline (GAP-01).
2. Implement schedule stream processing and consolidate query logic (GAP-02 and GAP-04).
3. Align the UML with the final implementation (GAP-03).
4. Run full verification again and update this document with evidence for closed items.

See [IMPROVEMENTS.md](IMPROVEMENTS.md) for test commands and priorities. Cancellation, rescheduling, recurrence, authentication, customer editing/deletion through the console, and equipment-catalog editing are outside the supplied requirements; they are not missing required features.
