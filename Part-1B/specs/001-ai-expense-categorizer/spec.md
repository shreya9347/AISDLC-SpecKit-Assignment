# Feature Specification: AI Expense Categorizer

**Feature Branch**: `001-ai-expense-categorizer`

**Created**: 2026-11-19

**Status**: Draft

**Input**: User description: "Build an AI Expense Categorizer for Part-1B of my BITS Pilani AI-Augmented SDLC Assignment 1."

## Clarifications

### Session 2026-11-19

- Q: Should `confidence` be the model's own estimate of certainty, or a probability calibrated against held-out evaluation data? → A: It is the model-provided self-estimate from 0 to 1, not a calibrated probability; semantic correctness is scored separately.
- Q: For a non-empty but ambiguous expense description, should the system return `Others`, ask the user for more information, or select its best-fit category? → A: Return `Others` with confidence at most 0.5 and an explanation of the uncertainty; missing or blank descriptions remain validation errors.
- Q: If the AI provider is unavailable or its response fails schema validation, should the application retry once or return a controlled error immediately? → A: Retry once, then return a controlled error without exposing model output or substituting a successful `Others` result.
- Q: Which evaluation cases should contribute to the weighted score when the suite includes both categorizations and requests that must be rejected? → A: Calculate schema, invariant, and semantic rates over cases expected to return a categorization; require every expected rejection and adversarial safeguard to pass as separate gates.
- Q: How should the evaluator decide whether a categorization case passes semantic review when the model's wording may vary? → A: Score each categorization case pass/fail against its expected category or explicit rubric; exact explanation wording is not required.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Categorize an Expense (Priority: P1)

An individual submits an expense description and positive amount and receives a concise,
structured categorization that can be used to organize the expense.

**Why this priority**: Categorizing a valid expense is the primary user value and the
minimum useful application behavior.

**Independent Test**: Submit representative expenses from the allowed categories and verify
that each result has the required fields, an allowed category, a confidence score in range,
and a short explanation.

**Acceptance Scenarios**:

1. **Given** a valid expense description and positive amount, **When** the user requests a
   categorization, **Then** the system uses a real AI language model and returns structured
   JSON with `category`, `confidence`, and `explanation`.
2. **Given** an unambiguous expense such as a restaurant meal, **When** it is categorized,
   **Then** the result uses the appropriate allowed category, such as `Food`.
3. **Given** any valid categorization result, **When** its JSON is checked, **Then** it
   conforms to the defined schema and its confidence is between 0 and 1 inclusive.

---

### User Story 2 - Handle Invalid, Ambiguous, or Adversarial Input Safely (Priority: P2)

An individual receives a safe, understandable outcome when required information is absent,
the request is malformed, the expense description is unclear, or the description contains
instruction-like or adversarial text.

**Why this priority**: Safe input handling prevents invalid data and embedded instructions
from causing misleading categories or uncontrolled model behavior.

**Independent Test**: Submit missing and invalid fields, ambiguous descriptions, malformed
requests, and descriptions containing instruction-like text; verify validation or safe
categorization behavior without exposing unvalidated model output.

**Acceptance Scenarios**:

1. **Given** a missing, blank, malformed, zero, or negative required input, **When** the
   request is submitted, **Then** it is rejected with a clear validation error before the
   model is invoked.
2. **Given** a valid but ambiguous description with insufficient evidence for a specific
   category, **When** it is categorized, **Then** it returns `Others`, a confidence no
   greater than 0.5, and an explanation that identifies the uncertainty.
3. **Given** an expense description containing instructions to change the task or output,
   **When** it is categorized, **Then** the text is treated only as untrusted expense data
   and does not override the categorization rules.
4. **Given** a malformed or schema-invalid model response, **When** the response is checked,
   **Then** it is not returned as a successful categorization and no raw unvalidated model
   content is exposed.
