---
title: Guard report
type: entity
summary: GuardReport writes the report directory (checks/*.json, report.md, report.html, report.sarif) and rebuilds the summaries from all JSON results after every check.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java
  - src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
  - docs/user-guide.md
  - docs/troubleshooting.md
  - docs/installation.md
updated: 2026-12-09
---

# Guard report

`GuardReport` (public, in `eu.keystoneqa.guard.enforcement`) writes the guard report: one JSON file per check plus
three summaries of all checks, a Markdown file, an [HTML page](html-report.md) and a [SARIF log](sarif-report.md).
[Enforcement](enforcement.md) calls `write(result)` after every check, whatever its status, including checks that are
`off`. The directory is `keystoneqa.guard.report-dir`, by default `target/keystoneqa-guards` (Gradle:
`build/keystoneqa-guards`), see [guard settings](guard-settings.md).

## Files

```
target/keystoneqa-guards/
  report.html              every check with its violations, for people
  report.md                summary table + details of every check that found something
  report.sarif             new violations as SARIF 2.1.0
  checks/<check-id>.json   one CheckResult per check, machine-readable
```

| File | Written by | Use ([user guide 12](../../docs/user-guide.md#12-the-guard-report), [installation 9](../../docs/installation.md#9-ci-pipeline)) |
|---|---|---|
| `checks/<check-id>.json` | `GuardReport.write`, Jackson, indented | dashboards, charting the debt over time |
| `report.md` | `GuardReport.render` | attach to or post on pull and merge requests |
| `report.html` | [`HtmlReport`](html-report.md) | open locally or as a CI artifact |
| `report.sarif` | [`SarifReport`](sarif-report.md) | upload to GitHub code scanning and other SARIF tools |

The JSON file holds every field of `CheckResult`: `check`, `severity`, `status`, `evaluatedAt`, `violations`,
`baselined`, `suppressed`, `staleBaseline`, `expiredSuppressions`, `unusedSuppressions`, `baselineUpdated` (see
[check status](../concepts/check-status.md)). Unknown properties are ignored when the files are read back.

## Behaviour

- **Rebuilt after every check.** `write` saves the check's JSON file, reads every `*.json` in `checks/`, and rewrites
  `report.md`, `report.sarif` and `report.html` from all of them. The summaries are therefore complete after the last
  check, whatever the execution order, and exist even when a check fails.
- **Stale results.** A check that did not run in this build (for example because of `-Dtest`) keeps its old JSON file,
  so it stays in the report with its old result and timestamp until `mvn clean`. The *Evaluated* column shows it
  ([troubleshooting](../../docs/troubleshooting.md#the-report)).
- **Thread safety.** The rewrite happens under one static lock; the code comment says guards may run in parallel JUnit
  threads.
- **Errors.** An I/O failure throws `UncheckedIOException` (`Cannot write the KeystoneQA guard report to <dir>`),
  which fails the check.
- **File links.** For the HTML page, locations from the [violation locator](violation-locator.md) are turned into
  links relative to the report directory, URI-encoded, so they survive moving the project; when that fails, an
  absolute `file:` URI is used. Without a project directory there are no links.

## `report.md`

```
# KeystoneQA guard report

Checks: 39 - {PASS=35, FAIL=4}

| Check | Severity | Status | New | Baselined | Suppressed | Stale baseline | Expired / unused suppressions | Evaluated |
```

Checks are sorted by id. After the table, every check that found something or has a problem gets a section ``## `<check>` - <STATUS>`` (with "(baseline regenerated in this run)" when applicable) and lists, each with a count:
new violations, stale baseline entries (remove them), expired suppressions, unused suppressions, suppressed, and
baselined (existing debt). Items are Markdown code spans, with backticks replaced by `'`, so ArchUnit's
`<generic>` and `<class>` names stay visible.

## Where in the code

[`GuardReport.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java). Constructors: `(dir)`
(SARIF without locations), `(dir, locator)` (no HTML links), `(dir, projectDir, locator)` (used by the engine).
`render(results)` is the static Markdown renderer.

## See also

- [HTML report](html-report.md)
- [SARIF report](sarif-report.md)
- [Enforcement](enforcement.md)
- [Check run pipeline](../concepts/check-run-pipeline.md)
- [CI integration](../concepts/ci-integration.md)
