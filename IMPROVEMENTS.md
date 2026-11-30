# Improvement plan

Based on the requirements assessment dated 2026-11-30. All 11 functional requirements have source implementations. The work below addresses verification, technical compliance, documentation, and maintainability.

| Priority | Improvement | Impact if left unresolved | Completion check |
| --- | --- | --- | --- |
| High | Run the full PostgreSQL integration suite and check coverage | The 13 skipped tests leave database persistence, constraints, and schedule queries unverified in the assessment. The default verification fails at 43% coverage against the configured 90% gate. This does not establish that the full suite would fail. | Run `mvn -Ddb.integration=true verify` with PostgreSQL configured; confirm no skipped integration tests, no failures/errors, and at least 90% line coverage. Address any remaining gaps with meaningful tests or fixes. |
| Medium | Use streams/lambdas for upcoming-booking filtering and sorting | Schedule behavior exists through SQL, but the requested Java functional-programming technique is not demonstrated for schedules. This could affect requirements evaluation. | Production schedule processing demonstrates the required streams/lambdas; tests confirm classroom/customer scope, chronological order, and exclusion of past bookings. Preserve efficient SQL retrieval. |
| Medium | Align the detailed UML with the code | Reviewers may misunderstand customer inheritance, equipment types, time handling, and service/repository responsibilities. This weakens the design submission and can mislead future changes. | Update `docs/uml-design.md` to reflect the sealed customer interface, records, `OffsetDateTime`, actual method signatures, and schedule components; remove obsolete open decisions. |
| Medium | Consolidate duplicate schedule repository queries | Two implementations of the same behavior can diverge and increase maintenance and test effort. No current user-facing failure was established. | Choose one production schedule query path, update callers/tests, and remove redundant methods while preserving all three schedule views. |
| Medium for real deployment | Replace demonstration room inventory with verified facility data | Users could choose rooms based on inaccurate capacities, equipment, or accessibility, resulting in unsuitable reservations. Demonstration data is adequate for a clearly labeled project demo. | Obtain verified inventory for the 20 rooms and equipment catalog, apply it safely, and confirm classroom/search results match it. Do not introduce a fixed room-count limit without a requirement. |
| Low | Add missing purpose-oriented class comments | Missing context makes code harder to understand and partially misses the documentation requirement. This does not change runtime behavior. | Add concise purpose comments to services/repositories that lack them, and explain important transaction/conflict logic without narrating obvious code. |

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

## Scope

Cancellation, rescheduling, recurring bookings, authentication, console customer editing/deletion, and equipment-catalog editing are optional scope extensions. Their absence does not leave a supplied functional requirement unimplemented. Confirm a new requirement before prioritizing them over the work above.

See [requirements](PROJECT_REQUIREMENTS.md), [scenario](PROJECT_SCENARIO.md), and the [README assessment](README.md#implementation-assessment) for supporting context.
