---
title: Enforcement
type: entity
summary: Enforcement (engine) and GuardEnforcer (enforcement package) apply severity, suppressions and the baseline to a check's violations, write the report and pass, skip or fail the check's test.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java
  - src/main/java/eu/keystoneqa/guard/enforcement/Baseline.java
  - src/main/java/eu/keystoneqa/guard/enforcement/package-info.java
  - docs/user-guide.md
  - docs/troubleshooting.md
updated: 2026-12-11
---

# Enforcement

Enforcement is what happens to the violations a check finds. It has two parts. `GuardEnforcer` in
`eu.keystoneqa.guard.enforcement` is public, pure logic without I/O: it sorts the violations of one check into new,
baselined and suppressed, finds the housekeeping problems and computes the [check status](../concepts/check-status.md).
`Enforcement` in `eu.keystoneqa.guard.engine` is package-private and wires it to the run: it reads the
[severity](../concepts/severity.md) from the [guard config](guard-config.md), loads (or regenerates) the
[baseline file](baseline-file.md), writes the [guard report](guard-report.md), logs a summary and finally lets the
check's test pass, skip or fail. Every guard group calls `Enforcement.enforce(settings, checkId, violations)` from
its `run` method.

## `Enforcement.enforce`

1. Read the check's severity from `keystoneqa-guards.yml` and create a `GuardReport` for the report directory with a
   [violation locator](violation-locator.md).
2. **Severity `off`:** write an `OFF` result to the report and throw `TestAbortedException` (`<check> is off in
   <config resource>`). The violation supplier is never called, so the check does no work. The engine reports the
   test as aborted (skipped).
3. Load the baseline file. In a normal run, a section for a check id that the configuration does not know fails with
   `IllegalStateException` (`Invalid <file>: unknown check(s) [...] (known: [...]) - regenerate it with
   -Dkeystoneqa.guard.baseline.update=true`): a renamed or removed check would otherwise make its debt disappear
   silently. With `keystoneqa.guard.baseline.update=true` such sections are dropped instead, with a warning
   (`<file>: dropping the baseline sections of unknown check(s) [...]`), so the removal shows in the diff.
4. Compute the violations (the check itself) and evaluate them with `GuardEnforcer`, using the suppressions of the
   configuration and today's date.
5. **Baseline update** (`keystoneqa.guard.baseline.update=true`): re-read the baseline file (other checks of the run
   may have rewritten their sections; unknown sections are dropped again), replace this check's section with `GuardEnforcer.baselineKeys(result)`, save
   the file, evaluate again against the new baseline, mark the result `baselineUpdated` and log
   `<check>: baseline regenerated with N entr(ies) in <file>`.
6. Write the result to the report.
7. Log one summary line through SLF4J: `<check>: <STATUS> (severity <s>) - n new, n baselined, n suppressed, n stale
   baseline, n expired / n unused suppressions`. Status `WARN` is logged at warn level with the problem description
   appended; other statuses at info level.
8. **Status `FAIL`:** throw an `AssertionError` with the message
   `<check> (severity fail in <config resource>, report: <absolute path of report.html>)` followed by
   `CheckResult.describeProblems()`. With `keystoneqa.guard.continue-on-failure=true` the same message is logged at
   error level and thrown as `TestAbortedException` (prefixed `FAILED, not failing the build because
   keystoneqa.guard.continue-on-failure=true: `), so the test is skipped and the build continues; the report already
   holds the `FAIL` result.

`PASS` and `WARN` return normally, so the test passes. The user guide shows the resulting Surefire output
([user guide 7](../../docs/user-guide.md#7-reading-a-failure)); the summary line is visible only when the project has
an SLF4J binding ([troubleshooting](../../docs/troubleshooting.md#still-stuck)).

## `GuardEnforcer.evaluate`

Input: check id, severity, raw violations. Severity `off` returns an `OFF` result directly.

- **Identity.** Every violation is reduced to its key with `GuardEnforcer.key(violation)`: line numbers after
  `.feature`, `.java`, `.kt`, `.groovy` and `.scala` are removed and whitespace is collapsed. Violations with the same
  key count once. See [violation identity](../concepts/violation-identity.md).
- **Suppressions.** The [suppressions](../concepts/suppressions.md) of this check are split into expired (`until`
  before today) and active.
- **Buckets**, in order of precedence: *suppressed* (the key matches an active suppression's pattern; the violation is
  recorded with `<- suppressed by <suppression>`), *baselined* (the key is in the baseline section of the check),
  *new* (everything else).
- **[Housekeeping problems](../concepts/housekeeping-problems.md):** baseline keys that no longer occur (stale),
  expired suppressions, and active suppressions that matched nothing (unused).
- **Status:** problems = new + stale + expired + unused. No problems gives `PASS`; otherwise `FAIL` under severity
  `fail` and `WARN` under `warn`.

`baselineKeys(result)` returns the keys of the new and baselined violations, so a regenerated baseline holds every
violation that is not suppressed. After regeneration the new violations become baselined and the stale entries
disappear; only expired or unused suppressions can still make the check fail or warn.

## `CheckResult`

The public record returned by `evaluate` and stored as `checks/<check>.json`: `check`, `severity`, `status`,
`evaluatedAt` (ISO timestamp without fractions), `violations` (new), `baselined`, `suppressed`, `staleBaseline`,
`expiredSuppressions`, `unusedSuppressions`, `baselineUpdated`. `problems()` counts what fails or warns, `found()`
counts new, baselined and suppressed violations. `describeProblems()` produces the up to four sections of the failure
message, each with what to do:

| Section | Advice |
|---|---|
| `N new violation(s)` | fix them, or accept them with a suppression in keystoneqa-guards.yml |
| `N baseline entr(ies) no longer occur` | remove them from keystoneqa-guards-baseline.yml (or rerun with `-Dkeystoneqa.guard.baseline.update=true`) |
| `N suppression(s) expired` | fix the violation, or renew the suppression with a new until date |
| `N suppression(s) match nothing` | remove them from keystoneqa-guards.yml |

The statuses are described on [check status](../concepts/check-status.md).

## Where in the code

- [`engine/Enforcement.java`](../../src/main/java/eu/keystoneqa/guard/engine/Enforcement.java)
- [`enforcement/GuardEnforcer.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java)
- [`enforcement/CheckResult.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java)
- [`enforcement/Baseline.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/Baseline.java), described on
  [baseline file](baseline-file.md)

## See also

- [Check run pipeline](../concepts/check-run-pipeline.md)
- [Baseline](../concepts/baseline.md)
- [Suppressions](../concepts/suppressions.md)
- [Check status](../concepts/check-status.md)
- [Guard report](guard-report.md)
- [Ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)
