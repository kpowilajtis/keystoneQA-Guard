---
title: SARIF report
type: entity
summary: SarifReport renders the new violations of every check that ran as a SARIF 2.1.0 log (report.sarif) with file, line and a line-independent fingerprint for code scanning tools.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/SarifReport.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - docs/user-guide.md
  - docs/installation.md
  - PLANS.md
updated: 2026-12-09
---

# SARIF report

`SarifReport` (public, in `eu.keystoneqa.guard.enforcement`) renders guard results as a SARIF 2.1.0 log, the format
read by GitHub code scanning, GitLab, Azure DevOps and most IDEs. The [guard report](guard-report.md) writes it to
`report.sarif` in the report directory after every check. Uploading it to code scanning shows the violations inline
in pull requests ([installation 9](../../docs/installation.md#9-ci-pipeline), [CI integration](../concepts/ci-integration.md)).
The roadmap's "JUnit XML / SARIF output" item is marked as implemented for SARIF; JUnit XML comes from Surefire
([plans 7](../../PLANS.md#7-report-and-feedback-improvements)).

## Content

| SARIF element | Value |
|---|---|
| `$schema`, `version` | `https://json.schemastore.org/sarif-2.1.0.json`, `2.1.0` |
| `runs[0].tool.driver` | name `KeystoneQA Guard`, `informationUri` the GitHub repository, `version` the jar's `Implementation-Version` when present |
| rules | one per check that ran (status not `OFF`), sorted by id: `id` and `name` the check id, `helpUri` the check's section of [`docs/checks.md`](../../docs/checks.md) (anchor = check id without dots), default level |
| results | one per **new** violation; baselined and suppressed violations are left out |
| `level` | `error` for severity `fail`, `warning` for severity `warn` |
| `message.text` | the violation text |
| `locations` | from the [violation locator](violation-locator.md): `artifactLocation.uri` relative to the project directory, `region.startLine` when the line is known; no location when the locator finds nothing |
| `partialFingerprints` | `keystoneqaGuard/v1`: `<check>:<GuardEnforcer.key(violation)>` |

The fingerprint is the [baseline](../concepts/baseline.md) key without line numbers, so a code scanning tool
recognises a violation that only moved to another line ([violation identity](../concepts/violation-identity.md)).

Housekeeping problems (stale baseline entries, expired and unused suppressions) are not SARIF results: the renderer
only iterates over `violations()`.

## Where in the code

[`SarifReport.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/SarifReport.java). The nested record
`SarifReport.Location(uri, line)` is also the type the HTML report uses for file links. `CHECKS_DOC` holds the
checks reference URL used by both reports.

## See also

- [Guard report](guard-report.md)
- [Violation locator](violation-locator.md)
- [Violation identity](../concepts/violation-identity.md)
- [CI integration](../concepts/ci-integration.md)
- [HTML report](html-report.md)
