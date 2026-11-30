# Improvement plan

Based on the requirements assessment dated 2026-11-30. All 11 functional requirements have source implementations, which gives the project a solid foundation. For this course submission, the plan focuses on four High and Medium improvements that help demonstrate and explain the work already completed.

| Priority | Improvement | Why it helps | Completion check |
| --- | --- | --- | --- |
| High — complete | Run the full PostgreSQL integration suite and check coverage | All 13 database tests now run successfully, providing evidence for persistence, constraints, and schedule queries. Full-suite coverage is 90.17%, above the 90% target. | Met by `bash scripts/verify-db.sh`: 54 tests passed, zero skipped, and the unchanged 90% coverage gate passed. |
| Medium | Use streams/lambdas for upcoming-booking filtering and sorting | Schedules already work through SQL. Adding appropriate streams/lambdas will make the requested Java skills visible in this use case. | Production schedule processing demonstrates the required streams/lambdas; tests confirm classroom/customer scope, chronological order, and exclusion of past bookings. Preserve efficient SQL retrieval. |
| Medium | Align the detailed UML with the code | Bringing the diagram up to date will help the examiner follow the implemented customer types, equipment model, time handling, and responsibilities. | Update `docs/uml-design.md` to reflect the sealed customer interface, records, `OffsetDateTime`, actual method signatures, and schedule components; remove obsolete open decisions. |
| Medium | Consolidate duplicate schedule repository queries | Keeping one implementation will make the schedule code easier to explain, test, and maintain. No current functional failure was found. | Choose one production schedule query path, update callers/tests, and remove redundant methods while preserving all three schedule views. |

## Database verification — completed

Run the repeatable full verification with Java 25, Maven, Docker, and Docker Compose installed:

```bash
bash scripts/verify-db.sh
```

The runner creates a temporary PostgreSQL 17 database, generates its password, selects an available localhost port, waits for readiness, and runs `mvn -Ddb.integration=true clean verify`. It removes the test container and its data afterward. It does not require `.env` or use the development database.

Verified on 2026-11-30: **54 tests passed, zero failures/errors/skips, 90.17% line coverage (890/987 lines), BUILD SUCCESS**. The high-priority improvement is complete. The original 13 skipped integration tests all ran successfully; no extra tests or coverage-threshold changes were needed. The three Medium improvements remain open.

## Course scope

Demonstration room data is suitable for this course project when clearly labeled. Replacing it with real facility data and a broader class-comment review are outside this active improvement plan. This prioritization does not change the original assignment requirements.

Cancellation, rescheduling, recurring bookings, authentication, console customer editing/deletion, and equipment-catalog editing are optional scope extensions. Their absence does not leave a supplied functional requirement unimplemented. Confirm a new requirement before prioritizing them over the work above.

See [requirements](PROJECT_REQUIREMENTS.md), [scenario](PROJECT_SCENARIO.md), and the [README assessment](README.md#implementation-assessment) for supporting context.
