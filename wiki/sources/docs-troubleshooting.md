---
title: Troubleshooting
type: source
summary: Symptom and message tables for guards that do not run, do not run first or run twice, rejected configuration, missing setup, surprising check results, baseline, suppressions and the report.
sources:
  - docs/troubleshooting.md
updated: 2026-12-11
---

# Troubleshooting

[`docs/troubleshooting.md`](../../docs/troubleshooting.md) is organised by symptom and exact message, each with its
cause and fix. Installation problems (artifact not found, JDK version, JUnit versions) are left to the
[installation manual](docs-installation.md); Maven Central needs no account or token.

## Summary

| Section | What it covers | Wiki pages |
|---|---|---|
| [The guards do not run](../../docs/troubleshooting.md#the-guards-do-not-run) | No `Keystone*Guard` tests in the Maven output (in the IDE: no *keystoneQA Guard: ...* entries) because the dependency is missing or `keystoneqa.guard.enabled=false`; only some guards run because there are no feature files or no compiled tests; `-Dtest` filtering; `-Dtest='Keystone*'` running nothing; `@Suite` runners and single IDE methods; Gradle ignoring `-D` | [Guard engine](../entities/guard-engine.md), [Surefire test filter](../entities/surefire-test-filter.md), [Surefire `-Dtest` with guard names only](../gotchas/surefire-dtest-guard-names-only.md), [Cucumber suite leaves out the guards](../gotchas/cucumber-suite-leaves-out-guards.md), [Gradle ignores command-line properties](../gotchas/gradle-ignores-command-line-properties.md) |
| [The guards do not run first](../../docs/troubleshooting.md#the-guards-do-not-run-first) | Order of engines in one execution; `default-test` skipped as "already been run for this configuration"; `No tests matching pattern` with `-Dtest` | [Guard ordering](../concepts/guard-ordering.md), [Surefire checksum collision](../gotchas/surefire-checksum-collision.md), [test selection in the guards-first setup](../gotchas/guards-first-dtest-no-tests-matching.md) |
| [The guards run twice](../../docs/troubleshooting.md#the-guards-run-twice) | Surefire and Failsafe both run all engines | [Failsafe runs the guards twice](../gotchas/failsafe-runs-guards-twice.md) |
| [The configuration is rejected](../../docs/troubleshooting.md#the-configuration-is-rejected) | Every check fails with the same message naming the YAML path or line: unquoted `@` tags, unknown keys, bad severities, duplicate keys, bad suppressions, inconsistent taxonomy, missing rules file | [Guard config](../entities/guard-config.md), [Unquoted tags in YAML](../gotchas/yaml-unquoted-tags.md), [suppressions](../concepts/suppressions.md) |
| [Missing setup](../../docs/troubleshooting.md#missing-setup) | No glue, no Cucumber, configured directories that do not exist | [Guard settings](../entities/guard-settings.md), [Cucumber optional](../decisions/cucumber-optional.md) |
| [Unexpected check results](../../docs/troubleshooting.md#unexpected-check-results) | `steps.*` and the dry-run location, sources outside `src/test/java`, non-English features, banned phrases, inactive `references.*` conventions, computed resource paths, architecture package patterns, tags on `Examples` blocks | [Feature guard](../entities/feature-guard.md), [Gherkin guard](../entities/gherkin-guard.md), [Reference guard](../entities/reference-guard.md), [Architecture guard](../entities/architecture-guard.md) |
| [Baseline and suppressions](../../docs/troubleshooting.md#baseline-and-suppressions) | Stale baseline entries, reviewing a regenerated baseline, unknown check ids (regenerating drops their sections; an invalid-YAML baseline is deleted first), suppressions that do not apply or match nothing, baselined and suppressed at once | [Baseline](../concepts/baseline.md), [suppressions](../concepts/suppressions.md), [housekeeping problems](../concepts/housekeeping-problems.md), [violation identity](../concepts/violation-identity.md) |
| [The report](../../docs/troubleshooting.md#the-report) | A check that did not run still in the report; where the report is | [Guard report](../entities/guard-report.md), [stale check results in the report](../gotchas/report-shows-stale-check-results.md) |
| [Still stuck](../../docs/troubleshooting.md#still-stuck) | SLF4J summary line per check, running in the IDE (the guards appear as *keystoneQA Guard: features*, *gherkin*, *references*, *architecture* and *code*, their display names, while Maven prints the class names such as `KeystoneFeatureGuard`; one test per check), opening an issue or a discussion | [Community files](community-files.md) |

## Key points

- Configuration errors fail every check with the same message instead of breaking the engine, consistent with the
  development rule that the engine must not fail discovery ([development guide](docs-development.md)).
- The guards are contributed only when there is something to check: no `.feature` file in the features directory
  means only the architecture and code guards (plus the reference guard when `src/test/resources/environments`
  exists); no `target/test-classes` means only the feature, Gherkin and reference
  guards.
- A baseline with an unknown check id fails every check with `Invalid <baseline file>: unknown check(s) [...]`.
  Regenerating with `-Dkeystoneqa.guard.baseline.update=true` drops the sections of unknown checks (logged as a
  warning) and records the current violations under the current ids; review the diff. A baseline that is not valid
  YAML has to be deleted first, then regenerated ([baseline file](../entities/baseline-file.md)).
- When a violation is both baselined and suppressed, the suppression wins and the baseline entry is not stale.
- The suppression key is the violation text without line numbers and with whitespace collapsed
  ([violation identity](../concepts/violation-identity.md)).
- The summary line each check logs through SLF4J is only visible when the project has an SLF4J binding, because the
  library adds no logging backend ([pom](pom.md)).

## Pages fed

The gotcha pages listed above, [guard ordering](../concepts/guard-ordering.md),
[guards-first Surefire execution](../decisions/guards-first-surefire-execution.md), and the guard, configuration and
report pages named in the table.

## See also

- [Installation manual](docs-installation.md)
- [Checks reference](docs-checks.md)
- [Configuration reference](docs-configuration.md)
