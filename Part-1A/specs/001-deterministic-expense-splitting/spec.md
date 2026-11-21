# Feature Specification: Deterministic Expense Splitter REST API

**Feature Branch**: `001-deterministic-expense-splitting`

**Created**: 2026-11-15

**Status**: Draft

**Input**: User description: "Create a deterministic expense splitter REST API supporting equal and percentage-based splits, validation, exact two-decimal allocation, and clear JSON responses."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Split an Expense Equally (Priority: P1)

A client submits an expense amount and the participants who will share it, and receives one
share for each participant. Any leftover paise are assigned predictably so the displayed
shares still equal the expense.

**Why this priority**: Equal splitting is the simplest complete use of the service and its
primary demonstration flow.

**Independent Test**: Submit an amount and participant list using equal splitting; verify each
participant is returned once and that all returned shares sum to the submitted amount.

**Acceptance Scenarios**:

1. **Given** an expense of ₹900 and three participants, **When** the client requests an equal
   split, **Then** the response assigns ₹300.00 to each participant.
2. **Given** an expense of ₹100 and three participants in a known order, **When** the client
   requests an equal split, **Then** the response assigns ₹33.34 to the first participant and
   ₹33.33 to each of the other participants.
3. **Given** the same valid equal-split request is submitted more than once, **When** each
   response is compared, **Then** the participant-to-share assignments are identical.

---

### User Story 2 - Split an Expense by Percentages (Priority: P2)

A client provides a percentage for each participant and receives shares reflecting those
percentages, with rounding handled predictably and without changing the total expense.

**Why this priority**: Percentage splitting supports proportional sharing while building on the
same exact-total guarantee as the equal split.

**Independent Test**: Submit an expense with valid percentages; verify each returned share,
the exact total, and rejection when the percentages do not total 100%.

**Acceptance Scenarios**:

1. **Given** an expense of ₹1,000 and participant percentages of 60% and 40%, **When** the
   client requests a percentage split, **Then** the response assigns ₹600.00 and ₹400.00.
2. **Given** participant percentages total 90%, **When** the client requests a split, **Then**
   the request is rejected with a JSON validation error that identifies the percentage total.
3. **Given** valid percentages produce fractional-paise shares, **When** the client requests a
   split, **Then** the rounding remainder is assigned by largest fractional remainder, with
   ties resolved in participant request order.

---

### User Story 3 - Understand and Correct Invalid Requests (Priority: P3)

A client receives a clear explanation when the amount, participant list, or percentages are
invalid, so it can correct the request without guessing what failed.

**Why this priority**: Meaningful validation prevents silent misallocation and makes the API
usable for both callers and demonstrations.

**Independent Test**: Submit representative invalid amounts, participant lists, and percentage
allocations; verify each is rejected with an appropriate client-error status and JSON details.

**Acceptance Scenarios**:

1. **Given** a zero, negative, malformed, or over-precision amount, **When** the client submits
   the request, **Then** the service rejects it and identifies the amount problem.
2. **Given** a request with no participants or duplicate/blank participant identifiers,
   **When** the client submits the request, **Then** the service rejects it and identifies the
   participant problem.
3. **Given** a percentage allocation is missing, negative, greater than 100%, or does not
   total exactly 100%, **When** the client submits the request, **Then** the service rejects
   it and identifies the percentage problem.
4. **Given** any invalid request, **When** the service returns an error, **Then** the response
   is valid JSON containing a machine-readable error code, a human-readable message, and the
   relevant field when known.

### Edge Cases

- An equal split among one participant returns the full amount to that participant.
- A percentage split may include a 0% participant if all percentages are valid and total
  exactly 100%.
- A small expense split among many participants may produce zero-value shares, but no share
  may be negative and all shares must still sum to the expense.
- When equal-split remainder paise are available, earlier participants in the submitted
  order receive them first.
- When percentage remainders tie, earlier participants in the submitted order receive the
  available paise first.
- A percentage total just below or above 100% is invalid; the total is not silently normalized.
- Missing required `amount` or `participants` fields, missing participant `participantId` or
  percentage fields where applicable, null required values, and malformed JSON are rejected
  with HTTP 400 and a JSON error response whenever the request can be parsed sufficiently to
  produce one.
- A request to an unknown path receives HTTP 404; using an unsupported HTTP method on a known
  split path receives HTTP 405.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The service MUST accept a request to split one expense using either equal
  allocation or percentage-based allocation.
- **FR-002**: The service MUST accept only positive expense amounts expressed in Indian rupees
  with no more than two fractional digits. JSON amounts remain numeric; decimal scale is
  validated from the submitted number representation, so `1.23` is valid and `1.230` is
  invalid.
- **FR-003**: The service MUST require at least one participant and a nonblank, unique
  identifier for each participant. Identifier uniqueness is exact and case-sensitive:
  `Alice` and `alice` are distinct IDs, while repeating `Alice` is invalid.
