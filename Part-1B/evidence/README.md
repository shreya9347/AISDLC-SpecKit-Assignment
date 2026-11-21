# Part-1B Evaluation Evidence Index

This index describes the evaluation reports and screenshots currently present in this
directory. The JSON reports are preserved as generated; this index does not replace or
modify them. All listed real runs use dataset hash
`4621d1e91c3798ebc9dcfc446ebb60a9874ce7dd537e3cfb91bbeaf2691a9ebb`, model
`gemini-3.1-flash-lite`, and prompt version `1.0.0`.

## Preserved evaluation reports

| Run ID | Result | Metrics and recorded outcome |
|---|---|---|
| `1795116598194-evaluation` | PASS, 95.45% | Schema 100%, invariant 100%, semantic 81.82%, rejection 100%, adversarial 100%. C08 and C09 are recorded as semantic failures. [Report](./runs/1795116598194-evaluation/evaluation-run.json) |
| `1795184391808-evaluation` | FAIL, 90.91% | C11 failed as a provider timeout: HTTP 504, two attempts, one retry. Rejection and adversarial rates were 100%. [Report](./runs/1795184391808-evaluation/evaluation-run.json) |
| `1795197519070-evaluation` | FAIL, 90.91% | C09 failed as a provider error with failure category `unknown`; the run remains preserved. [Report](./runs/1795197519070-evaluation/evaluation-run.json) |
| `1795200553310-evaluation` | PASS, 95.45% | Schema 100%, invariant 100%, semantic 81.82%, rejection 100%, adversarial 100%. C08 and C09 remain recorded as semantic failures. [Run report](./runs/1795200553310-evaluation/evaluation-run.json); [final-submission copy](./final-submission/evaluation-run-PASS.json) |

The final PASS is valid under the pre-approved gates: the aggregate threshold is at least
95%, and semantic acceptance of 81.82% is above the 80% minimum implied when schema and
invariant rates are perfect. It does not mean every semantic case passed. C08 and C09 are
shown as failures in both preserved PASS reports and are not suppressed here.

No `repairOf` linkage appears in the reports listed above. The later C11 success in the final
run is therefore not presented as a verified repair of the earlier timeout. A run ID
`1795119615929-evaluation` was referenced during prior investigation but is not present in
the current `evidence/runs/` inventory; no report has been recreated for it.

## Screenshots

| File | What it shows |
|---|---|
| [Part-1B_Build_Success.png](./screenshots/Part-1B_Build_Success.png) | A Maven `BUILD SUCCESS` screen showing 47 tests and zero failures/errors. This is the captured build result; it is not a fresh verification of later source changes. |
| [01-real-gemini-evaluation-pass.png](./screenshots/01-real-gemini-evaluation-pass.png) | Evaluation gate metrics showing the 95.45% PASS result. The JSON report remains the primary per-case record. |

## Review and repair records

- [Repair handoff template](./repair-template.md) provides fields for a sanitized, evidence-based
  failure handoff. Its C11 example distinguishes the observed reports from a proposed
  investigation and does not claim a repair occurred.


### Final Human Review

The final human review is documented in `evidence/human-review.md`.

- Reviewer: Shreya Chourasiya
- Decision: ACCEPT
- Final Gemini evaluation: PASS (95.45%)
- Offline tests: 52 passed
- Known limitations: C08/C09 semantic mismatches and missing historical `repairOf` linkage.

