# Part 1A — Harness Execution Log

## 1. Project and Generation Context

**Project:** Expense Splitter  
**Technology:** Java 17, Spring Boot, Maven  
**Development Approach:** Spec-Driven Development using GitHub Spec Kit  
**AI Coding Assistant:** GitHub Copilot (VS Code)

### Initial Implementation Process

The Expense Splitter application was developed using a Spec-Driven Development approach with GitHub Spec Kit. The project includes a constitution, specification, implementation plan, task list, and API contract.

GitHub Copilot was used in VS Code to assist with implementing the Java Spring Boot application. The application supports equal and percentage-based expense splitting, input validation, and automated tests.

The available Copilot session history records implementation activity on 16 November 2026, including the creation of the Maven configuration, application entry point, DTOs, controller, service, exception handler, and test files.

The original implementation prompt and initial generated-code snapshot could not be recovered from the available session history. The repository also has no earlier Git commits from which to retrieve the initial implementation.

The current source code represents the repaired application. The original harness failure and subsequent successful validation have been preserved separately as evidence.

## 2. Initial Harness Execution

**Execution Date:** 18 November 2026  
**Run ID:** `20261118-132216`

### Harness Results

| Harness Check | Result |
|---|---|
| Checkstyle | PASS — 0 violations |
| SpotBugs/FindSecBugs | FAIL — 6 findings |
| Automated Tests | PASS |
| Overall Harness | FAIL |

### Failure Details

The initial harness execution detected six medium-severity SpotBugs findings across three DTO classes:

- `EqualSplitRequest.java`
- `PercentageSplitRequest.java`
- `SplitResponse.java`

The findings were classified as `EI_EXPOSE_REP` and `EI_EXPOSE_REP2`. They indicated that mutable lists could be exposed through accessor methods or retained directly from constructor arguments.

Although Checkstyle and the automated tests passed, the overall harness failed because of the SpotBugs findings.

### Failure Evidence

- Screenshot: `initial-generation/01-harness-failure.png`
- Original SpotBugs log: `harness-runs/20261118-132216/spotbugs-findsecbugs.stdout.log`
- Harness summary: `harness-runs/20261118-132216/harness-summary.txt`

## 3. Failure, Repair and Revalidation

### Failure Feedback

**Original Failed Run:** `20261118-132216`

The initial harness identified six medium-severity findings involving mutable list handling in the request and response DTOs.

The available evidence confirms the failure details and subsequent repairs. However, the exact original failure-feedback message provided to GitHub Copilot has not been recovered. Therefore, the precise wording of that interaction cannot be independently verified.

### Repair Changes

The three affected DTO classes were updated to prevent mutable list exposure.

Their constructors create defensive copies of non-null input lists and store them as unmodifiable lists. Their accessor methods return separate list copies so callers cannot modify the DTOs' internal data.

These changes address both categories of findings identified in the original SpotBugs report.

### Regression Tests

Three regression tests are included in `DtoListImmutabilityTest.java`:

- `equalSplitRequestCopiesItsParticipantListOnInputAndOutput`
- `percentageSplitRequestCopiesItsParticipantListOnInputAndOutput`
- `splitResponseCopiesItsSharesListOnInputAndOutput`

These tests verify that modifying the original input list or a list returned by an accessor does not alter the data stored in the DTO.

The saved Surefire report confirms that all three regression tests passed, with zero failures, errors, or skipped tests.

### Final Revalidation

**Execution Date:** 18 November 2026  
**Final Run ID:** `20261118-230232`

| Harness Check | Final Result |
|---|---|
| Checkstyle | PASS — 0 violations |
| SpotBugs/FindSecBugs | PASS — 0 findings |
| Automated Tests | PASS — 27 tests |
| Test Failures | 0 |
| Test Errors | 0 |
| Overall Harness | PASS |

The final harness execution confirms that all three verification gates passed after the repairs.

### Final Evidence

- Screenshot: `final-generation/01-final-harness-pass.png`
- Harness results: `harness-runs/20261118-230232/`
- Regression test report: `harness-runs/20261118-230232/surefire-reports/com.example.expensesplitter.dto.DtoListImmutabilityTest.txt`

## 4. Human Review and Decision

**Reviewer:** Shreya Chourasiya  
**Review Date:** 19 November 2026

### Functional Verification

The equal-split and percentage-split APIs were tested through the VS Code terminal, and their returned expense-splitting amounts were checked against the expected results.

The following screenshots are available as functional evidence:

- `09-equal-split-api-response.png`
- `10-percentage-split-api-response.png`

### Review Findings

The available verification results show that:

- The equal-split and percentage-split APIs returned the expected amounts during manual testing.
- Checkstyle completed with zero violations.
- SpotBugs/FindSecBugs reported zero findings after the repairs.
- All 27 automated tests passed.
- The regression tests verified that the repaired DTOs protect their internal lists from external modification.

### Final Decision

**Decision:**  ACCEPT

**Reason for Decision:**

I decided to accept the final implementation because I tested both the equal-split and percentage-split APIs using the VS Code terminal, and the results matched what I expected. I also checked the final harness results, where all 27 tests passed and no Checkstyle or SpotBugs issues were reported.

The original generated-code snapshot is missing, which is a limitation in the evidence. However, the failed harness logs, fixes, and final passing results are available. Based on these checks, I am satisfied with the final implementation.

### Remaining Limitations

The original AI implementation prompt, initial generated-code snapshot, and exact failure-feedback message sent to Copilot are unavailable in the preserved evidence.

This limits the ability to reconstruct the complete initial-generation and AI-feedback history, although the original failed harness reports, repaired implementation, regression tests, and final successful harness results are available.

### Reviewer Sign-off

**Name:** Shreya Chourasiya  
**Date:** 19 November 2026