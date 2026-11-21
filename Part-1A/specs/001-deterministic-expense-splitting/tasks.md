---

description: "Actionable implementation tasks for the Deterministic Expense Splitter"
---

# Tasks: Deterministic Expense Splitter

**Input**: Design documents from `Part-1A/specs/001-deterministic-expense-splitting/`

**Path convention**: Task file paths are relative to the repository root; the Maven project,
source code, and tests are under `Part-1A/`.

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, and `contracts/`

**Tests**: Included because the specification and request require deterministic unit and REST API coverage.

**Organization**: Tasks are grouped by the three prioritized user stories in `spec.md`.

## Phase 1: Setup

**Purpose**: Initialize the single-module Java 17 and Spring Boot Maven project.

- [X] T001 [P] Configure `Part-1A/pom.xml` with Spring Boot parent `3.5.16`, Java 17 compiler `release`, Spring Boot Web, Spring Boot Validation, and test-scoped Spring Boot Test dependencies; do not add database, frontend, authentication, or AI dependencies.
- [X] T002 [P] Generate `Part-1A/mvnw`, `Part-1A/mvnw.cmd`, and `Part-1A/.mvn/wrapper/maven-wrapper.properties` (plus any wrapper JAR required by the selected wrapper type) and pin the Maven distribution to `3.9.9` for reproducible builds.
- [X] T003 [P] Create the Spring Boot application entry point in `Part-1A/src/main/java/com/example/expensesplitter/ExpenseSplitterApplication.java` under the plan's root package.

**Checkpoint**: The project starts as a Java 17 Spring Boot application and its Maven Wrapper is pinned.

## Phase 2: Foundational DTOs

**Purpose**: Define shared request and response shapes required by all user stories.

- [X] T004 [P] Create `EqualSplitRequest` and its participant input type in `Part-1A/src/main/java/com/example/expensesplitter/dto/EqualSplitRequest.java`; represent `amount` as numeric `BigDecimal` with “Greater than zero; interpreted as INR”, `participants` with “At least one entry; order is significant for deterministic tie-breaking”, and `participantId` with “Nonblank”. Enforce amount scale and cross-participant uniqueness in the service.
- [X] T005 [P] Create `PercentageSplitRequest` and its participant input type in `Part-1A/src/main/java/com/example/expensesplitter/dto/PercentageSplitRequest.java`; represent numeric `amount` as `BigDecimal` with “Greater than zero; interpreted as INR”, `participants` with “At least one entry; order is significant for deterministic tie-breaking”, `participantId` with “Nonblank”, and `percentage` with “Present only for percentage splitting; between 0 and 100 inclusive”; allow fractional percentage values, enforce amount scale and cross-participant uniqueness in the service, and preserve the invariant that “the percentages across all participants MUST total exactly 100”.
- [X] T006 [P] Create `SplitResponse` and `SplitShareResponse` in `Part-1A/src/main/java/com/example/expensesplitter/dto/SplitResponse.java` and `Part-1A/src/main/java/com/example/expensesplitter/dto/SplitShareResponse.java`; include the “Original submitted expense”, `method` limited to “`equal` or `percentage`, determined by operation”, “Exactly one entry per participant”, “Nonnegative and rounded to two fractional digits”, and “Sum of all shares; equal to `amount` exactly”.

**Checkpoint**: Both request DTOs and the shared response DTOs match the data model and API contract.

## Phase 3: User Story 1 - Split an Expense Equally (Priority: P1) - MVP

**Goal**: Return deterministic, exact-total equal shares through `POST /api/split/equal`.

**Independent Test**: Submit equal-split requests for ₹900 / 3 and ₹100 / 3; verify the exact expected shares, two fractional digits, participant order, and a sum equal to the original amount.

### Tests for User Story 1

