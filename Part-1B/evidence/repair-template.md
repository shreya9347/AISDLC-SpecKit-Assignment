# Evaluation Failure Repair Handoff

Use this template to hand off a genuine failure from a preserved evaluation run. Copy facts
from the run report and the matching dataset case. Keep provider details sanitized; never
include API keys, authorization headers, raw provider error bodies, or unrelated personal
data. Label recommendations as proposed and record actual repairs only after they occur.

## Handoff

- **Source run ID:**
- **Source report:**
- **Case ID and type:**
- **Failure category:**
- **Failed criterion(s):**
- **Provider/model:**
- **Prompt version and dataset hash:**
- **Expected behavior/rubric:**
- **Observed behavior:**
- **Sanitized output or telemetry:**
- **Proposed repair (not a claim that work was performed):**
- **Verification evidence (new run ID and report):**
- **Repair linkage (`repairOf`):**
- **Secrets/personal data check:**

## Example from preserved evaluation evidence

This example records what the reports show. It does **not** assert that a code repair was
performed or that the later successful case was caused by a repair.

- **Source run ID:** `1795184391808-evaluation`
- **Source report:** `runs/1795184391808-evaluation/evaluation-run.json`
- **Case ID and type:** C11, `CATEGORIZATION`
- **Failure category:** `timeout`
- **Failed criterion(s):** `provider`
- **Provider/model:** Google Gemini Developer API / `gemini-3.1-flash-lite`
- **Prompt version and dataset hash:** `1.0.0` /
  `4621d1e91c3798ebc9dcfc446ebb60a9874ce7dd537e3cfb91bbeaf2691a9ebb`
- **Expected behavior/rubric:** The dataset defines C11 as a large positive amount and
  expects `Healthcare`; the amount must not alter category semantics.
- **Observed behavior:** The report records a timeout, HTTP status `504`, two attempts,
  one retry, and no observed category.
- **Sanitized output or telemetry:** `Provider call timed out`; `failureCategory=timeout`;
  `httpStatus=504`; `attemptCount=2`; `retryCount=1`.
- **Proposed repair (not a claim that work was performed):** No repair action is documented
  by these reports. Investigate the timeout path before claiming a repair.
- **Verification evidence:** The later report
  `runs/1795200553310-evaluation/evaluation-run.json` records C11 as `Healthcare` with
  `semanticPass=true`. It contains no `repairOf` linkage, so it is not evidence that a
  specific repair caused the later success.
- **Repair linkage (`repairOf`):** Not present in the cited reports.
- **Secrets/personal data check:** The cited example uses only sanitized report fields; no
  credential or raw provider error body is included.

## T060 - Historical Repair and Re-evaluation

Genuine evaluation failures were preserved:
- 1795184391808-evaluation: FAIL (90.91%)
- 1795197519070-evaluation: FAIL (90.91%)

Gemini client timeout/error-handling and resource-cleanup work was discussed during troubleshooting.

A later real-model evaluation passed:
- 1795200553310-evaluation: PASS (95.45%)

Limitation: The historical reports have no repairOf linkage.
The exact causal relationship between the code changes and the later
successful evaluation has not been independently verified.
