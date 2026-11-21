<!--
Sync Impact Report
Version change: 1.0.0 -> 2.0.0 (Principle VIII re-scoped for Part-specific runtime AI boundaries)
Modified principles: VIII. No AI or LLM Runtime Integration -> VIII. Part-Specific AI Runtime Boundaries
Added sections: None
Removed sections: None
Follow-up TODOs: Confirm the original adoption date and replace the ratification-date TODO.
-->

# Deterministic Expense Splitter REST API Constitution

## Core Principles

### I. Spec-Driven Development
Specifications and task plans MUST be prepared and approved before feature implementation
begins. Changes to approved scope MUST be reflected in the relevant specification and tasks
before implementation proceeds. This keeps academic requirements, implementation, and
verification aligned.

### II. Simple Layered Java Architecture
The application MUST use Java 17 and Spring Boot with clear controller, service, and DTO
responsibilities. Controllers handle HTTP concerns, services own splitting logic, and DTOs
define request and response shapes. Keep the design small and maintainable for explanation
and review.

### III. Exact Monetary Arithmetic
All monetary values and calculations MUST use `BigDecimal`; floating-point types MUST NOT be
used for money or percentage calculations. This prevents binary floating-point error from
corrupting monetary results.

### IV. Equal and Percentage-Based Splitting
The API MUST support equal splitting and percentage-based splitting. Percentage allocations
MUST be non-negative and sum to exactly 100 percent before a split is accepted. These two
methods define the supported allocation behavior without introducing unrelated split modes.

### V. Input Validation and HTTP Errors
The API MUST validate request fields and split-specific constraints before calculating shares.
Invalid requests MUST receive meaningful, consistent HTTP error responses that identify the
validation problem without exposing internal implementation details.

### VI. Two-Decimal, Exact-Sum Allocation
Returned monetary shares MUST be rounded to two decimal places, and their sum MUST equal the
original amount exactly. Equal splits MUST distribute leftover cents deterministically in
request order. Percentage splits MUST use a deterministic largest-remainder allocation, with
ties resolved in request order, so rounding does not create or lose money.

### VII. Deterministic Automated Tests
JUnit 5 tests MUST cover valid inputs, invalid inputs, and relevant edge cases, including
rounding and exact-sum behavior. Tests MUST be repeatable and MUST NOT depend on external
services, wall-clock timing, or nondeterministic data.

### VIII. Part-Specific AI Runtime Boundaries
The Part-1A deterministic application MUST NOT call or depend on an LLM or other AI API at
runtime. The Part-1B AI application MUST use a real AI/LLM model as required by its approved
specification. Part-1B model outputs MUST be evaluated independently through strict schema
validation, deterministic invariant checks, and semantic quality evaluation. The evaluation
method and aggregate PASS/FAIL threshold MUST be defined before implementation; model output
MUST NOT itself count as evidence that these checks passed. AI/LLM runtime integration MUST
remain isolated to Part-1B and MUST NOT be added to Part-1A.

### IX. Reproducible Build and Verification
The project MUST provide repeatable build and verification commands suitable for an automated
coding-agent harness. The supported baseline MUST be Java 17 and Maven; build plugins and
dependencies MUST be version-controlled or pinned. The documented commands MUST include
`mvn test` and `mvn clean verify`.

### X. Academic Demonstrability
The application MUST remain small enough to explain in an academic demonstration. New
abstractions, dependencies, and features MUST have a direct requirement-based justification;
unneeded complexity MUST be excluded.

## Technical and API Constraints

- The service MUST use Java 17, Spring Boot, Maven, and JUnit 5.
- Monetary values in API contracts MUST have a clear decimal representation and MUST retain
  two-decimal precision in calculated shares.
- Split requests MUST identify the amount, participants, and allocation method; percentage
  requests MUST provide a valid percentage for each participant.
- API behavior and validation constraints MUST be documented alongside the feature
 specification.

## Development Workflow and Quality Gates

- For each feature, update and obtain approval for its specification and task plan before
  implementation.
- Run `mvn test` for the automated test suite and `mvn clean verify` for the full Maven
  verification lifecycle; report failures rather than treating them as successful checks.
- Tests MUST verify the response shape, validation failures, two-decimal rounding, and that
  allocated shares sum exactly to the requested amount.
- Changes MUST be reviewed for compliance with this constitution before they are considered
  complete.

## Governance

This constitution governs project requirements and takes precedence over conflicting local
development practices. Amendments MUST be made in this file, reviewed and approved by the
project owner, and accompanied by updates to affected specifications, tasks, and verification
guidance before implementation follows the amended rules.

The constitution uses semantic versioning: MAJOR for backward-incompatible governance changes
or removal of a principle, MINOR for a new principle or materially expanded requirement, and
PATCH for clarifications and non-semantic wording changes. Every amendment MUST update the
version and last-amended date and include a Sync Impact Report for review.

Feature specifications, implementation plans, code reviews, and automated verification MUST
check applicable principles. Any exception MUST be documented, justified, and approved by the
project owner; an exception does not silently amend this constitution.

**Version**: 2.0.0 | **Ratified**: TODO(RATIFICATION_DATE): original adoption date unknown | **Last Amended**: 2026-11-19