- [X] T007 [P] [US1] Add service tests in `Part-1A/src/test/java/com/example/expensesplitter/service/ExpenseSplitServiceTest.java` for ₹900 / 3, ₹100 / 3, one participant, and a one-paise amount split among multiple participants; assert all shares are nonnegative, have scale two, sum exactly to the request amount, and repeat deterministically (FR-004, FR-007, FR-011; AC-001, AC-002, AC-007, AC-008).
- [X] T008 [P] [US1] Add an MVC contract test in `Part-1A/src/test/java/com/example/expensesplitter/controller/ExpenseSplitControllerTest.java` for `POST /api/split/equal`; assert HTTP 200, the JSON response fields from `Part-1A/specs/001-deterministic-expense-splitting/contracts/expense-split.yaml`, one response share per participant, request-order output, and exactly two fractional digits in the raw JSON amount/share/total tokens, separately from parsed numeric assertions (FR-008; AC-001, AC-002, AC-007).

### Implementation for User Story 1

- [X] T009 [US1] Implement equal allocation in `Part-1A/src/main/java/com/example/expensesplitter/service/ExpenseSplitService.java` using `BigDecimal` only: divide at scale two with `RoundingMode.DOWN`, calculate the remaining amount as `BigDecimal`, and add one paise to participants in request order until the total is exact (FR-004, FR-007, FR-011).
- [X] T010 [US1] Implement `POST /api/split/equal` in `Part-1A/src/main/java/com/example/expensesplitter/controller/ExpenseSplitController.java`; bind the equal request DTO, delegate to the service, and return the contract's JSON response with the original amount, `equal` method, participant shares, and exact total (FR-001, FR-008; AC-001, AC-002).

**Checkpoint**: The equal endpoint passes its unit and HTTP contract tests independently.

## Phase 4: User Story 2 - Split an Expense by Percentages (Priority: P2)

**Goal**: Return deterministic, exact-total percentage shares through `POST /api/split/percentage`.

**Independent Test**: Submit a 60% / 40% request and a fractional-remainder request; verify proportional shares, deterministic ties, and rejection of a 90% total with a JSON validation problem.

### Tests for User Story 2

- [X] T011 [P] [US2] Add percentage-split service tests in `Part-1A/src/test/java/com/example/expensesplitter/service/ExpenseSplitServiceTest.java` for ₹1,000 at 60% / 40%, a valid 0% participant, and ₹0.02 at 33.33% / 33.33% / 33.34%; assert largest-remainder allocation, request-order tie-breaking, scale two, nonnegative shares, exact totals, and repeatability (FR-005, FR-006, FR-007, FR-011; AC-003, AC-007, AC-008).
- [X] T012 [P] [US2] Add MVC contract tests in `Part-1A/src/test/java/com/example/expensesplitter/controller/ExpenseSplitControllerTest.java` for `POST /api/split/percentage`, including the ₹1,000 60% / 40% success case and a 50% / 40% rejection whose HTTP 400 Problem Details body includes `INVALID_PERCENTAGES`, `detail`, and `field`; assert exactly two fractional digits in raw JSON amount/share/total tokens separately from parsed numeric assertions (FR-005, FR-008, FR-010; AC-003, AC-004, AC-007, AC-009).

### Implementation for User Story 2

- [X] T013 [US2] Add `ExpenseSplitValidationException.java` and extend `GlobalExceptionHandler.java` under `Part-1A/src/main/java/com/example/expensesplitter/exception/` so invalid request data such as a percentage-total failure maps to HTTP 400 Problem Details with a stable error `code`, readable `detail`, and `field` when known; leave unknown-path 404 and unsupported-method 405 handling to normal routing (FR-010; AC-004, AC-009).
- [X] T014 [US2] Implement percentage allocation in `Part-1A/src/main/java/com/example/expensesplitter/service/ExpenseSplitService.java`; require one percentage per participant, each between 0 and 100 inclusive, and an exact total of 100; calculate quotas with `BigDecimal`, round down to two fractional digits, and distribute remaining paise by descending fractional remainder with ties in request order (FR-005, FR-006, FR-007; AC-003, AC-004, AC-007).
- [X] T015 [US2] Add `POST /api/split/percentage` to `Part-1A/src/main/java/com/example/expensesplitter/controller/ExpenseSplitController.java`; bind the percentage request DTO, delegate to the service, and return the contract's percentage response fields (FR-001, FR-008; AC-003).

