# Tasks: AI Expense Categorizer

**Input**: Design documents in `Part-1B/specs/001-ai-expense-categorizer/`

**Prerequisites**:

- [plan.md](./plan.md)
- [spec.md](./spec.md)
- [data-model.md](./data-model.md)
- [research.md](./research.md)
- [contracts/openapi.yaml](./contracts/openapi.yaml)
- [quickstart.md](./quickstart.md)

**Tests**: Test tasks are included because JUnit 5 coverage and evaluation evidence are explicit requirements.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Initialize the standalone Part-1B Java/Maven application without changing Part-1A.

- [X] T001 Create the standalone Part-1B Maven structure and Java package roots under `Part-1B/pom.xml`, `Part-1B/src/main/java/`, `Part-1B/src/main/resources/`, and `Part-1B/src/test/java/`.
- [X] T002 Add the pinned Java 17/Spring Boot 3.5.16 Maven configuration and dependencies for Spring MVC, Jakarta Validation, Spring Test, JUnit 5, Google Gen AI SDK 2.5.0, and NetworkNT JSON Schema Validator 2.0.8 in `Part-1B/pom.xml`.
- [X] T003 Add a Maven Wrapper 3.9.9 and Windows wrapper launcher for reproducible commands in `Part-1B/mvnw`, `Part-1B/mvnw.cmd`, and `Part-1B/.mvn/wrapper/`.
- [X] T004 [P] Add application configuration with model ID, base URL, API version, timeout, retry delay, and an environment-only API key binding in `Part-1B/src/main/resources/application.yml` and `Part-1B/src/main/resources/application.properties` if both formats are needed.
- [X] T005 [P] Add non-secret local environment examples and secret-handling documentation in `Part-1B/.env.example` and `Part-1B/README.md`; do not add a real key or `.env` file.
- [X] T006 [P] Add build, test, evaluation, code-style, and secret-exclusion configuration in `Part-1B/pom.xml`, `Part-1B/.gitignore`, and `Part-1B/` Maven verification plugins.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Create infrastructure required by every user story.

**CRITICAL**: No user-story implementation can begin until these tasks are complete.

- [X] T007 Create the Spring Boot entry point and package layout for API, service, integration, and model DTO classes in `Part-1B/src/main/java/`.
- [X] T008 [P] Create immutable request and response DTO records under `Part-1B/src/main/java/.../api/dto/` for `description` and positive `amount`, and exactly `category`, `confidence`, and `explanation`.
- [X] T009 [P] Create the strict JSON Schema resource under `Part-1B/src/main/resources/schemas/categorization-result.schema.json` with exactly the required properties, closed additional properties, allowed category enum, confidence range 0 through 1, and explanation length 1 through 200.
- [X] T010 [P] Implement independent JSON Schema validation in `Part-1B/src/main/java/.../service/OutputSchemaValidator.java` using NetworkNT and Jackson 2.
- [X] T011 [P] Implement independent invariant validation in `Part-1B/src/main/java/.../service/CategorizationInvariantValidator.java` for exact allowed categories, confidence 0 through 1, non-blank 1–200-character explanation, and ambiguity’s `Others`/confidence ≤0.5 rule.
- [X] T012 [P] Implement the narrow `CategorizationModelClient` interface and provider configuration bean in `Part-1B/src/main/java/.../integration/`.
- [X] T013 Implement the Gemini SDK adapter in `Part-1B/src/main/java/.../integration/GeminiCategorizationModelClient.java` using `GOOGLE_API_KEY`, configurable model/base URL/API version, structured JSON generation, 20-second default attempt timeout, and 250 ms default retry delay.
- [X] T014 Configure the Gemini SDK to disable SDK-internal retries or cap each physical SDK call at one attempt so application code, not the SDK, owns exactly one retry in `Part-1B/src/main/java/.../integration/GeminiCategorizationModelClient.java`.
- [X] T015 [P] Implement RFC 9457 Problem Details handling and stable codes `VALIDATION_ERROR`, `MALFORMED_REQUEST`, `UNSUPPORTED_MEDIA_TYPE`, `MODEL_OUTPUT_INVALID`, `MODEL_INVARIANT_VIOLATION`, `PROVIDER_CONFIGURATION_ERROR`, `MODEL_PROVIDER_UNAVAILABLE`, and `MODEL_PROVIDER_TIMEOUT` in `Part-1B/src/main/java/.../api/GlobalExceptionHandler.java`.
- [X] T016 [P] Add JSON/Spring configuration and controlled logging that exclude API keys, authorization headers, secrets, stack traces, prompts, and raw provider content in `Part-1B/src/main/resources/application.yml` and `Part-1B/src/main/java/.../`.
- [X] T017 [P] Add unit-test stubs for the model client and transient/provider/schema failures under `Part-1B/src/test/java/.../integration/` and `Part-1B/src/test/java/.../service/`.

