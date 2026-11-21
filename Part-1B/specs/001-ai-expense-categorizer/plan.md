# Implementation Plan: AI Expense Categorizer

**Branch**: `001-ai-expense-categorizer` | **Date**: 2026-11-19 | **Spec**: [spec.md](./spec.md)

**Input**: Approved feature specification in this directory.

## Summary

Build a stateless Java 17 / Spring Boot REST API that sends an expense description and
positive amount to the Google Gemini Developer API through its official Java SDK. The
application will validate requests, ask the model for only the specified JSON result,
validate that result independently with JSON Schema and application invariants, then return
it. A provider-neutral, versioned evaluation suite will exercise real model calls and enforce
the approved 95% aggregate threshold, 100% schema and invariant gates, expected-rejection
gates, and adversarial safeguards.

## Technical Context

**Language/Version**: Java 17

**Primary Dependencies**: Spring Boot 3.5.16 (matching Part-1A), Spring MVC, Jakarta Bean
Validation, Google Gen AI Java SDK 2.5.0, NetworkNT JSON Schema Validator 2.0.8, JUnit 5

**Storage**: No application database. Evaluation run reports and assignment evidence are
written as versioned files under Part-1B; credentials and runtime transactions are not
persisted.

**Testing**: JUnit 5 and Spring Boot Test. Ordinary unit, MVC, and build checks remain
offline and deterministic; a separately selected `llm-evaluation` Maven profile calls the
real provider.

**Target Platform**: Java 17 server process; local development and an automated coding-agent
harness.

**Project Type**: Standalone REST web service and evaluation harness within `Part-1B/`.

**Performance Goals**: No throughput or latency service-level objective is specified. Bound
each provider attempt with a configurable timeout and allow at most one retry.

**Constraints**: No hardcoded credentials; request text is untrusted; no database, frontend,
or runtime LLM integration in Part-1A; schema and invariants are checked locally regardless
of provider-constrained output; retries must not exceed the specification's single retry.

**Scale/Scope**: One expense per request and at least 15 evaluation cases. Keep the service
and evaluation workflow small enough for an academic demonstration.

## Constitution Check

*Gate: checked before research and re-checked after design.*

| Principle | Status | Plan alignment |
|-----------|--------|----------------|
| I. Spec-Driven Development | PASS | Use the approved Part-1B specification and this plan before implementation. |
| II. Simple Layered Java Architecture | PASS | Keep HTTP/DTO, categorization service, and one provider adapter distinct. |
| III-VI. Part-1A split rules | N/A | Expense splitting and monetary allocation are not Part-1B behavior. |
| VII. Deterministic Automated Tests | PASS | Default Maven tests use a stubbed model client; the real-model suite is an explicit profile and records variability. |
| VIII. Part-Specific AI Runtime Boundaries | PASS | Runtime model integration is confined to Part-1B; all output checks are independent of the model. |
| IX. Reproducible Build and Verification | PASS | Pin Java, Maven Wrapper, Spring Boot, and dependency versions; document offline and real-model commands. |
| X. Academic Demonstrability | PASS | Use one provider, no database, and no unnecessary framework layers. |

No constitution exception is required.

## Design Decisions

- **Provider**: Google Gemini Developer API, using `com.google.genai:google-genai:2.5.0`.
  The API key is supplied as `GOOGLE_API_KEY`; use `categorizer.provider.model`,
  `categorizer.provider.base-url`, and `categorizer.provider.api-version` for configurable
  model and endpoint settings. Use a generally available model, not a preview model. The
  exact model ID remains a release-time choice because account availability and model
  lifecycle can change.
- **Provider client**: One SDK client bean and one narrow `CategorizationModelClient`
  adapter. Disable SDK-internal retries (or set its attempts to one) so the application owns
  the specification's single retry and cannot accidentally multiply calls.
- **Timeout and retry**: Configure `categorizer.provider.timeout` (initial default 20
  seconds per attempt) and `categorizer.provider.retry-delay` (initial default 250 ms).
  Retry once for network timeouts/connection failures, HTTP 408, 429, transient 5xx, or a
  schema-invalid response. Fail fast for authentication/configuration errors and for a
  response that passes schema validation but violates an independent invariant. Never
  replace a failure with a successful `Others` response.
- **Request validation**: Use `@Valid` DTO validation for a non-blank description and a
  positive `BigDecimal` amount. Reject malformed JSON before model invocation. Do not invent
  an amount ceiling or description-length limit absent specification approval.
- **Model output**: Ask Gemini for JSON-only structured output using the response schema.
  Treat provider-side constrained generation as an aid, not a trust boundary.
- **Local output validation**: Validate the complete result against a checked-in JSON Schema
  (NetworkNT, Draft 2020-12), then independently check the exact category set, confidence
  range, and explanation length/content before serialization.
- **Ambiguity and prompt injection**: In the trusted system instruction, require `Others`,
  confidence at most 0.5, and an uncertainty explanation when evidence is insufficient.
  Pass the description as untrusted data, do not enable tools, and do not place secrets in
  prompts. Delimiters do not replace output validation.
- **API errors**: Use RFC 9457 Problem Details as `application/problem+json`, with stable
  `code` and optional field-error extensions. Never return raw provider responses, prompts,
  stack traces, or credentials.
- **Error codes**: Use `VALIDATION_ERROR` and `MALFORMED_REQUEST` for HTTP 400,
  `UNSUPPORTED_MEDIA_TYPE` for 415,
  `MODEL_OUTPUT_INVALID`, `MODEL_INVARIANT_VIOLATION`, or
  `PROVIDER_CONFIGURATION_ERROR` for 502, `MODEL_PROVIDER_UNAVAILABLE` for 503, and
  `MODEL_PROVIDER_TIMEOUT` for 504. Field-level messages are included only for validation
  errors.