**Checkpoint**: Both split methods work, and invalid percentage totals return a meaningful JSON error.

## Phase 5: User Story 3 - Understand and Correct Invalid Requests (Priority: P3)

**Goal**: Reject invalid amounts, participants, percentages, and malformed JSON with safe, field-specific errors.

**Independent Test**: Submit each invalid input class through both applicable routes and verify HTTP 400 Problem Details with a stable code, clear detail, and relevant field when known.

### Tests for User Story 3

- [X] T016 [P] [US3] Add service validation tests in `Part-1A/src/test/java/com/example/expensesplitter/service/ExpenseSplitServiceTest.java` for zero, negative, and over-precision amounts; assert numeric `1.23` is accepted and `1.230` is rejected; test exact duplicate IDs as invalid and case-only IDs as distinct; also cover missing percentages, negative or above-100 percentages, and totals just below or above 100% (FR-002, FR-003, FR-005, FR-009; AC-004, AC-005, AC-006).
- [X] T017 [P] [US3] Add HTTP tests in `Part-1A/src/test/java/com/example/expensesplitter/controller/ExpenseSplitControllerTest.java` for empty participant lists, blank/duplicate identifiers, `1.23` accepted versus `1.230` rejected on both split routes, invalid percentages, malformed JSON, an unknown path returning 404, and an unsupported method returning 405. Test missing request-level `amount` and `participants` on both routes, missing participant `participantId` on both routes, and missing participant `percentage` on the percentage route; each missing-required-field case must return HTTP 400 with `application/problem+json`, a stable `code`, safe `detail`, and the relevant `field` when known. Routing errors must not be mapped to 400 (FR-002, FR-003, FR-009, FR-010; AC-004, AC-005, AC-006, AC-009).

### Implementation for User Story 3

- [X] T018 [P] [US3] Add field-level Jakarta Bean Validation constraints to `Part-1A/src/main/java/com/example/expensesplitter/dto/EqualSplitRequest.java` and `Part-1A/src/main/java/com/example/expensesplitter/dto/PercentageSplitRequest.java`: required `amount` and `participants` must be non-null; amount is “Greater than zero”; participants have “At least one entry”; participant IDs are “Nonblank”; and required percentages are non-null and “between 0 and 100 inclusive”. Cascade validation to participant inputs and apply `@Valid` to request bodies in `Part-1A/src/main/java/com/example/expensesplitter/controller/ExpenseSplitController.java` (FR-002, FR-003, FR-005).
- [X] T019 [P] [US3] Enforce service-owned constraints in `Part-1A/src/main/java/com/example/expensesplitter/service/ExpenseSplitService.java`: reject amounts with more than two fractional digits and reject participant identifiers that are not unique when compared exactly and case-sensitively; allow IDs differing only by case (FR-002, FR-003, FR-009; AC-005, AC-006).
- [X] T020 [P] [US3] Extend `Part-1A/src/main/java/com/example/expensesplitter/exception/GlobalExceptionHandler.java` to map Bean Validation and malformed-JSON exceptions to HTTP 400 Problem Details with stable codes, human-readable `detail`, and the relevant field when known; do not expose internal exception text or remap unknown paths/unsupported methods from 404/405 (FR-010; AC-009).

**Checkpoint**: All specified invalid inputs fail consistently without changing valid split behavior.

## Phase 6: Polish and Automated Harness Readiness

**Purpose**: Verify shared monetary invariants and provide reproducible build and harness instructions.

