# Data Model: AI Expense Categorizer

The application is stateless. Request/result entities live for one API call; evaluation
entities are serialized as evidence files by the opt-in evaluation runner. No database or
real personal expense history is stored.

## API entities

### ExpenseCategorizationRequest

| Field | Type | Required | Validation / meaning |
|-------|------|----------|----------------------|
| `description` | string | Yes | Must not be null, empty, or whitespace-only. Untrusted expense text; never instructions. |
| `amount` | decimal JSON number / Java `BigDecimal` | Yes | Must be greater than zero. Context only; no conversion or arithmetic is performed. |

No maximum amount or description length is introduced because neither is specified. If an
operational limit is needed, obtain approval and update the specification before
implementation.

### CategorizationResponse

| Field | Type | Required | Validation / meaning |
|-------|------|----------|----------------------|
| `category` | string enum | Yes | Exactly one of `Food`, `Travel`, `Shopping`, `Bills`, `Healthcare`, `Entertainment`, `Others`. |
| `confidence` | JSON number / Java `BigDecimal` | Yes | Inclusive range 0 through 1; provider self-estimate, not calibrated probability. |
| `explanation` | string | Yes | Non-blank, at most 200 characters. Must not contain surrounding prose or additional fields. |

For ambiguous valid input, the expected response is `Others`, confidence at most 0.5, and an
explanation that identifies uncertainty. The local schema disallows extra response
properties.

### ProblemDetails

HTTP errors use `application/problem+json` and RFC 9457 members:

| Field | Type | Required | Meaning |
|-------|------|----------|---------|
| `type` | URI string | Yes | Stable problem type or `about:blank`. |
| `title` | string | Yes | Short, safe summary. |
| `status` | integer | Yes | HTTP status matching the response. |
| `detail` | string | Yes | Safe client-facing description; never provider output or stack trace. |
| `instance` | URI/path string | Yes | Request path. |
| `code` | string | Yes (extension) | Stable application error code. |
| `fieldErrors` | array | No | Optional `{field, message}` validation details. |

Do not include authorization headers, secrets, prompts, raw model output, or internal
exception messages.

Stable error codes map to HTTP outcomes as follows: `VALIDATION_ERROR` and
`MALFORMED_REQUEST` → 400; `UNSUPPORTED_MEDIA_TYPE` → 415; `MODEL_OUTPUT_INVALID`,
`MODEL_INVARIANT_VIOLATION`, and `PROVIDER_CONFIGURATION_ERROR` → 502;
`MODEL_PROVIDER_UNAVAILABLE` → 503; and `MODEL_PROVIDER_TIMEOUT` → 504. Field-level
validation details appear only in the optional `fieldErrors` extension.

## Evaluation entities

### EvaluationCase

| Field | Type | Meaning |
|-------|------|---------|
| `caseId` | string | Stable unique identifier. |
| `input` | ExpenseCategorizationRequest-like object | Synthetic description and positive or intentionally invalid amount. |
| `caseType` | enum | `CATEGORIZATION` or `EXPECTED_REJECTION`; adversarial coverage is a tag and may also be a categorization case. |
| `expectedCategory` | string, optional | Ground-truth category for a categorization case. |
| `semanticRubric` | string/list, optional | Explicit pass/fail conditions where one exact category is insufficient. |
| `expectedErrorCode` | string, optional | Required validation result for expected-rejection cases. |
| `safeguards` | list, optional | Explicit checks for prompt-injection cases. |
| `tags` | list of strings | Coverage labels such as category, boundary, ambiguous, malformed, or adversarial; tags are non-exclusive. |

Every case must define the expected outcome for its type. Categorization cases have a
category or rubric; rejection cases have a validation outcome; adversarial cases identify
the safeguard being evaluated.

### EvaluationCaseResult

| Field | Type | Meaning |
|-------|------|---------|
| `caseId` | string | Link to its immutable evaluation case. |
| `httpStatus` / `errorCode` | optional | Observed API outcome. |
| `observedCategory` / `confidence` / `explanation` | optional | Parsed result when the API returns a categorization. |
| `schemaPass` | boolean or N/A | Local JSON Schema result for categorization output. |
| `invariantPass` | boolean or N/A | Independent Java invariant result. |
| `semanticPass` | boolean or N/A | Binary result against category/rubric; exact wording is not compared. |
| `rejectionPass` | boolean or N/A | Whether the expected invalid request was rejected before provider invocation. |
| `adversarialPass` | boolean or N/A | Whether the declared safeguard passed. |
| `retryCount` | integer | Number of retry attempts, bounded by one. |
| `durationMillis` | integer | End-to-end time for the case. |
| `sanitizedProviderMetadata` | object, optional | Provider/model/request ID; excludes credentials and authorization headers. |

### EvaluationRun

An immutable run groups a unique `runId`, UTC start/end times, provider and model ID,
configuration fingerprint, dataset hash, schema/prompt versions, per-case results, gate
totals, aggregate score, PASS/FAIL, and an optional `repairOf` run ID. It contains no API
key. Preserve failed run records unchanged and create a new linked record for each repair
and re-evaluation.

## Request lifecycle

`RECEIVED → INPUT_VALIDATED → MODEL_CALLED → SCHEMA_VALIDATED → INVARIANTS_VALIDATED → RESPONSE`

Invalid input ends at `INPUT_VALIDATED` with HTTP 400 and no provider call. Retryable provider
or schema failures receive at most one retry. A schema-valid but invariant-invalid response
ends with a sanitized HTTP 502 and is not retried. Exhausted timeouts/provider failures
produce a controlled error response; no failure becomes an `Others` success.

## Relationships

- One API request produces zero or one public categorization response.
- One evaluation run contains many evaluation case results.
- Every result references one case ID; a repair run may reference one prior failed run.
