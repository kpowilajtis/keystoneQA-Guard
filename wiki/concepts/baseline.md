---
title: Baseline
type: concept
summary: The ratchet that lets a check be enforced on a suite that does not comply yet - existing violations are accepted, new ones fail, and fixed ones must leave the generated baseline, which can only shrink.
sources:
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/enforcement/Baseline.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
  - PLANS.md
updated: 2026-12-11
---

# Baseline

The *baseline* is "the ratchet that lets you introduce a check on a suite that does not comply yet: what exists is
accepted, nothing new may be added, and the file can only shrink" ([user guide §9](../../docs/user-guide.md#9-the-baseline)).
It is a generated list of the [keys](violation-identity.md) of today's violations, per [check](check.md), stored in
the [baseline file](../entities/baseline-file.md) and committed. Baselined violations do not fail the build; new
violations do; and a baseline entry whose violation was fixed fails the check until it is removed.

## Definition

- **Baselined violation:** its key is in the baseline section of its check, and no active suppression matches it.
  It is listed in the report under *Baselined (existing debt)* and does not fail the build.
- **Stale entry:** a key in the baseline that no current violation has. It is a
  [housekeeping problem](housekeeping-problems.md) and fails the check under `fail`
  (`N baseline entr(ies) no longer occur`). "This keeps the baseline honest: fixed debt cannot come back unnoticed."
- **Precedence:** suppressed > baselined > new. A violation that is both baselined and suppressed counts as suppressed,
  and its baseline entry is not stale.

## How the project uses it

### Generating and updating

```
mvn test -Dkeystoneqa.guard.baseline.update=true
```

For each check that runs, this records every violation that is not suppressed and removes entries that no longer
occur; checks that pass leave the file, and an empty baseline is deleted. The resulting diff must be reviewed before
it is committed: "the baseline must only grow when the team decided to accept more debt"
([user guide §9](../../docs/user-guide.md#9-the-baseline)). The mechanics are on the
[baseline file](../entities/baseline-file.md#use-during-a-run) page.

Rules from the user guide:

- Never generate the baseline in CI; it is a reviewed change.
- Delete a stale entry, or regenerate the file, in the same merge request that fixed the violation
  ([team practices](team-practices.md)).
- A baseline section for an unknown check id (a renamed or removed check) fails every check in a normal run.
  `-Dkeystoneqa.guard.baseline.update=true` drops such sections (with a warning in the log) and records the current
  violations under the current ids; review the diff. A baseline that is not valid YAML cannot be regenerated: delete
  it, then regenerate
  ([baseline file](../entities/baseline-file.md#use-during-a-run), [user guide §9](../../docs/user-guide.md#9-the-baseline)).

### Baseline or suppression?

| | Baseline | [Suppression](suppressions.md) |
|---|---|---|
| Written by | the guards (`baseline.update`) | a person, in `keystoneqa-guards.yml` |
| Granularity | every unsuppressed violation of a check, by exact key | a regex over keys, one or many violations |
| Owner, reason, ticket | none ("anonymous existing debt") | required |
| Ends | when the violation is fixed (then it must be removed) | on its `until` date, or when unused |
| Use for | existing debt when a check is introduced | a specific, deliberate decision that someone owns |

Source: [user guide §10](../../docs/user-guide.md#10-suppressions). Once a check is in place, the guide prefers fixing
over suppressing, and suppressing over baselining ([user guide §14](../../docs/user-guide.md#14-team-practices)).

### Role in adoption

The baseline is the "freeze" step of [adoption](adoption.md): set checks back to `fail`, generate the baseline, merge
it; from then on new drift fails the build. The project is done "when the baseline file is gone". The roadmap makes
this the default way to adopt new checks: they ship as `fail`, and projects adopt them "with a baseline ... or with
suppressions, not by switching them off" ([PLANS.md](../../PLANS.md#rules-for-every-new-guard),
[ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)).

### Own checks

The same classes work for project checks: `new GuardEnforcer(suppressions, Baseline.load(file), LocalDate.now())`
with a separate file, because the guards' baseline rejects unknown check ids, and regenerating it would drop their
sections ([custom checks](custom-checks.md)).

### Reporting

The report counts baselined violations per check, and the user guide suggests tracking that number from
`checks/*.json` to see the trend ([user guide §11](../../docs/user-guide.md#11-adopting-the-guards-on-an-existing-suite)).
A baseline burn-down chart is a plan in the [roadmap](roadmap.md), not implemented.

## Examples

```yaml
features.tag-taxonomy:
  - "features/checkout/pay-order.feature Feature: unknown tag @smoke - use a tag of tags.groups in keystoneqa-guards.yml or add it there"
```

When the `@smoke` tag is removed from `pay-order.feature`, the next run reports
`1 baseline entr(ies) no longer occur - remove them from keystoneqa-guards-baseline.yml (or rerun with -Dkeystoneqa.guard.baseline.update=true)`
and fails until the line is deleted.

## See also

- [Baseline file](../entities/baseline-file.md)
- [Suppressions](suppressions.md)
- [Housekeeping problems](housekeeping-problems.md)
- [Ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)
