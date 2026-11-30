# Improvement plan

Based on the requirements assessment dated 2026-11-30. All 11 functional requirements have source implementations, which gives the project a solid foundation. For this course submission, the plan focuses on four High and Medium improvements that help demonstrate and explain the work already completed.

| Priority | Improvement | Why it helps | Completion check |
| --- | --- | --- | --- |
| High | Run the full PostgreSQL integration suite and check coverage | Running the 13 database tests will provide evidence for persistence, constraints, and schedule queries. The default run reached 43% coverage; the full suite will show how close the project is to its 90% target. | Run `mvn -Ddb.integration=true verify` with PostgreSQL configured; confirm no skipped integration tests, no failures/errors, and at least 90% line coverage. Address any remaining gaps with meaningful tests or fixes. |
| Medium | Use streams/lambdas for upcoming-booking filtering and sorting | Schedules already work through SQL. Adding appropriate streams/lambdas will make the requested Java skills visible in this use case. | Production schedule processing demonstrates the required streams/lambdas; tests confirm classroom/customer scope, chronological order, and exclusion of past bookings. Preserve efficient SQL retrieval. |
| Medium | Align the detailed UML with the code | Bringing the diagram up to date will help the examiner follow the implemented customer types, equipment model, time handling, and responsibilities. | Update `docs/uml-design.md` to reflect the sealed customer interface, records, `OffsetDateTime`, actual method signatures, and schedule components; remove obsolete open decisions. |
| Medium | Consolidate duplicate schedule repository queries | Keeping one implementation will make the schedule code easier to explain, test, and maintain. No current functional failure was found. | Choose one production schedule query path, update callers/tests, and remove redundant methods while preserving all three schedule views. |

## Database verification steps

Use a local development database. The integration tests write database records.

1. Copy `.env.example` to `.env` if needed and set a non-empty `POSTGRES_PASSWORD`.
2. Run `docker compose up -d database`.
3. Load the configuration and run verification:

   ```bash
   set -a && source .env && set +a
   mvn -Ddb.integration=true verify
   ```

4. Inspect the test summary and `target/site/jacoco/index.html`. Record the actual full-suite result before concluding that coverage needs more tests.

## Course scope

Demonstration room data is suitable for this course project when clearly labeled. Replacing it with real facility data and a broader class-comment review are outside this active improvement plan. This prioritization does not change the original assignment requirements.

Cancellation, rescheduling, recurring bookings, authentication, console customer editing/deletion, and equipment-catalog editing are optional scope extensions. Their absence does not leave a supplied functional requirement unimplemented. Confirm a new requirement before prioritizing them over the work above.

See [requirements](PROJECT_REQUIREMENTS.md), [scenario](PROJECT_SCENARIO.md), and the [README assessment](README.md#implementation-assessment) for supporting context.
