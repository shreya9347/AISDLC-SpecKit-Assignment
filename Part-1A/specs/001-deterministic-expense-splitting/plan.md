# Implementation Plan: Deterministic Expense Splitter

**Branch**: `001-deterministic-expense-splitting` | **Date**: 2026-11-15 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `Part-1A/specs/001-deterministic-expense-splitting/spec.md`

## Summary

Plan a small, stateless Java 17 REST service with `POST /api/split/equal` and
`POST /api/split/percentage`. Keep HTTP handling in a REST controller, calculations in a
service, and request/response data in DTOs. Use exact decimal arithmetic and deterministic
paise allocation; use Spring validation and a global exception handler for consistent JSON
errors. No database, frontend, authentication, or AI integration is included.

## Technical Context

**Language/Version**: Java 17  
**Primary Dependencies**: Spring Boot 3.x, Spring Boot Web, Spring Boot Validation, Maven  
**Storage**: N/A; requests are handled without persistence  
**Testing**: JUnit 5 through Spring Boot Test; service unit tests and HTTP contract tests  
**Target Platform**: Java 17 runtime; operating-system independent  
**Project Type**: Single-module REST web service  
**Performance Goals**: No throughput or latency target is specified; prioritize correct,
deterministic behavior for assignment and demonstration use.  
**Constraints**: `BigDecimal` for monetary and percentage calculations; amounts have at most
two fractional digits as submitted JSON numbers; `1.23` is accepted and `1.230` is rejected.
DTOs own field-level validation; the service owns decimal-scale and cross-participant
uniqueness validation. Invalid request data returns HTTP 400, unknown paths return HTTP 404,
and unsupported methods on known paths return HTTP 405. Successful numeric JSON amounts,
shares, and totals are serialized with exactly two fractional digits. Percentage totals must
equal 100%; percentage allocation uses deterministic largest remainders and equal-split
remainders follow request order. No database, frontend, authentication, or AI API integration.  
**Scale/Scope**: Two POST endpoints, one stateless service, in-memory request/response
processing, and focused automated tests.

## Constitution Check

### Pre-Design Gate

- **Spec-driven development**: The feature specification exists and defines user stories,
  requirements, acceptance criteria, and assumptions. This plan is design work; feature code
  MUST wait until the specification and task plan are approved.
- **Simple layered Java architecture**: The requested controller, service, DTO, and global
  exception-handler layers are the only application layers planned.
- **Exact monetary arithmetic**: Monetary amounts, percentage calculations, and shares use
  `BigDecimal`; floating-point arithmetic is prohibited for money.
- **Supported split methods**: The design exposes only equal and percentage-based splitting.
- **Validation and HTTP errors**: Request constraints and consistent client-error JSON are
  included in the API contract.
- **Exact two-decimal allocation**: Equal-split remainder paise follow participant request
  order; percentage-split remainder paise follow largest fractional remainder, with ties
  following request order.
- **Deterministic tests**: Tests cover valid and invalid requests, rounding, edge cases, and
  repeated-request determinism.
- **No AI integration**: The runtime has no AI or LLM API dependency.
- **Reproducible verification**: Maven wrapper and pinned build/dependency versions are planned;
  `mvn test` and `mvn clean verify` remain documented commands.
- **Academic demonstrability**: One service module, no persistence, and only the requested
  API flows are in scope.

**Gate status**: PASS. No constitution conflicts are identified. The specification remains in
Draft status; implementation is gated on approval as required by the constitution.

### Post-Design Gate

**Gate status**: PASS. The API contract, data model, and quickstart preserve the
constitution's decimal arithmetic, exact-total allocation, validation, test, and simplicity
requirements. No persistence, AI integration, or additional application layers are introduced.

## Test Strategy

- **Service unit tests**: Verify equal splits for exact and non-exact divisions, one
  participant, and small amounts with more participants than paise; verify percentage splits
  for ordinary, zero-percent, fractional, and tied-remainder cases. Assert each result is
  repeatable, has scale two, and sums exactly to the input amount.
- **Validation tests**: Cover non-positive and over-precision amounts, empty participant
  lists, blank or duplicate identifiers, missing/out-of-range percentages, and percentage
  totals below or above 100%. Verify `1.23` is accepted while `1.230` is rejected, and test
  exact duplicate identifiers separately from case-only differences.
- **HTTP contract tests**: Exercise both POST routes with valid and invalid JSON; check status
  codes (400 for invalid request data, 404 for unknown paths, and 405 for unsupported methods),
  success response fields, Problem Details error codes/messages/field details, and malformed
  JSON handling. Assert numeric correctness from parsed values separately from the raw JSON
  formatting requirement for exactly two fractional digits.
- **Build gates**: From `Part-1A/`, run `mvn test` for the focused suite and `mvn clean verify`
  for the complete Maven verification lifecycle. Use the checked-in Maven Wrapper for
  reproducible verification.

## Project Structure

### Documentation (repository-root-relative)

```text
Part-1A/specs/001-deterministic-expense-splitting/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── expense-split.yaml
└── tasks.md              # Created by /speckit-tasks, not by this plan
```

### Source Code (Part-1A project)

```text
Part-1A/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── .mvn/wrapper/
└── src/
    ├── main/
    │   └── java/com/example/expensesplitter/
    │       ├── ExpenseSplitterApplication.java
    │       ├── controller/
    │       │   └── ExpenseSplitController.java
    │       ├── dto/
    │       │   ├── EqualSplitRequest.java
    │       │   ├── PercentageSplitRequest.java
    │       │   ├── SplitResponse.java
    │       │   └── SplitShareResponse.java
    │       ├── exception/
    │       │   ├── ExpenseSplitValidationException.java
    │       │   └── GlobalExceptionHandler.java
    │       └── service/
    │           └── ExpenseSplitService.java
    └── test/
        └── java/com/example/expensesplitter/
            ├── controller/
            │   └── ExpenseSplitControllerTest.java
            └── service/
                ├── ExpenseSplitServiceTest.java
                └── ExpenseSplitRoundingInvariantTest.java
```

**Structure Decision**: Use one Maven application module and a single Java package tree. The
controller maps the two requested routes and delegates to one service; DTOs separate the two
request shapes and shared response/error shapes. The service remains stateless. Focused service
tests verify arithmetic independently, while controller tests verify request validation,
status codes, and JSON contracts. DTOs validate local field rules; the service checks decimal
scale and exact, case-sensitive participant uniqueness. The controller returns HTTP 400 for
invalid request data; normal routing behavior returns 404 for unknown paths and 405 for
unsupported methods. The `com.example.expensesplitter` base package is a proposed
academic-project namespace and can be changed before implementation if the project owner
chooses another group name.
