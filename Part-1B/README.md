# AI Expense Categorizer (Part-1B)

Part-1B is an implemented Java 17, Spring Boot, and Maven REST API that categorizes one
expense per request using the Google Gemini Developer API. It validates requests and checks
model output independently against a JSON Schema and application invariants. Runtime AI
integration is confined to Part-1B; Part-1A remains the deterministic expense splitter.

The API endpoint is `POST /api/v1/expenses/categorize`. The allowed categories are Food,
Travel, Shopping, Bills, Healthcare, Entertainment, and Others.

## Offline build and tests

From `Part-1B/` in Windows PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

These commands use mocked providers and must not require `GOOGLE_API_KEY` or make provider
calls.

## Opt-in real Gemini evaluation

Supply `GOOGLE_API_KEY` to the current process from an approved secret manager or local
secret store. Do not put the key in source, shell history, reports, or screenshots. The
default model is `gemini-3.1-flash-lite`; it can be overridden with
`CATEGORIZER_PROVIDER_MODEL`.

From `Part-1B/`, explicitly invoke the real evaluation profile:

```powershell
.\mvnw.cmd -Pllm-evaluation verify
```

This is the only documented Maven command that makes real Gemini calls. The approved
aggregate is 95% or greater, with 100% schema and invariant compliance, 100% expected
rejections, and all adversarial safeguards passing. The aggregate is
`0.50 * schema + 0.25 * invariant + 0.25 * semantic`.

## Evaluation status and evidence

The preserved final-submission report is
[evaluation-run-PASS.json](./evidence/final-submission/evaluation-run-PASS.json), run
`1795200553310-evaluation`. It records PASS at 95.45%, with 100% schema and invariant
compliance, 100% expected-rejection and adversarial rates, and 81.82% semantic acceptance.
C08 and C09 are explicitly recorded as semantic failures; the aggregate passes the approved
threshold, but those case failures are not concealed or described as repaired.

See the [evidence index](./evidence/README.md) for all currently preserved evaluation runs
and screenshots. Historical reports are retained unchanged. A human ACCEPT/REJECT decision
has not been recorded; the blank
[human-review template](./evidence/human-review-template.md) is not a review decision.

Never commit `.env`, API keys, authorization headers, or raw provider secrets.
