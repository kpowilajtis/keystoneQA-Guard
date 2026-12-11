---
title: Check
type: concept
summary: One rule of a guard, identified by an id such as features.tag-taxonomy; the id is derived from the YAML path of its severity and is used by suppressions, the baseline, the report and Surefire.
sources:
  - docs/configuration.md
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/config/GuardConfig.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
updated: 2026-12-09
---

# Check

A *check* is one rule of keystoneqa-guard, shown as one test of its guard. Each check has an id such as
`features.tag-taxonomy` or `architecture.no-thread-sleep`, a [severity](severity.md) in the
[rules file](../entities/rules-file.md), and produces a list of violations - one line of text per finding. There are
39 checks in five guards ([user guide §1](../../docs/user-guide.md#1-concepts),
[check ids](../../docs/configuration.md#check-ids)).

## Definition

| Term | Meaning |
|---|---|
| Guard | A group of related checks, shown as a test class (`KeystoneFeatureGuard`, ...). |
| Check | One rule, shown as a test of its guard, with an id. |
| Violation | One finding of a check, one line of text that starts with its location, for example `features/a.feature:2 Feature: unknown tag @smoke - ...`. |

## How the project uses it

### Check ids

The id is the YAML path of the check's severity, without the `rules` level of the architecture section.
`GuardConfig.checks()` builds the list by reflection: every component of type `Severity` in the section records
`features`, `steps`, `gherkin`, `references`, `architecture.rules` and `code` becomes `<section>.<kebab-case name>`
([guard config](../entities/guard-config.md#check-ids-and-severities)). Settings that are not severities
(`steps.max-statements`, `gherkin.banned-phrase-list`, ...) are not checks.

| Id prefix | Checks | Guard |
|---|---:|---|
| `features.` | 2 | [feature guard](../entities/feature-guard.md) |
| `steps.` | 6 | [feature guard](../entities/feature-guard.md) |
| `gherkin.` | 8 | [Gherkin guard](../entities/gherkin-guard.md) |
| `references.` | 8 | [reference guard](../entities/reference-guard.md) |
| `architecture.` | 8 | [architecture guard](../entities/architecture-guard.md) |
| `code.` | 7 | [code guard](../entities/code-guard.md) |

The prefix is the configuration section, not the guard: the `steps.*` checks run in the feature guard. Each check is
described in the [checks reference](../sources/docs-checks.md).

### Where ids appear

Check ids are "used in suppressions, in the baseline, in the report and as test names in the Surefire reports"
([configuration reference](../../docs/configuration.md#check-ids)):

- a [suppression](suppressions.md) names one check, and an unknown id fails every guard;
- the [baseline file](../entities/baseline-file.md) has one section per check id, and an unknown id fails every check;
- the [guard report](../entities/guard-report.md) writes `checks/<check-id>.json` and one row per check;
- Surefire prints `eu.keystoneqa.guard.engine.KeystoneFeatureGuard.features.tag-taxonomy` for a failing check
  ([user guide §7](../../docs/user-guide.md#7-reading-a-failure)).

### What happens to a check's violations

A check computes raw violations; [enforcement](../entities/enforcement.md) applies its severity, the
[suppressions](suppressions.md) and the [baseline](baseline.md), and the result gets a
[status](check-status.md). Only checks whose guard is contributed run at all: a project without feature files gets no
feature, Gherkin or reference checks ([check-run pipeline](check-run-pipeline.md)).

### Custom prefixes

Projects can write their own checks with the same machinery and any id, for example `project.feature-descriptions`
or `myteam.*`. Such ids are unknown to `keystoneqa-guards.yml`, so they cannot be configured or suppressed there and
need their own baseline file. When written to the same report directory, the HTML report gives a prefix that is not
one of the five guards a section of its own ([user guide §12](../../docs/user-guide.md#12-the-guard-report),
[custom checks](custom-checks.md)).

## Examples

```yaml
architecture:
  rules: { no-thread-sleep: warn }   # check id architecture.no-thread-sleep
steps: { coverage: off }             # check id steps.coverage
```

## See also

- [Severity](severity.md)
- [Check status](check-status.md)
- [Checks reference (source)](../sources/docs-checks.md)
- [Custom checks](custom-checks.md)