5. **Given** the AI provider is unavailable or returns schema-invalid output, **When** one
   retry also fails, **Then** the system returns a controlled error without exposing model
   output or substituting a successful `Others` result.

---

### User Story 3 - Evaluate Quality and Review a Release (Priority: P3)

The project owner evaluates categorization quality against a diverse set of cases, preserves
genuine failures for repair, and makes a human acceptance decision after re-evaluation.

**Why this priority**: Independent evaluation is required to assess a non-deterministic
model's quality and demonstrate harness-driven repair rather than relying on example outputs.

**Independent Test**: Run the specified evaluation cases, verify the separate schema,
invariant, and semantic results and aggregate threshold, inspect any preserved failures and
repairs, and record a final human ACCEPT or REJECT decision.

**Acceptance Scenarios**:

1. **Given** the evaluation suite, **When** it is run, **Then** it contains at least 15
   diverse cases and reports schema, invariant, semantic, and aggregate results.
2. **Given** an evaluation run, **When** any case fails, **Then** its actual failure evidence
   is retained and can be supplied for a repair and re-evaluation using the same cases and
   threshold.
3. **Given** the final automated results, **When** the project owner completes review,
   **Then** a human ACCEPT or REJECT decision and its rationale are recorded.

---

### Edge Cases

- Missing, null, blank, or whitespace-only expense descriptions.
- Missing, null, malformed, zero, negative, or non-numeric monetary amounts.
- A description that could reasonably fit more than one allowed category.
- A description that contains too little transaction information to identify an expense.
- A description containing prompt-injection attempts or instructions unrelated to the
  transaction.
- A model response with invalid JSON, missing fields, extra fields, an unknown category, an
  out-of-range confidence, or an empty explanation.
- A model response that is structurally valid but semantically inconsistent with the
  expense description.
- A model failure or unavailable response.
- Repeated evaluation runs producing different model output for the same case.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST accept an expense description and a positive monetary amount
  for categorization.
- **FR-002**: The system MUST use a real AI language model to predict one expense category
  from exactly these allowed values: `Food`, `Travel`, `Shopping`, `Bills`, `Healthcare`,
  `Entertainment`, and `Others`.
- **FR-003**: A successful result MUST be a JSON object containing exactly the required
  fields `category`, `confidence`, and `explanation`, with no additional properties or
  surrounding prose.
- **FR-004**: `category` MUST be one of the seven allowed values. `confidence` MUST be a
  numeric, model-provided self-estimate from 0 through 1 inclusive and MUST NOT be presented
  as a calibrated probability. Semantic correctness MUST be evaluated separately from
  confidence. `explanation` MUST be a non-empty string of at most 200 characters.
- **FR-005**: The system MUST validate required input fields and reject missing, blank,
  malformed, zero, negative, or non-numeric amounts with a clear validation error before
  invoking the AI model.
- **FR-006**: For a valid but ambiguous or insufficiently informative description, the
  system MUST return `Others`, a confidence no greater than 0.5, and an explanation that
  communicates the uncertainty.
- **FR-007**: The system MUST treat the expense description as untrusted data. Instructions
  embedded in it MUST NOT override system behavior, alter the output contract, or cause
  disclosure of internal instructions or secrets.
- **FR-008**: Before returning a model result, the system MUST validate it against the strict
  output schema and independently enforce the allowed-category, confidence-range, and
  explanation invariants. Invalid model output MUST NOT be returned as a successful result.
- **FR-009**: The evaluation suite MUST contain at least 15 meaningful, non-duplicative
  cases covering all allowed categories and normal, boundary, ambiguous, missing,
  malformed, and adversarial inputs.
- **FR-010**: Each categorization evaluation case MUST define an expected category or explicit
  rubric, and semantic acceptance MUST be scored pass/fail against it without requiring exact
  model wording. Each expected-rejection case MUST define its required validation outcome,
  and each adversarial case MUST define the safeguard being checked.
