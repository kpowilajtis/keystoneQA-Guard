---
title: Adoption
type: concept
summary: The documented five-step path for introducing the guards on an existing suite - measure with warn, fix the rules, freeze with a baseline, burn down, done when the baseline file is gone.
sources:
  - docs/user-guide.md
  - docs/configuration.md
  - src/main/java/eu/keystoneqa/guard/config/Severity.java
  - CHANGELOG.md
  - PLANS.md
updated: 2026-12-09
---

# Adoption

"A large suite will not pass all checks on the first run." The [user guide §11](../../docs/user-guide.md#11-adopting-the-guards-on-an-existing-suite)
describes how to introduce the guards in steps "without stopping delivery". The path uses three tools the library
provides: the `warn` [severity](severity.md), the [rules file](../entities/rules-file.md) and the
[baseline](baseline.md). The `Severity` javadoc gives the same path in short: a project starts a check at `warn`,
switches it to `fail` with a baseline of today's violations, and works the baseline down to zero.

## Steps

| Step | What to do | Result |
|---|---|---|
| 1. **Measure** | Set every check to `warn` and run `mvn test`; read `target/keystoneqa-guards/report.html`. | Nothing fails; the [guard report](../entities/guard-report.md) shows what each check finds. |
| 2. **Fix the rules** | Complete the [tag taxonomy](tag-taxonomy.md) with legitimate tags that were missing, adapt package patterns, set checks that do not apply to `off`. | The remaining violations are real drift. |
| 3. **Freeze** | Remove the `warn` settings (back to `fail`), run `mvn test -Dkeystoneqa.guard.baseline.update=true`, review and merge the baseline. | New drift fails the build; existing debt is visible in the report. |
| 4. **Burn down** | Fix baselined violations in normal work; remove each [stale entry](housekeeping-problems.md) in the same merge request. Track the number of baselined violations from `checks/*.json` for a trend. | The baseline shrinks. |
| 5. **Done** | - | The baseline file is gone. |

The step-1 snippet in the guide sets every one of the 39 checks to `warn` (2 `features`, 6 `steps`, 8 `gherkin`,
8 `references`, 7 `code`, 8 `architecture.rules`). Severities are configured per check id; there is no global
switch ([configuration reference](../../docs/configuration.md#severity-values)).

```yaml
features: { tag-taxonomy: warn, kebab-case-paths: warn }
steps: { coverage: warn, no-unused: warn, ... }
architecture:
  rules:
    static-fields-are-final: warn
    ...
```

## New checks on an adopted suite

New checks ship as `fail`. The [CHANGELOG](../../CHANGELOG.md) tells projects to "adopt them with
`-Dkeystoneqa.guard.baseline.update=true`", and the [roadmap rules](../../PLANS.md#rules-for-every-new-guard) say a
project adopts a new check "with a baseline ... or with suppressions, not by switching them off"
([ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)). Some checks need project input before they do
anything, for example `references.tag-targets` ([tag targets](tag-targets.md)) and `references.path-matches-service`.

## Related choices

The options for a single violation, in order of preference: fix it, change the rules, suppress it, baseline it,
`warn`, switch off ([user guide §8](../../docs/user-guide.md#8-dealing-with-violations)). A baseline is for debt that
existed when a check was introduced; a [suppression](suppressions.md) is for a specific exception with an owner and an
end date ([baseline or suppression?](baseline.md#baseline-or-suppression)).

The roadmap plans a baseline burn-down (baselined violations per check over time) in the report; it is not
implemented ([roadmap](roadmap.md)).

## See also

- [Baseline](baseline.md)
- [Baseline file](../entities/baseline-file.md)
- [Severity](severity.md)
- [Team practices](team-practices.md)
- [Ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)
