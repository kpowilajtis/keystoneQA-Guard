---
title: CI integration
type: concept
summary: How consumer projects run the guards in CI; nothing to change for them to run, plus collecting the HTML, Markdown, SARIF and JUnit outputs.
sources:
  - docs/installation.md
  - docs/troubleshooting.md
  - README.md
  - docs/configuration.md
updated: 2026-12-11
---

# CI integration

CI integration is how a project that uses `keystoneqa-guard` gets the guards' results into its pipeline. The guards
need no pipeline change to run: they are part of `mvn test` or `mvn verify`, and a violation fails the job like a
failing test. What a pipeline adds is the collection of the reports
([installation 9](../../docs/installation.md#9-ci-pipeline)). The library's own CI is described on
[CI workflows](../sources/ci-workflows.md).

## Definition

Outputs in `target/keystoneqa-guards/` (Gradle: `build/keystoneqa-guards/`, or `keystoneqa.guard.report-dir`),
written after every run, passed or failed:

| Output | Use in CI | Page |
|---|---|---|
| `report.html` | Self-contained page with every check and its violations; publish as a pipeline artifact | [HTML report](../entities/html-report.md) |
| `report.md` | Summary of every check; post as a pull request comment | [Guard report](../entities/guard-report.md) |
| `report.sarif` | New violations with file and line in SARIF 2.1.0; inline annotations in GitHub code scanning, GitLab, Azure DevOps and IDEs | [SARIF report](../entities/sarif-report.md) |
| `checks/<check>.json` | One machine-readable result per check, for dashboards | [Guard report](../entities/guard-report.md) |
| Surefire JUnit XML | Each guard as a test class, each check as a test; shows failing checks in the pull or merge request test view | [Guard engine](../entities/guard-engine.md) |

## How the project uses it

**GitHub Actions** (documented example): `mvn -B verify`, then `github/codeql-action/upload-sarif` with
`sarif_file: target/keystoneqa-guards/report.sarif` and a `keystoneqa-guard` category, and
`actions/upload-artifact` for `target/keystoneqa-guards/`. Both upload steps use `if: always()` so they also run
when a guard fails. The job needs `security-events: write`. Code scanning is free for public repositories; private
repositories need GitHub Advanced Security, otherwise keep the artifact and open `report.html`.

**GitLab CI** (documented example): `mvn --batch-mode verify` in a Maven 3.9 / Temurin 21 image, artifacts
`when: always` with `target/keystoneqa-guards/` exposed as `keystoneqa guard report`, and `reports: junit:
target/surefire-reports/TEST-*.xml` so the guards appear in the merge request test widget.

Rules:

- **Guards first changes the report path.** With the guards in their own Surefire execution their JUnit XML is in
  `target/surefire-reports/keystoneqa-guards/`; collect `target/surefire-reports/**/TEST-*.xml`
  ([guard ordering](guard-ordering.md)).
- **Never update the baseline in CI.** `-Dkeystoneqa.guard.baseline.update=true` is a reviewed change made on a
  developer machine ([baseline](baseline.md)).
- **continue-on-failure hides failures from the job.** With `keystoneqa.guard.continue-on-failure=true` a failing
  check is a skipped test and the job does not fail on it; the failure is only in the log (error level) and in the
  guard reports, which still show it as failed ([configuration reference](../../docs/configuration.md#base-properties)).
- **Failsafe** runs the guards a second time in `mvn verify` unless switched off for Failsafe
  ([Failsafe runs the guards twice](../gotchas/failsafe-runs-guards-twice.md)).
- **Stale results.** The report is built from `checks/*.json`, which survive until `mvn clean`; in a workspace that
  was not cleaned, the report can show results of checks that did not run in this build
  ([stale check results](../gotchas/report-shows-stale-check-results.md)).

## Examples

The SARIF paths are relative to the project, and the HTML links relative to the report; the `cucumber-drifting`
integration test checks both ([integration tests](../sources/integration-tests.md)).

## See also

- [Guard report](../entities/guard-report.md)
- [SARIF report](../entities/sarif-report.md)
- [Guard ordering](guard-ordering.md)
- [Installation manual](../sources/docs-installation.md)