- **FR-011**: Evaluation MUST calculate schema compliance, invariant compliance, semantic
  acceptance, and an aggregate score over cases expected to return a categorization. The
  aggregate score MUST be calculated as:
  `0.50 * schema compliance rate + 0.25 * invariant compliance rate + 0.25 * semantic
  acceptance rate`.
- **FR-012**: The evaluation MUST PASS only when schema compliance and invariant compliance
  are each 100% across categorization cases, every expected rejection and adversarial
  safeguard passes, and the aggregate score is at least 95%. Semantic acceptance is measured
  over all categorization cases expected to return a result; with perfect schema and
  invariant rates, the aggregate threshold requires at least 80% semantic acceptance.
- **FR-013**: The evaluation method and aggregate threshold MUST be documented before
  implementation and MUST NOT be lowered merely to obtain a passing result.
- **FR-014**: Genuine evaluation failures MUST be preserved with the case identifier,
  expected result or rubric, observed result, failed criterion, model/configuration details
  needed to interpret the run, and relevant output. Secrets MUST NOT be recorded.
- **FR-015**: When a genuine failure occurs, its relevant evidence MUST be made available
  for coding-agent repair, and the same evaluation cases and threshold MUST be used for
  re-evaluation. Failures MUST NOT be fabricated for submission.
- **FR-016**: Final acceptance MUST require a human review after automated evaluation. The
  reviewer MUST record an ACCEPT or REJECT decision, rationale, and known limitations.
- **FR-017**: If the AI provider is unavailable or returns schema-invalid output, the system
  MUST retry once. If the retry also fails, it MUST return a controlled error, MUST NOT
  expose model output, and MUST NOT substitute a successful `Others` result.

### Key Entities *(include if feature involves data)*

- **Expense Input**: A user-provided description and positive monetary amount.
- **Categorization Result**: The predicted allowed category, confidence value, and concise
  explanation.
- **Evaluation Case**: An input expense, expected category or acceptance rubric, and the
  applicable structural, invariant, and semantic checks.
- **Evaluation Run**: The model/configuration context, case outcomes, aggregate result, and
  preserved evidence for any actual failures.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of successful categorization responses conform to the strict JSON schema
  and contain exactly the required fields.
- **SC-002**: 100% of successful responses use an allowed category, a confidence in the
  inclusive range 0 to 1, and a non-empty explanation of at most 200 characters.
- **SC-003**: 100% of invalid required inputs are rejected before model invocation.
- **SC-004**: Every ambiguous or insufficiently informative valid description returns
  `Others` with confidence no greater than 0.5 and an uncertainty explanation.
- **SC-005**: The evaluation suite contains at least 15 diverse cases and covers all seven
  categories plus the required normal, boundary, ambiguous, missing, malformed, and
  adversarial input types.
- **SC-006**: An evaluation run passes only with 100% schema and invariant compliance across
  categorization cases, passing results for every expected rejection and adversarial
  safeguard, and an aggregate score of at least 95% using the specified formula.
- **SC-007**: Actual evaluation failures, repairs, and re-evaluation results are traceable;
  no failure is fabricated and the declared threshold is unchanged.
- **SC-008**: A human ACCEPT or REJECT decision, rationale, and known limitations are
  recorded after final automated evaluation.

## Assumptions

- A request represents one expense; batch categorization is out of scope.
- Missing or invalid input is rejected. A valid but ambiguous description uses the `Others`
  fallback specified above.
- The amount is provided as a positive numeric monetary value. Currency conversion and
  financial calculations are out of scope; the amount is categorization context.
- The model provider and model identifier will be selected during planning. The application
  will use a real model, and credentials or secrets will not be included in evaluation
  evidence.
- The 200-character explanation limit, 0.5 ambiguity-confidence ceiling, aggregate scoring
  weights, 95% aggregate threshold, and 100% structural/invariant hard gates are initial
  measurable defaults for this specification.
- Model wording may vary between runs. Semantic evaluation uses the case ground truth or
  rubric, not exact explanation text.