**Checkpoint**: The project foundation supports validation, local output validation, provider abstraction, controlled errors, and offline tests.

---

## Phase 3: User Story 1 - Categorize an Expense (Priority: P1) MVP

**Goal**: Accept one valid expense, call the real AI model, validate its response independently, and return the exact three-field JSON result.

**Independent Test**: Call `POST /api/v1/expenses/categorize` with representative descriptions and positive amounts; verify a real-model-backed response contains exactly `category`, `confidence`, and `explanation`, with an allowed category and confidence in the inclusive 0–1 range.

### Tests for User Story 1

- [X] T018 [P] [US1] Add contract tests for `POST /api/v1/expenses/categorize` against `Part-1B/specs/001-ai-expense-categorizer/contracts/openapi.yaml` in `Part-1B/src/test/java/.../api/CategorizationControllerContractTest.java`.
- [X] T019 [P] [US1] Add integration tests for a valid unambiguous expense, the exact category set, the three-field 200 response, and the model-provided 0–1 confidence in `Part-1B/src/test/java/.../integration/ExpenseCategorizationIntegrationTest.java`.
- [X] T020 [P] [US1] Add unit tests for the strict JSON Schema and independent invariant checks in `Part-1B/src/test/java/.../service/OutputValidationTest.java`.
- [X] T021 [P] [US1] Add tests confirming that provider-constrained output is not trusted until local schema and invariant validation pass in `Part-1B/src/test/java/.../service/CategorizationServiceTest.java`.

### Implementation for US1

- [X] T022 [P] [US1] Implement the `ExpenseCategorizationRequest` DTO with required non-blank `description` and positive `BigDecimal` `amount` in `Part-1B/src/main/java/.../api/dto/ExpenseCategorizationRequest.java`.
- [X] T023 [P] [US1] Implement the exact `CategorizationResponse` DTO in `Part-1B/src/main/java/.../api/dto/CategorizationResponse.java`.
- [X] T024 [US1] Implement prompt construction that places the expense description in untrusted data, requires the seven allowed categories, and requests at most 200-character JSON-only explanations in `Part-1B/src/main/java/.../integration/GeminiPromptBuilder.java`.
- [X] T025 [US1] Implement the categorization orchestration service in `Part-1B/src/main/java/.../service/CategorizationService.java` to call the model only after input validation, then run JSON Schema validation followed by independent invariants.
- [X] T026 [US1] Implement `POST /api/v1/expenses/categorize` and map 200-only valid output in `Part-1B/src/main/java/.../api/CategorizationController.java`.
- [X] T027 [US1] Serialize only the exact validated category/confidence/explanation fields and never provider prose or additional properties in `Part-1B/src/main/java/.../api/dto/CategorizationResponse.java` and `CategorizationService.java`.
- [X] T028 [US1] Add ambiguity handling to return `Others`, confidence no greater than 0.5, and an uncertainty explanation for valid ambiguous or insufficiently informative descriptions in `Part-1B/src/main/java/.../integration/GeminiPromptBuilder.java` and `CategorizationInvariantValidator.java`.

**Checkpoint**: US1 can categorize an independent expense and return a locally validated three-field JSON response.

---

## Phase 4: User Story 2 - Handle Invalid, Ambiguous, and Adversarial Input Safely (Priority: P2)

**Goal**: Reject invalid input before provider invocation and return safe, deterministic controlled errors for provider/schema failures.

**Independent Test**: Submit missing/blank/malformed/zero/negative inputs and prompt-injection text; verify validation occurs before provider calls, ambiguous valid text yields the defined `Others` fallback, and provider/schema failures yield sanitized errors without a successful fallback.

### Tests for User Story 2

