---
title: Check status
type: concept
summary: The outcome of one check after enforcement - PASS, WARN, FAIL or OFF - and the CheckResult record that carries it with the classified violations and housekeeping problems.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
  - docs/user-guide.md
  - docs/configuration.md
updated: 2026-12-11
---

# Check status

The *status* of a [check](check.md) is its overall result in one run, after its [severity](severity.md),
[suppressions](suppressions.md) and [baseline](baseline.md) have been applied. It is one of `PASS`, `WARN`, `FAIL`
and `OFF`, and it is held by the record `eu.keystoneqa.guard.enforcement.CheckResult` together with the classified
violations. The result is written to `checks/<check-id>.json` and rendered in the [guard report](../entities/guard-report.md).

## Definition

| Status | When | Effect |
|---|---|---|
| `PASS` | No new violation and nothing stale, expired or unused. Baselined and suppressed violations may exist. | The test passes. |
| `WARN` | Problems found, severity `warn`. | The test passes; the engine logs the problems as a warning. |
| `FAIL` | Problems found, severity `fail`. | The test fails with an `AssertionError`, and so the build. With `keystoneqa.guard.continue-on-failure=true` the test is skipped (aborted) with the failure message, logged at error level, and the build goes on; the result stays `FAIL` in the report. |
| `OFF` | Severity `off`; the check did not run. | The test is skipped. |

"Problems" are counted by `CheckResult.problems()`: new violations + stale baseline entries + expired suppressions +
unused suppressions ([housekeeping problems](housekeeping-problems.md)).

## How the project uses it

### CheckResult fields

| Field | Meaning |
|---|---|
| `check` | Check id. |
| `severity` | Configured severity. |
| `status` | `PASS`, `WARN`, `FAIL` or `OFF`. |
| `evaluatedAt` | ISO timestamp with offset, seconds precision. |
| `violations` | New violations: neither suppressed nor in the baseline. |
| `baselined` | Violations accepted by the baseline (existing debt). |
| `suppressed` | Violations accepted by a suppression, each followed by `<- suppressed by <suppression>`. |
| `staleBaseline` | Baseline entries that no longer occur. |
| `expiredSuppressions` | Suppressions of this check whose `until` date has passed. |
| `unusedSuppressions` | Active suppressions of this check that matched no violation. |
| `baselineUpdated` | `true` when this run rewrote the check's baseline section. |

Helpers: `off(check, evaluatedAt)` builds an `OFF` result with empty lists; `withBaselineUpdated()` marks a
regeneration run; `found()` counts new + baselined + suppressed violations; `describeProblems()` builds the failure
message ([`CheckResult.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java)).

### How the status is computed

`GuardEnforcer.evaluate` ([`GuardEnforcer.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java)):

1. Severity `off` returns `OFF` immediately.
2. Violations are deduplicated by [key](violation-identity.md).
3. The check's suppressions are split into expired (`until` before today) and active.
4. Each violation goes to exactly one bucket: suppressed (first active suppression whose `match` is found in the key),
   else baselined (key in the baseline), else new.
5. Stale entries are baseline keys with no current violation; unused suppressions are active ones that matched nothing.
6. No problems: `PASS`; otherwise `FAIL` under `fail`, `WARN` under `warn`.

### Failure message and log line

`describeProblems()` lists up to four sections, each with what to do
([user guide §7](../../docs/user-guide.md#7-reading-a-failure)):

```
N new violation(s) - fix them, or accept them with a suppression in keystoneqa-guards.yml:
N baseline entr(ies) no longer occur - remove them from keystoneqa-guards-baseline.yml (or rerun with -Dkeystoneqa.guard.baseline.update=true):
N suppression(s) expired - fix the violation, or renew the suppression with a new until date:
N suppression(s) match nothing - remove them from keystoneqa-guards.yml:
```

The engine prefixes it with `<check> (severity fail in <rules file>, report: <path to report.html>)`. Every check also
logs one summary line, even when it passes:

```
features.tag-taxonomy: FAIL (severity fail) - 2 new, 0 baselined, 0 suppressed, 0 stale baseline, 0 expired / 0 unused suppressions
```

### In the report

`report.md` and `report.html` show the status per check; `report.md` counts them (`Checks: 39 - {PASS=35, FAIL=4}`).
A check that did not run in this build (for example because of `-Dtest`) keeps its previous JSON file, status and
timestamp until `mvn clean` ([user guide §12](../../docs/user-guide.md#12-the-guard-report)).

## Examples

```json
{
  "check" : "steps.coverage",
  "severity" : "fail",
  "status" : "FAIL",
  "evaluatedAt" : "2026-12-07T23:06:29+01:00",
  "violations" : [ "features/Checkout/PayOrder.feature:6 Scenario 'Customer pays': undefined step \"When the customer pays by card\"" ],
  "baselined" : [ ],
  "suppressed" : [ ],
  "staleBaseline" : [ ],
  "expiredSuppressions" : [ ],
  "unusedSuppressions" : [ ],
  "baselineUpdated" : false
}
```

## See also

- [Severity](severity.md)
- [Housekeeping problems](housekeeping-problems.md)
- [Enforcement](../entities/enforcement.md)
- [Guard report](../entities/guard-report.md)