- **FR-004**: For equal allocation, the service MUST divide the amount into shares with two
  fractional digits and assign any remaining paise in participant request order.
- **FR-005**: For percentage allocation, the service MUST require one percentage per
  participant; each percentage MUST be between 0% and 100%, inclusive, and the percentages
  MUST total exactly 100%.
- **FR-006**: For percentage allocation, the service MUST calculate shares to two fractional
  digits and distribute any remaining paise by largest fractional remainder, resolving ties
  in participant request order.
- **FR-007**: Every successful response MUST contain the submitted amount, allocation method,
  one share for each participant, and the total allocated amount. Each share and the total
  MUST be displayed with two fractional digits, and the shares MUST sum exactly to the
  submitted amount.
- **FR-008**: Every successful response MUST be a clear JSON document with each participant
  associated with their share.
- **FR-009**: The service MUST reject invalid amounts, participant lists, and percentage
  values or totals without silently correcting them. The operation path selects the
  allocation method; a request to an unknown path MUST receive HTTP 404, and an unsupported
  HTTP method on a known path MUST receive HTTP 405.
- **FR-010**: Invalid request data MUST return an HTTP 400 response containing a JSON error
  code, a human-readable message, and the relevant field when known. Unknown paths and
  unsupported HTTP methods are routing errors and MUST NOT be returned as HTTP 400 validation
  failures.
- **FR-011**: Identical valid requests MUST produce identical participant-to-share
  assignments.

### Acceptance Criteria

- **AC-001**: An equal split of ₹900 among three participants returns three shares of ₹300.00.
- **AC-002**: An equal split of ₹100 among three participants in request order returns ₹33.34,
  ₹33.33, and ₹33.33, and the total is ₹100.00.
- **AC-003**: A ₹1,000 split at 60% and 40% returns ₹600.00 and ₹400.00, respectively.
- **AC-004**: A percentage total of 90%, a negative percentage, or a percentage above 100% is
  rejected with HTTP 400 and a JSON error identifying the percentage issue.
- **AC-005**: Zero, negative, malformed, or more-than-two-decimal expense amounts are rejected
  with HTTP 400 and a JSON error identifying the amount issue; numeric `1.23` is accepted and
  numeric `1.230` is rejected for exceeding the allowed decimal scale.
- **AC-006**: An empty participant list, blank identifier, or repeated exact identifier is
  rejected with HTTP 400 and a JSON error identifying the participant issue; IDs that differ
  only by case, such as `Alice` and `alice`, are distinct and accepted.
- **AC-007**: For every accepted split, raw JSON response text represents the amount, each
  share, and the total with exactly two fractional digits; separately, parsed numeric shares
  are nonnegative and sum exactly to the submitted amount.
- **AC-008**: Repeating a valid request produces the same allocation for every participant,
  including when rounding remainders tie.
- **AC-009**: Each validation error response is valid JSON with an error code, a clear message,
  and a relevant field when known.

### Key Entities *(include if feature involves data)*

- **Expense Split Request**: The expense amount, allocation method, participant list, and,
  for percentage allocation, each participant's percentage.
- **Participant**: A uniquely identified recipient of part of the expense.
- **Share**: The participant-associated amount allocated from the expense.
- **Validation Error**: A machine-readable code, human-readable explanation, and the relevant
  request field when known.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All four supplied examples produce the exact successful outputs or rejection
  stated in the specification.
- **SC-002**: 100% of accepted requests return shares with two fractional digits whose sum
  equals the submitted expense exactly.
- **SC-003**: 100% of requests with the specified invalid amount, participant, or percentage
  conditions are rejected with HTTP 400 and a valid JSON error response.
- **SC-004**: For every valid request, a client can identify the allocation method, each
  participant's share, and the total from the success response alone.

## Assumptions

- The ₹ examples establish Indian rupees (INR) as the currency for this feature; currency
  conversion and mixed-currency splitting are out of scope.
- An expense amount must be greater than zero and have at most two fractional digits; values
  with additional fractional digits are rejected rather than rounded on input. JSON amounts
  are numeric, and decimal scale is checked from their submitted representation (`1.23` is
  accepted; `1.230` is rejected).
- At least one participant is allowed; a one-participant split returns the full expense.
- Participant identifiers are nonblank and unique within a request by exact, case-sensitive
  comparison: `Alice` and `alice` are distinct, but duplicate `Alice` IDs are invalid.
- Percentage values may contain fractional digits, but their exact decimal sum must be 100%.
- Invalid request data uses HTTP 400 (Bad Request); unknown paths use HTTP 404 (Not Found);
  unsupported HTTP methods on known paths use HTTP 405 (Method Not Allowed). No separate
  authentication, persistence, expense history, or external service integration is in scope.