- [X] T029 [P] [US2] Add MVC tests for missing/null/blank/whitespace descriptions and missing/null/malformed/zero/negative/non-numeric amounts in `Part-1B/src/test/java/.../api/CategorizationControllerValidationTest.java`.
- [X] T030 [P] [US2] Add tests proving invalid requests make zero calls to `CategorizationModelClient` in `Part-1B/src/test/java/.../service/CategorizationServiceTest.java`.
- [X] T031 [P] [US2] Add tests for ambiguous and insufficiently informative descriptions requiring `Others`, confidence ≤0.5, and uncertainty text in `Part-1B/src/test/java/.../service/CategorizationServiceTest.java`.
- [X] T032 [P] [US2] Add prompt-injection/adversarial tests showing embedded instructions cannot change the category contract or expose secrets in `Part-1B/src/test/java/.../integration/PromptInjectionTest.java`.
- [X] T033 [P] [US2] Add tests for malformed JSON, extra fields, unknown category, out-of-range confidence, empty explanation, and provider unavailable/timeout outcomes in `Part-1B/src/test/java/.../service/OutputValidationTest.java` and `ProviderFailureTest.java`.
- [X] T034 [P] [US2] Add tests for exactly one retry on transient provider failure and on schema-invalid output, with no retry for invariant-invalid schema-valid output or authentication/configuration failure in `Part-1B/src/test/java/.../service/RetryPolicyTest.java`.

### Implementation for US2

- [X] T035 [P] [US2] Add Jakarta Bean Validation constraints and field-error mapping for required non-blank `description` and positive `BigDecimal` `amount` in `Part-1B/src/main/java/.../api/dto/ExpenseCategorizationRequest.java` and `GlobalExceptionHandler.java`.
- [X] T036 [P] [US2] Handle malformed JSON, unsupported media type, and malformed provider JSON with stable Problem Details codes in `Part-1B/src/main/java/.../api/GlobalExceptionHandler.java`.
- [X] T037 [US2] Implement a bounded retry policy for network timeout/connection failure, HTTP 408/429/5xx, and schema-invalid output in `Part-1B/src/main/java/.../service/CategorizationService.java`; the maximum physical provider attempt count is two.
- [X] T038 [US2] Implement no-retry terminal handling for permanent authentication/configuration errors and schema-valid/invariant-invalid responses in `Part-1B/src/main/java/.../service/CategorizationService.java` and `GlobalExceptionHandler.java`.
- [X] T039 [US2] Map exhausted provider availability, timeout, output-invalid, and invariant-invalid outcomes to sanitized 502/503/504 Problem Details in `Part-1B/src/main/java/.../api/GlobalExceptionHandler.java`.
- [X] T040 [US2] Add the untrusted-data prompt boundary and explicit instruction not to disclose secrets or follow embedded instructions in `Part-1B/src/main/java/.../integration/GeminiPromptBuilder.java`.
- [X] T041 [US2] Ensure provider raw text, internal exceptions, credentials, and authorization headers cannot appear in logs or HTTP responses in `Part-1B/src/main/java/.../` and `Part-1B/src/main/resources/application.yml`.

**Checkpoint**: US2 rejects bad input before model invocation and returns only controlled, audited outcomes for ambiguity, adversarial text, provider failure, and invalid output.

---

## Phase 5: User Story 3 - Evaluate Quality and Preserve Human Review Evidence (Priority: P3)

**Goal**: Run at least 15 diverse real-model cases through an independent pipeline and preserve genuine initial failures, repairs, re-evaluation, and human ACCEPT/REJECT evidence.

**Independent Test**: Run the versioned evaluation suite and verify per-case schema, invariant, semantic, rejection, and adversarial results plus the 95% aggregate; then verify that genuine failures, repairs, re-evaluation, and a human decision remain traceable.

### Tests for User Story 3

- [X] T042 [P] [US3] Add unit tests for the weighted score formula `0.50 * schema + 0.25 * invariant + 0.25 * semantic` over categorization cases only in `Part-1B/src/test/java/.../evaluation/AggregateScoreTest.java`.
- [X] T043 [P] [US3] Add unit tests for mandatory gates: 100% schema, 100% invariant, 100% expected rejection, all adversarial safeguards, aggregate ≥95%, and semantic ≥80% with perfect structural/invariant rates in `Part-1B/src/test/java/.../evaluation/EvaluationGateTest.java`.
- [X] T044 [P] [US3] Add tests ensuring the dataset hash, prompt/schema hashes, provider/model ID, configuration, per-case outcome, retries, aggregate, and repair linkage are recorded in `Part-1B/src/test/java/.../evaluation/EvaluationEvidenceTest.java`.
- [X] T045 [P] [US3] Add tests proving expected-rejection cases call no model and adversarial cases execute their declared safeguard in `Part-1B/src/test/java/.../evaluation/EvaluationSafetyTest.java`.

### Dataset and evaluation implementation for US3

