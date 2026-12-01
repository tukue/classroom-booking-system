# Improvement plan

Based on the requirements assessment dated 2026-11-30. All 11 functional requirements have source implementations, which gives the project a solid foundation. For this course submission, the plan focuses on four High and Medium improvements that help demonstrate and explain the work already completed.

| Priority | Improvement | Why it helps | Completion check |
| --- | --- | --- | --- |
| High — complete | Run the full PostgreSQL integration suite and check coverage | All 13 database tests now run successfully, providing evidence for persistence, constraints, and schedule queries. Full-suite coverage is 90.17%, above the 90% target. | Met by `bash scripts/verify-db.sh`: 54 tests passed, zero skipped, and the unchanged 90% coverage gate passed. |
| Medium — complete | Use streams/lambdas for upcoming-booking filtering and sorting | The schedule service now demonstrates stream predicates and chronological sorting while SQL excludes past bookings. | Production schedule processing demonstrates the required streams/lambdas; tests confirm classroom/customer scope, chronological order, and exclusion of past bookings. Preserve efficient SQL retrieval. |
| Medium — complete | Align the detailed UML with the code | Bringing the diagram up to date will help the examiner follow the implemented customer types, equipment model, time handling, and responsibilities. | Met: domain/service diagrams and architecture reflect the current types, signatures, and schedule components; obsolete design decisions were removed. |
| Medium — complete | Consolidate duplicate schedule repository queries | Keeping one implementation will make the schedule code easier to explain, test, and maintain. No current functional failure was found. | Met: one shared query helper and row mapping in `JdbcBookingRepository`; scoped methods bind classroom/customer IDs in SQL. Streams retain cutoff validation and ordering. |

## Database verification — completed

Review follow-up complete: classroom/customer requests filter in PostgreSQL through one shared query helper, so unrelated rows stay in the database. Streams recheck the inclusive cutoff and sort the matching results. A start-time index supports the full-system query, and the existing composite indexes support scoped queries. Verification confirms that scoped reads stay scoped and the full schedule includes bookings more than a year away; no new date-window policy was introduced.

Run the repeatable full verification with Java 25, Maven, Docker, and Docker Compose installed:

```bash
bash scripts/verify-db.sh
```

The runner creates a temporary PostgreSQL 17 database, generates its password, selects an available localhost port, waits for readiness, and runs `mvn -Ddb.integration=true clean verify`. It removes the test container and its data afterward. It does not require `.env` or use the development database.

Initial database baseline on 2026-11-30: **54 tests passed, zero failures/errors/skips, 90.17% overall coverage**. The high-priority improvement is complete. The original 13 skipped integration tests all ran successfully; no extra tests or coverage-threshold changes were needed. The three Medium improvements are now implemented: schedule streams, one schedule query path, and current UML/architecture diagrams. See [requirement gaps](REQUIREMENT_GAPS.md) for evidence and the latest verification result.

Latest verification after the Europe/Stockholm local-time refactor: **63 tests passed, zero failures/errors/skips, 90.59% overall coverage**. The 90% threshold is unchanged, and all four planned improvements are complete.

## Course scope

The time-format usability follow-up aligns valid test fixtures and documented examples with minute precision. Console input and schedule display use `YYYY-MM-DD HH:MM` in `Europe/Stockholm`; timezone-aware storage and second/sub-second boundary coverage remain intact. This is a presentation improvement, not a new assignment requirement.

Demonstration room data is suitable for this course project when clearly labeled. Replacing it with real facility data and a broader class-comment review are outside this active improvement plan. This prioritization does not change the original assignment requirements.

Cancellation, rescheduling, recurring bookings, authentication, console customer editing/deletion, and equipment-catalog editing are optional scope extensions. Their absence does not leave a supplied functional requirement unimplemented. Confirm a new requirement before prioritizing them over the work above.

See [requirements](PROJECT_REQUIREMENTS.md), [scenario](PROJECT_SCENARIO.md), and the [README assessment](README.md#implementation-assessment) for supporting context.

## Future enhancements

See [Future enhancements for the web version](FUTURE_ENHANCEMENTS.md) for the proposed web application, reuse of the console design, framework choices, and Docker-to-Supabase migration plan. This work is outside the current console application and course requirements.
