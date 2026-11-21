# Data Model: Deterministic Expense Splitter

The service is stateless: all entities below exist only for the lifetime of one request and
its response. There is no persistence or user-owned history.

## Expense Split Request

The amount and participant data submitted to one of the two split operations.

| Field | Type | Constraints |
|---|---|---|
| `amount` | Decimal (`BigDecimal`) | Greater than zero; at most two fractional digits; interpreted as INR |
| `participants` | Ordered list | At least one entry; order is significant for deterministic tie-breaking |

The operation path determines the split method. Equal-split entries contain a participant
identifier. Percentage-split entries also contain that participant's percentage.

## Participant

One recipient of an expense share.

| Field | Type | Constraints |
|---|---|---|
| `participantId` | String | Nonblank and unique within the request; compared exactly and case-sensitively |
| `percentage` | Decimal (`BigDecimal`) | Present only for percentage splitting; between 0 and 100 inclusive |

For percentage splitting, the percentages across all participants MUST total exactly 100.
The comparison is numeric, so values such as `40`, `40.0`, and `40.00` are equivalent.

## Split Share

The calculated amount assigned to one participant.

| Field | Type | Constraints |
|---|---|---|
| `participantId` | String | Matches exactly one participant in the request |
| `amount` | Decimal (`BigDecimal`) | Nonnegative and rounded to two fractional digits |

The response preserves request order. Equal-split remainder paise are assigned to participants
in that order. Percentage-split remainder paise are assigned by descending fractional
remainder, with ties resolved in request order. A share may be `0.00` when the expense is
small relative to the participant count or percentage.

## Split Response

The successful result returned to the caller.

| Field | Type | Constraints |
|---|---|---|
| `amount` | Decimal (`BigDecimal`) | Original submitted expense |
| `method` | String enum | `equal` or `percentage`, determined by operation |
| `shares` | Ordered list of Split Share | Exactly one entry per participant |
| `totalAllocated` | Decimal (`BigDecimal`) | Sum of all shares; equal to `amount` exactly |

The amount, every share, and `totalAllocated` are represented with two fractional digits in
the JSON response.

## Validation Problem

An HTTP 400 response represented as RFC 9457 Problem Details with project extensions.

| Field | Type | Constraints |
|---|---|---|
| `type` | URI reference | Problem type; use `about:blank` when no specialized type is needed |
| `title` | String | Short summary |
| `status` | Integer | `400` for invalid request data |
| `detail` | String | Human-readable explanation |
| `code` | String | Stable machine-readable code such as `INVALID_AMOUNT` |
| `field` | String, optional | Relevant request field when known |

## Relationships and Invariants

- One request contains one or more participants and produces exactly one share per
  participant.
- A percentage is associated with each participant only for percentage splitting.
- A successful response preserves the request's participant order, even when percentage
  remainder allocation uses a separate remainder ranking.
- Every successful share is nonnegative, has two fractional digits, and the sum of shares is
  exactly the submitted amount.
- No entity has a lifecycle or state transition beyond request validation, calculation, and
  response.