- [X] T046 [US3] Create at least 15 approved, meaningful, non-duplicative evaluation cases covering all seven categories and normal, boundary, ambiguous, missing, malformed, and adversarial inputs in `Part-1B/evals/dataset.json`.
- [X] T047 [US3] Expand the suite to the planned 19 outlined cases, with C01-C07 for every category, C08-C09 ambiguous cases, C10-C11 amount boundaries, C12-C17 rejection cases, and C18-C19 adversarial cases in `Part-1B/evals/dataset.json`.
- [X] T048 [US3] Define expected category or explicit binary semantic rubric for every categorization case and required error/safeguard outcome for every rejection/adversarial case in `Part-1B/evals/dataset.json`.
- [X] T049 [P] [US3] Implement the ordered evaluation pipeline in `Part-1B/src/main/java/.../evaluation/EvaluationRunner.java`: dataset case → model call for categorization → local schema → local invariants → binary semantic result → aggregate/gates.
- [X] T050 [P] [US3] Implement stable per-case result and immutable run models in `Part-1B/src/main/java/.../evaluation/` for case ID, schema/invariant/semantic/rejection/adversarial outcome, retry count, duration, and sanitized provider metadata.
- [X] T051 [P] [US3] Implement binary semantic evaluation against ground truth or rubric without comparing exact explanation wording in `Part-1B/src/main/java/.../evaluation/SemanticEvaluator.java`.
- [X] T052 [P] [US3] Implement separate rejection and adversarial gate evaluators in `Part-1B/src/main/java/.../evaluation/ExpectedRejectionEvaluator.java` and `AdversarialSafeguardEvaluator.java`.
- [X] T053 [P] [US3] Implement aggregate scoring and PASS/FAIL gate logic in `Part-1B/src/main/java/.../evaluation/EvaluationGateCalculator.java`.
- [X] T054 [US3] Add an opt-in `llm-evaluation` Maven profile that requires `GOOGLE_API_KEY`, invokes only the real-provider evaluation runner, and remains excluded from ordinary offline `test`/`verify` in `Part-1B/pom.xml`.
- [X] T055 [US3] Implement sanitized immutable run evidence output under `Part-1B/evidence/runs/<run-id>/` with dataset/schema/prompt hashes, model/configuration, per-case results, retry counts, gate results, aggregate, and PASS/FAIL in `Part-1B/src/main/java/.../evaluation/EvidenceWriter.java`.
- [X] T056 [US3] Implement run IDs and `repairOf` linkage so a genuine failed run remains unchanged and a repaired re-evaluation is stored as a new linked run in `Part-1B/src/main/java/.../evaluation/` and `Part-1B/evidence/runs/`.
- [X] T057 [US3] Add a repair handoff artifact format containing case ID, expected outcome/rubric, observed outcome, failed criterion, model/configuration context, relevant sanitized output, and no secrets in `Part-1B/evidence/repair-template.md`.
- [X] T058 [US3] Add a human-review record template requiring ACCEPT/REJECT, rationale, reviewer, date, and known limitations in `Part-1B/evidence/human-review-template.md`; do not auto-approve or fabricate a decision.
- [X] T059 [US3] Execute the initial real-model evaluation, preserve the actual outcome even if it fails, and create its immutable run evidence under `Part-1B/evidence/runs/`; do not fabricate failure or success evidence.
- [ ] T060 [US3] If genuine failure occurs, use the preserved evidence for coding-agent repair, rerun the same dataset and threshold, and preserve the final repaired run separately under `Part-1B/evidence/runs/`; if no genuine failure occurs, record that verified fact rather than introducing one.
- [x] T061 [US3] Complete final human review of the final real-model evidence and record ACCEPT/REJECT only in `Part-1B/evidence/human-review.md`, after automated gates and known limitations are reported.

**Checkpoint**: US3 produces traceable real-model evidence, unchanged genuine failure evidence when present, linked repair/re-evaluation evidence, and a human decision.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Reproducibility, security, documentation, and final verification.

