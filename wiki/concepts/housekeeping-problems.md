---
title: Housekeeping problems
type: concept
summary: Problems that are not violations - stale baseline entries, expired suppressions and unused suppressions - which fail a check under fail so the baseline and suppressions stay current.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java
  - docs/user-guide.md
  - docs/configuration.md
updated: 2026-12-09
---

# Housekeeping problems

Besides new violations, a [check](check.md) can fail for three reasons that concern the bookkeeping around it rather
than the code under test: a [baseline](baseline.md) entry that no longer occurs, a [suppression](suppressions.md)
whose `until` date has passed, and a suppression that matches nothing. The HTML report calls them *housekeeping
problems* ([user guide §12](../../docs/user-guide.md#12-the-guard-report)). They count as problems exactly like new
violations: they fail the check under severity `fail` and are reported under `warn`
([severity values](../../docs/configuration.md#severity-values)).

## Definition

| Problem | `CheckResult` field | Arises when | Resolve by |
|---|---|---|---|
| Stale baseline entry | `staleBaseline` | A baseline key of the check matches no current violation (the debt was fixed, or the key changed). | Deleting the line from the [baseline file](../entities/baseline-file.md), or regenerating it. |
| Expired suppression | `expiredSuppressions` | Today is after the suppression's `until` date. | Fixing the violation, or renewing `until` in a reviewed change. |
| Unused suppression | `unusedSuppressions` | An active suppression of the check matches no violation. | Removing the suppression. |

`CheckResult.problems()` = new violations + stale entries + expired + unused
([`CheckResult.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java)).

## How the project uses it

The point is that accepted debt cannot quietly outlive its reason:

- a stale entry fails so that "fixed debt cannot come back unnoticed" and the baseline only shrinks
  ([user guide §9](../../docs/user-guide.md#9-the-baseline));
- an expired suppression fails so that a temporary exception is either fixed or consciously renewed;
- an unused suppression fails so that exceptions do not pile up after the violation is gone.

Details from [`GuardEnforcer.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java):

- An expired suppression is not counted as unused as well.
- A violation that is both suppressed and baselined keeps its baseline entry from being stale.
- Checks with severity `off` are not evaluated, so they report no housekeeping problems.
- Regenerating the baseline clears stale entries but not expired or unused suppressions.

### Messages

Each problem kind is a section of the failure message, with what to do
([user guide §7](../../docs/user-guide.md#7-reading-a-failure)):

| Section | Meaning |
|---|---|
| `N baseline entr(ies) no longer occur - remove them ...` | Debt that was fixed. "Good news, but the baseline must shrink with it." |
| `N suppression(s) expired - fix the violation, or renew the suppression ...` | The `until` date has passed. |
| `N suppression(s) match nothing - remove them ...` | The suppression no longer matches any violation. |

The summary log line counts them: `... 0 stale baseline, 0 expired / 0 unused suppressions`. The report lists them per
check and counts them in its summary, and `report.md` has the columns *Stale baseline* and *Expired / unused
suppressions* ([guard report](../entities/guard-report.md), [HTML report](../entities/html-report.md)).

### Team habit

"Remove stale entries in the same merge request that fixed them. The guard tells you which"
([team practices](team-practices.md)).

## Examples

```
features.tag-taxonomy: FAIL (severity fail) - 0 new, 3 baselined, 0 suppressed, 1 stale baseline, 0 expired / 0 unused suppressions
```

Here nothing new was found, yet the check fails because one baseline entry is stale.

## See also

- [Baseline](baseline.md)
- [Suppressions](suppressions.md)
- [Check status](check-status.md)
