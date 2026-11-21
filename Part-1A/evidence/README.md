# Part-1A Evidence

The existing screenshots were preserved during the repository reorganization. They show:

- `01-maven-test-results.png` — Maven output with 23 tests and zero failures, errors, or skips.
- `02-maven-build-success.png` — Maven `BUILD SUCCESS` output.
- `03-setup-tasks.png` through `06-validation-and-harness-tasks.png` — completed task-list sections.
- `07-project-structure.png` — the project tree before reorganization.
- `08-application-running.png.png` — application startup output; the original filename is preserved.
- `09-equal-split-api-response.png` and `10-percentage-split-api-response.png` — successful API examples.
- `11-invalid-percentage-status.png` — invalid percentage request returning HTTP 400.
- `initial-generation/01-harness-failure.png` — failed SpotBugs run reporting six findings.
- `final-generation/01-final-harness-pass.png` — successful final harness run with 27 tests passing.

Harness runs are saved under `harness-runs/<run-id>/`. Some earlier runs have incomplete report
sets. The preserved failed run `20261118-132216/` and successful run `20261118-230232/` include
gate logs, Checkstyle and SpotBugs/FindSecBugs XML reports, copied Surefire reports, and
machine-readable and human-readable summaries. The completed `harness-log.md` records the
human ACCEPT decision. Existing screenshots remain unchanged. No Part-1B evidence is included.
