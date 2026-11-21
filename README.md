# BITS Pilani AI-Augmented SDLC Assignment 1

This repository is organized by assignment part.

## Part-1A: Deterministic Expense Splitter

The completed Java 17 and Spring Boot Maven REST API is in [Part-1A/](Part-1A/).
See [Part-1A/README.md](Part-1A/README.md) for build, test, API, and specification
instructions. Existing Part-1A evidence is in [Part-1A/evidence/](Part-1A/evidence/).
Part-1A remains deterministic and has no runtime AI integration.

## Part-1B: AI Expense Categorizer

Part-1B is implemented as a standalone Java 17/Spring Boot Maven REST API using an
opt-in Google Gemini integration. Its source, documentation, tests, and evaluation
artifacts are under [Part-1B/](Part-1B/); see the
[Part-1B README](Part-1B/README.md) for offline verification and explicit real-evaluation
instructions.

The preserved final-submission report,
[evaluation-run-PASS.json](Part-1B/evidence/final-submission/evaluation-run-PASS.json),
records a genuine 95.45% aggregate PASS. It also records C08 and C09 semantic failures;
the aggregate passed the approved threshold, but not every semantic case passed. The
[evidence index](Part-1B/evidence/README.md) lists that report, historical runs, and
screenshots. No human ACCEPT/REJECT decision is implied by an automated PASS.

## Repository tooling

The shared Spec Kit integration and project constitution are at the repository root in
`.github/` and `.specify/`. Each assignment part remains a separate project.