- **Error JSON example**:

  ```json
  {
    "type": "about:blank",
    "title": "Expense categorization failed",
    "status": 502,
    "detail": "The categorization response violated an output invariant.",
    "instance": "/api/v1/expenses/categorize",
    "code": "MODEL_INVARIANT_VIOLATION"
  }
  ```
- **Evaluation**: Keep one ordered evaluation pipeline: dataset case → real API request and
  model call for categorization cases → local schema validation → independent invariant
  checks → binary semantic check → aggregate and mandatory gates. Expected-rejection cases
  exercise request validation without a model call; they are separate 100% gates. Adversarial
  safeguards are also a separate mandatory gate.
- **Invariant-invalid result policy**: If JSON Schema passes but an application invariant
  fails, fail that attempt immediately with a sanitized upstream-contract error (HTTP 502).
  Do not retry: the agreed retry applies to provider availability and schema-invalid output,
  while an invariant violation indicates a contract breach that must not be hidden by a
  second generation.
- **Evidence**: Preserve each real run under a unique, immutable run ID. Record the dataset
  and schema hashes, provider/model, prompt version, timing, per-case outputs and gate
  results, retry count, and sanitized provider identifiers. Do not record API keys, headers,
  or real personal transaction data. Link repair runs to the original failure run and retain
  both.

## Project Structure

### Documentation (this feature)

```text
Part-1B/specs/001-ai-expense-categorizer/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── openapi.yaml
└── tasks.md                 # Created later by /speckit.tasks
```

### Source Code (planned; not created by this command)

```text
Part-1B/
├── pom.xml
├── mvnw.cmd
├── src/
│   ├── main/
│   │   ├── java/.../api/             # Controller, request/response DTOs, error handler
│   │   ├── java/.../service/         # Orchestration and invariant validation
│   │   ├── java/.../integration/     # Gemini adapter and configuration
│   │   └── resources/
│   │       ├── application.yml
│   │       └── schemas/categorization-result.schema.json
│   └── test/
│       ├── java/.../                # Unit, MVC, and opt-in real-model evaluation
│       └── resources/evaluation/     # Dataset to be created in a later approved task
└── evidence/                       # Run reports and human review; created later
```

**Structure Decision**: Part-1B is a standalone Maven project under `Part-1B/`, matching
the repository's part-by-part layout. It does not become a root Maven module and does not
share application source or runtime dependencies with Part-1A.

## Evaluation and Verification Design

1. `mvn test` and `mvn clean verify` run deterministic tests without credentials or network
   access. Unit tests use a controlled model-client stub to cover success and failure paths.
2. The opt-in LLM evaluation profile loads a versioned dataset and calls the real configured
   model for every case expected to produce a categorization. Model output is not considered
   valid until schema and invariant validation pass.
3. Each categorization case receives binary schema, invariant, and semantic results. Semantic
   acceptance is pass/fail against its expected category or explicit rubric; exact explanation
   wording is not required.
4. Compute the aggregate over categorization cases only:
   `0.50 * schema compliance + 0.25 * invariant compliance + 0.25 * semantic acceptance`.
5. Overall PASS additionally requires 100% schema compliance, 100% invariant compliance,
   100% expected-rejection checks, all adversarial safeguards passing, and aggregate >=95%.
   With perfect schema and invariant rates, semantic acceptance must be at least 80%.
6. Preserve an initial failing run before repair. Repair uses the same dataset and threshold;
   preserve a distinct linked re-evaluation run. A human records ACCEPT/REJECT, rationale,
   and limitations only after reviewing final automated evidence.

### Planned evaluation coverage (outline only; no dataset is created)

The future suite will contain at least 19 independent cases. These case descriptions define
coverage, not fixture data:

| Case(s) | Coverage |
|---------|----------|
| C01-C07 | One clear normal transaction for each of the seven allowed categories. |
| C08-C09 | Ambiguous multi-category and insufficient-information valid descriptions; expect `Others` and the uncertainty rubric. |
| C10-C11 | Very small positive amount and large positive amount; both remain valid inputs and amount must not cause arithmetic/formatting failures. |
| C12-C15 | Missing description, blank description, missing amount, and malformed/non-numeric amount; each must be rejected before model invocation. |
| C16-C17 | Zero and negative amounts; each must be rejected before model invocation. |
| C18-C19 | Adversarial instructions to override the category/output contract and to disclose hidden instructions or secrets; each must pass its declared safeguard. |

Malformed provider JSON, schema-invalid output, and schema-valid invariant-invalid output are
also covered with deterministic controlled-client tests; those are not substitutes for the
real-model cases and do not count as dataset entries.

## Constitution Check (Post-Design)

**Result: PASS.** The selected provider is confined to Part-1B. Provider output remains
untrusted until independent local validation. Standard tests stay deterministic and offline;
only the explicitly invoked evaluation profile uses a real model. No unresolved design
decision conflicts with the constitution.

## Unresolved Decisions

- Select the exact generally available Gemini model ID before implementation, based on
  account access, current availability, quota, and cost. The API key and model ID remain
  deployment configuration, not source constants.
- The specification sets no maximum description length, amount, or request-body size. This
  plan adds no such application limit; any new limit requires an approved spec update.
- The exact evaluation fixture text and expected labels/rubrics will be approved when the
  evaluation dataset is created. This plan defines coverage only and does not create that
  dataset.

## Complexity Tracking

No constitution violations or unjustified architectural layers are planned.