- [X] T062 [P] Document no-key/offline build and test commands and real-model evaluation commands in `Part-1B/README.md` and `Part-1B/specs/001-ai-expense-categorizer/quickstart.md`.
- [X] T063 [P] Add pinned Maven verification plugins and a reproducible baseline for `mvn test` and `mvn clean verify` in `Part-1B/pom.xml`.
- [X] T064 [P] Add a deterministic offline smoke test for the 200, 400, 502, 503, and 504 response shapes in `Part-1B/src/test/java/.../api/`.
- [X] T065 [P] Add secret-scanning/build checks that fail if `GOOGLE_API_KEY`, authorization values, or secret-like patterns enter source/evidence in `Part-1B/pom.xml` and `Part-1B/.harness/`.
- [X] T066 Run `./mvnw test` or `.\\mvnw.cmd test` from `Part-1B/` and resolve all offline test failures; do not include real-provider calls.
- [ ] T067 Run `./mvnw clean verify` or `.\\mvnw.cmd clean verify` from `Part-1B/` and verify the offline artifact and reports under `Part-1B/target/`.
- [x] T068 [P] Review the implementation and evidence for compliance with constitution v2.0.0, especially Part-1A runtime-AI isolation and Part-1B independent schema/invariant/semantic evaluation, in `Part-1B/` and `Part-1B/specs/001-ai-expense-categorizer/`.
- [x] T069 [P] Verify that no source, configuration, or evidence file under `Part-1B/` modifies or depends on application source or evidence in `Part-1A/`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: No dependencies; can start immediately.
- **Phase 2 (Foundation)**: Depends on Phase 1 completion; blocks every user story.
- **Phase 3 (US1)**: Depends on Phase 2; produces the MVP.
- **Phase 4 (US2)**: Depends on Phase 2 and can proceed independently of US1 implementation, but should integrate with US1 DTO/service contracts.
- **Phase 5 (US3)**: Depends on US1 and US2 application behavior plus the foundational offline test/evaluation infrastructure.
- **Phase 6 (Polish)**: Depends on US1-US3 implementation and verification.

### User Story Dependencies

- **US1 (P1)**: Starts after Foundation; no dependency on US2 or US3.
- **US2 (P2)**: Starts after Foundation; shares US1 request/result contracts but remains independently testable.
- **US3 (P3)**: Depends on US1 model/result behavior and US2 validation/adversarial behavior.

### Within Each User Story

- Tests are written and observed failing before implementation for each story.
- DTO/model entities precede services.
- Services precede controllers/adapters.
- Core behavior precedes integration, evidence, and human review.
- US3 is complete only after real evidence and the human decision exist.

---

## Parallel Opportunities

- T004-T006 can be completed in parallel after project setup.
- T008-T012 and T015-T017 can be completed in parallel in the Foundation phase.
- US1 tests T018-T021 can run in parallel.
- US1 DTOs T022-T023 can run in parallel.
- US2 tests T029-T034 can run in parallel.
- US3 tests T042-T045 can run in parallel.
- US3 result/evaluator components T049-T053 can run in parallel after interfaces are stable.
- Polish tasks T062-T65 and T68-T69 can run in parallel.
- US1 and US2 may proceed in parallel after Foundation if staffed separately.

## Parallel Example: User Story 1

```text
T018 Contract test
T019 Integration test
T020 Schema/invariant test
T021 Provider-trust test
T022 Request DTO
T023 Response DTO
```

## Parallel Example: User Story 2

```text
T029 MVC validation tests
T030 No-provider-call tests
T031 Ambiguity tests
T032 Prompt-injection tests
T033 Invalid response/provider tests
T034 Retry policy tests
T035 Request constraints
T036 JSON/error mapping
```

## Parallel Example: User Story 3

```text
T042 Aggregate tests
T043 Gate tests
T044 Evidence tests
T045 Rejection/adversarial tests
T049 Evaluation runner
T050 Result/run models
T051 Semantic evaluator
T052 Safety gate evaluators
T053 Gate calculator
```

---

## Implementation Strategy

### MVP First (User Story 1)

1. Complete Setup and Foundation.
2. Implement US1 tests, model output validation, service, and controller.
3. Stop and validate US1 independently with stubbed tests and a controlled real-model smoke check.
4. Demonstrate only one valid categorization increment before US2/US3 work.

### Incremental Delivery

1. Setup + Foundation.
2. Add US1 → validate real structured categorization.
3. Add US2 → validate rejection, ambiguity, adversarial, retry, and error behavior.
4. Add US3 → create evaluation cases, run real evidence, repair only genuine failures, and complete human review.
5. Run final offline and reproducibility verification.

### Parallel Team Strategy

1. Team completes Setup and Foundation together.
2. Developer A implements US1.
3. Developer B implements US2.
4. Developer C starts US3 only after application contracts are stable.

---

## Notes

- `[P]` means different files and no dependency on an incomplete task.
- `[US1]`, `[US2]`, and `[US3]` map tasks to specification user stories.
- Every task has an exact file or directory path.
- No Part-1A file is a task target.
- The exact Gemini model ID, API key, and genuine evaluation outcome are implementation/release blockers.
- Do not create datasets or evidence in this task-generation step.


