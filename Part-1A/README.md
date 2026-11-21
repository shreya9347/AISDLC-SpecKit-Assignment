# Deterministic Expense Splitter (Part-1A)

A stateless Java 17 and Spring Boot REST API for equal and percentage-based expense splits.
The application uses `BigDecimal` for monetary calculations and deterministic remainder
allocation. It has no database, frontend, authentication, or AI API integration.

## Build and verification

Java 17 is required. The Maven Wrapper in this directory pins Maven 3.9.9.
From the repository root in Windows PowerShell, enter the Part-1A project directory:

```powershell
Set-Location .\Part-1A
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

With Maven 3.9.9 available on `PATH`, run these from `Part-1A/`:

```text
mvn test
mvn clean verify
```

`test` runs the unit and REST contract tests. `clean verify` runs the complete Maven
verification lifecycle. A nonzero exit status indicates verification failure; no external
services are required.

## Independent validation harness

The independent harness runs three required gates: Checkstyle style checks, SpotBugs with
FindSecBugs, and the existing JUnit 5 unit and REST contract tests. Each gate reports PASS or
FAIL, and the runner returns a nonzero exit code if any gate or required report capture fails.
It preserves the real command output, static-analysis XML reports, and Surefire reports in a
timestamped directory under `evidence/harness-runs/`.

From `Part-1A/`, run:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\.harness\run-harness.ps1
```

`-ExecutionPolicy Bypass` applies to this PowerShell process only; it does not change the
machine-wide execution policy. The harness uses the checked-in Maven Wrapper and requires
Java 17, but no external services.

## API endpoints

- `POST /api/split/equal`
- `POST /api/split/percentage`

The request and response contract is in
[`specs/001-deterministic-expense-splitting/contracts/expense-split.yaml`](specs/001-deterministic-expense-splitting/contracts/expense-split.yaml).

## Design and test artifacts

The specification, plan, test strategy, and completed implementation tasks are under
[`specs/001-deterministic-expense-splitting/`](specs/001-deterministic-expense-splitting/).
Existing screenshots are under [`evidence/`](evidence/).
