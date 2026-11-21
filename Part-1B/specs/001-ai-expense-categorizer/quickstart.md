# Quickstart: AI Expense Categorizer

Part-1B contains the implemented Java 17/Spring Boot REST API, Maven Wrapper, evaluation
dataset, and opt-in real Gemini evaluation profile. Runtime AI integration is limited to
Part-1B.

## Prerequisites and configuration

- Java 17; use the checked-in Maven Wrapper from `Part-1B/`.
- A Gemini Developer API key is needed only for the real evaluation profile.
- Supply `GOOGLE_API_KEY` to the current process from an approved secret store. Never commit
  the key, put it in source or shell history, or save it in logs or evaluation evidence.
- The default model is `gemini-3.1-flash-lite`; override it with
  `CATEGORIZER_PROVIDER_MODEL` when required.

## Offline verification

From `Part-1B/` in Windows PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

Ordinary tests use mocked providers and must not require a key or make real model calls.

## Real Gemini evaluation

After supplying `GOOGLE_API_KEY` to the current process, explicitly run the opt-in profile
from `Part-1B/`:

```powershell
.\mvnw.cmd -Pllm-evaluation verify
```

This profile makes real provider calls. Do not run it as part of ordinary offline
verification. It evaluates `evals/dataset.json` and preserves results under
`evidence/runs/<run-id>/`.

The approved PASS gates remain unchanged: 100% schema, 100% invariant, 100% expected
rejection, all adversarial safeguards, and at least 95% aggregate using
`0.50 * schema + 0.25 * invariant + 0.25 * semantic`.

## Existing evidence

The final-submission report is
[evaluation-run-PASS.json](../../evidence/final-submission/evaluation-run-PASS.json),
run `1795200553310-evaluation`. It records 95.45% aggregate PASS, 100% schema/invariant
compliance, 100% expected-rejection/adversarial rates, and 81.82% semantic acceptance.
C08 and C09 are recorded as semantic failures. The overall PASS is the report's genuine
result under the pre-approved threshold; it does not mean every semantic case passed.
See the [evidence index](../../evidence/README.md) for historical runs and screenshots.

## API smoke check

Send a valid JSON request to `POST /api/v1/expenses/categorize` with a description and
positive numeric amount. A successful response contains exactly `category`, `confidence`,
and `explanation`. Invalid input returns a safe 400 Problem Details response before model
invocation. The API contract is in [contracts/openapi.yaml](./contracts/openapi.yaml).

## Failure, repair, and human review

Retain each genuine run unchanged. A repaired evaluation must use the same dataset and
threshold and be stored as a separate run linked to its source with `repairOf`. Do not
describe an unlinked later result as a verified repair. Complete a human ACCEPT/REJECT
decision only after review; the blank template is
[human-review-template.md](../../evidence/human-review-template.md). No human decision is
pre-filled or implied by an automated PASS.
