---
title: Team practices
type: concept
summary: The documented working agreements around the guards - review the rules file like code, off is a team decision, fix over suppress over baseline, short expiries, remove stale entries, run mvn test before pushing.
sources:
  - docs/user-guide.md
  - PLANS.md
updated: 2026-12-09
---

# Team practices

The library enforces conventions; the practices below, from [user guide §14](../../docs/user-guide.md#14-team-practices),
keep the enforcement itself from being weakened silently.

## Practices

| Practice | Why, per the guide |
|---|---|
| **Treat `keystoneqa-guards.yml` like code.** Severities, taxonomy and suppressions go through review; a CODEOWNERS entry for the file makes this explicit. | The [rules file](../entities/rules-file.md) decides what the guards accept. |
| **`off` is a team decision.** | An `off` check is visible as a skipped test that names the setting ([check status](check-status.md)). |
| **Prefer fixing over suppressing, and suppressing over baselining** once a check is in place. | The [baseline](baseline.md) is for debt that existed when a check was introduced. |
| **Keep `until` short** (weeks, not years). | "A renewed suppression is a conscious decision; a forgotten one fails" ([suppressions](suppressions.md)). |
| **Remove stale entries in the same merge request** that fixed them. | The guard reports which entries are stale ([housekeeping problems](housekeeping-problems.md)). |
| **Run `mvn test` before pushing.** | The guards take seconds and need no environment. |

## Handling a violation

In order of preference ([user guide §8](../../docs/user-guide.md#8-dealing-with-violations)):

| Option | When |
|---|---|
| Fix it | Almost always. |
| Change the rules | The convention is wrong or incomplete for the whole project; review the change like code. |
| Suppress it | A specific, known exception with an owner and an end date. |
| Baseline it | Existing debt when a check is introduced, too much to fix at once. |
| Warn | To see the size of a problem before enforcing it. |
| Switch off | The check does not apply to the project at all. |

When several apply to one violation: suppressed > baselined > new.

## Planned outside the library

The roadmap lists two related items that belong in the project template and CI rather than in the library; neither is
implemented ([PLANS §8](../../PLANS.md#8-outside-keystoneqa-guard), [roadmap](roadmap.md)):

- **CODEOWNERS** - `keystoneqa-guards.yml` and the baseline require QA-lead approval, "so guards are not weakened
  silently".
- **Guard-config change policy** - a merge request that adds suppressions, raises the baseline or lowers a severity
  gets a label and a required reviewer.

## See also

- [Adoption](adoption.md)
- [Ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)
- [CI integration](ci-integration.md)
- [Suppressions](suppressions.md)