- [X] T021 [P] Add table-driven rounding invariant tests in `Part-1A/src/test/java/com/example/expensesplitter/service/ExpenseSplitRoundingInvariantTest.java` across equal and percentage inputs; assert every result has nonnegative two-decimal shares whose sum exactly equals the original amount, including remainder ties and zero-value shares (FR-004, FR-006, FR-007, FR-011; AC-007, AC-008).
- [X] T022 [P] Add an automated-harness section to `Part-1A/README.md` documenting Java 17, the pinned Maven Wrapper, `.\mvnw.cmd test`, `.\mvnw.cmd clean verify`, `mvn test`, and `mvn clean verify`, with expected success/failure behavior and no external-service prerequisites.
- [X] T023 Run `mvn test`, `mvn clean verify`, `.\mvnw.cmd test`, and `.\mvnw.cmd clean verify` from `Part-1A/` using `Part-1A/pom.xml`; resolve failures and confirm the test process returns a failing exit status when verification fails.

## Dependencies and Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies; T001-T003 touch separate files and can start in parallel.
- **Foundational DTOs (Phase 2)**: Depends on Setup; T004-T006 touch separate files and can run in parallel.
- **User Story 1 (Phase 3)**: Depends on the application and DTO foundation; tests precede equal-split implementation.
- **User Story 2 (Phase 4)**: Follows User Story 1 because both stories extend the plan's shared service, controller, and test files. The split rules are distinct, but these file-level edits are sequenced to avoid conflicts.
- **User Story 3 (Phase 5)**: Follows User Story 2 because validation extends the request DTOs, service, and shared exception handler used by both routes.
- **Polish and Harness (Phase 6)**: Depends on all three user stories.

### User Story Completion Order

1. **US1 (P1)**: Equal split is the MVP; depends on Setup and Foundational DTOs.
2. **US2 (P2)**: Percentage split; follows US1's shared service/controller increments.
3. **US3 (P3)**: Comprehensive invalid-input handling; follows both request flows.

### Parallel Opportunities

- Setup: T001, T002, and T003 can run concurrently.
- Foundational DTOs: T004, T005, and T006 can run concurrently.
- US1: T007 and T008 can run concurrently because they use separate test files.
- US2: T011 and T012 can run concurrently because they use separate test files.
- US3: T016 and T017 can run concurrently; after both tests are written, T018, T019, and T020 can run concurrently because they modify separate production files.
- Polish: T021 and T022 can run concurrently; T023 runs after both.

## Parallel Execution Examples

### User Story 1

Start T007 (service arithmetic tests in `ExpenseSplitServiceTest.java`) and T008 (HTTP contract tests in `ExpenseSplitControllerTest.java`) together. Implement T009 and T010 only after both tests are in place.

### User Story 2

Start T011 (percentage algorithm tests in `ExpenseSplitServiceTest.java`) and T012 (percentage HTTP tests in `ExpenseSplitControllerTest.java`) together. Then complete T013, T014, and T015 in dependency order.

### User Story 3

Start T016 (service validation tests in `ExpenseSplitServiceTest.java`) and T017 (HTTP validation tests in `ExpenseSplitControllerTest.java`) together. After both test tasks, T018, T019, and T020 may proceed in parallel.

## Implementation Strategy

### MVP First

1. Complete Setup and Foundational DTO tasks.
2. Complete User Story 1 and run its service and HTTP tests.
3. Stop and demonstrate equal splits, including ₹100 / 3 and exact-total allocation.

### Incremental Delivery

1. Add User Story 2 and verify percentage totals, largest-remainder rounding, and 90% rejection.
2. Add User Story 3 and verify all invalid-input error responses.
3. Run the cross-story rounding invariant tests, then both Maven verification commands.

## Notes

- Every task uses the required checkbox, sequential ID, optional `[P]`, story label only within user-story phases, and an explicit file path.
- `[P]` is used only for tasks that can modify distinct files without waiting on one another.
- All monetary and percentage calculations MUST use `BigDecimal`; floating-point types MUST NOT be used.
- Do not begin feature implementation until the specification and task plan are approved.
