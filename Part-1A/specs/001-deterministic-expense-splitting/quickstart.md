# Quickstart: Deterministic Expense Splitter

This guide describes how to build, test, and exercise the implemented feature. Run Maven
commands from the `Part-1A/` project directory.

## Prerequisites

- Java 17 is installed and available on `PATH`.
- The checked-in Maven Wrapper pins a Maven distribution.
- Start the application from the Part-1A project root.

## Build and test

On Windows PowerShell:

```powershell
Set-Location .\Part-1A
java -version
.\mvnw.cmd --version
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

On POSIX shells:

```sh
cd Part-1A
java -version
./mvnw --version
./mvnw test
./mvnw clean verify
```

When Maven is installed globally, the constitution-required equivalents are:

```sh
mvn test
mvn clean verify
```

Expected result: the test command passes unit and HTTP contract tests; `clean verify` completes
the full Maven verification lifecycle. Any failed command is a failed verification, not a
successful check.

## Run the service

Start the service from the Part-1A project root:

```powershell
.\mvnw.cmd spring-boot:run
```

The examples below use `curl.exe` so they work in Windows PowerShell without the `curl`
alias. The service listens at `http://localhost:8080`.

## Verify equal splitting and remainder behavior

```powershell
curl.exe -i -X POST http://localhost:8080/api/split/equal `
  -H "Content-Type: application/json" `
  --data-raw '{"amount":100.00,"participants":[{"participantId":"A"},{"participantId":"B"},{"participantId":"C"}]}'
```

Expected: HTTP 200 JSON with shares `33.34`, `33.33`, and `33.33` in participant order,
and `totalAllocated` equal to `100.00`.

## Verify percentage splitting

```powershell
curl.exe -i -X POST http://localhost:8080/api/split/percentage `
  -H "Content-Type: application/json" `
  --data-raw '{"amount":1000.00,"participants":[{"participantId":"A","percentage":60},{"participantId":"B","percentage":40}]}'
```

Expected: HTTP 200 JSON with shares `600.00` and `400.00`, and `totalAllocated` equal to
`1000.00`.

## Verify percentage validation

```powershell
curl.exe -i -X POST http://localhost:8080/api/split/percentage `
  -H "Content-Type: application/json" `
  --data-raw '{"amount":1000.00,"participants":[{"participantId":"A","percentage":50},{"participantId":"B","percentage":40}]}'
```

Expected: HTTP 400 with `application/problem+json`, a stable `INVALID_PERCENTAGES` code,
a readable `detail`, and `field` identifying the participant percentages.

## Automated edge-case coverage

The JUnit 5 suite should additionally verify:

- Zero, negative, malformed, and over-precision amounts are rejected.
- Empty participant lists, blank identifiers, and duplicate identifiers are rejected.
- Missing, negative, above-100, and non-100-total percentages are rejected.
- A single participant, zero-percent participant, and small amount split among many
  participants preserve nonnegative shares and the exact total.
- Equal remainder paise go in request order; percentage remainder ties use request order.
- Repeating an identical valid request produces identical participant-to-share assignments.
