---
title: Severity
type: concept
summary: Per-check setting fail (default), warn or off in keystoneqa-guards.yml that decides whether a check's problems fail the build, are only reported, or the check does not run.
sources:
  - src/main/java/eu/keystoneqa/guard/config/Severity.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
  - src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
  - docs/configuration.md
  - docs/user-guide.md
updated: 2026-12-11
---

# Severity

The *severity* of a [check](check.md) says what happens with the problems it finds. Every check has one, set in the
[rules file](../entities/rules-file.md) at the YAML path of its id, with one of three values: `fail` (the default for
every check), `warn` or `off` ([severity values](../../docs/configuration.md#severity-values)).

## Definition

| Value | Behaviour | [Status](check-status.md) |
|---|---|---|
| `fail` | New violations, stale baseline entries, expired and unused suppressions fail the check, and so the build. | `FAIL` when there are problems, else `PASS` |
| `warn` | The check runs and writes everything to the log (at level `WARN`) and the report. It never fails. | `WARN` when there are problems, else `PASS` |
| `off` | The check does not run. It is a skipped test with the message `<check> is off in keystoneqa-guards.yml`, and `OFF` in the report. | `OFF` |

The "problems" are the same under `fail` and `warn`: new violations plus the
[housekeeping problems](housekeeping-problems.md). Severity only decides what they do.

## How the project uses it

- **Reading.** `Severity.fromYaml` accepts `fail`, `warn` and `off` in lower case. YAML 1.1 reads an unquoted `off` as
  boolean `false`, so `false` also means off; `true` is rejected "because it does not say whether to fail or warn".
  Anything else fails every check with `'<value>' is not a severity, use one of fail, warn, off`
  ([`Severity.java`](../../src/main/java/eu/keystoneqa/guard/config/Severity.java)).
- **Defaults.** Every check is `fail` in [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml);
  new checks ship enabled ([ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)).
- **Evaluation.** `GuardEnforcer.evaluate` returns an `OFF` result at once for `off`; otherwise it classifies the
  violations and sets `FAIL` or `WARN` from the severity when there is at least one problem
  ([`GuardEnforcer.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java)).
- **Engine.** For `off`, the engine writes an `OFF` result to the report and aborts the test, which JUnit reports as
  skipped; the violations are not computed. For `FAIL` it throws an `AssertionError` whose first line names the
  severity and the rules file (or, with `keystoneqa.guard.continue-on-failure=true`, logs that message at error level and
  aborts the test, so the build goes on while the report keeps `FAIL`); for `WARN` it logs the summary and the problem list as a warning
  ([`Enforcement.java`](../../src/main/java/eu/keystoneqa/guard/engine/Enforcement.java)).
- **SARIF.** New violations of `fail` checks get level `error`, of `warn` checks level `warning`
  ([user guide §12](../../docs/user-guide.md#12-the-guard-report), [SARIF report](../entities/sarif-report.md)).

### Choosing a severity

The user guide's order of options puts severity changes last
([user guide §8](../../docs/user-guide.md#8-dealing-with-violations)):

- `warn` - "You want to see the size of a problem before enforcing it", for example during
  [adoption](adoption.md);
- `off` - "The check does not apply to the project at all". It is "a team decision", visible as a skipped test that
  names the setting ([team practices](team-practices.md)).

For `warn`, the [configuration reference](../../docs/configuration.md#severity-values) and the JSON Schema's
definition of `severity`
([`keystoneqa-guards.schema.json`](../../src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json))
agree: violations are logged as a warning and reported in `target/keystoneqa-guards` (`report.html`, `report.md`,
`report.sarif` at level `warning`, `checks/<check>.json`), but never fail the build.

The `Severity` Javadoc describes the typical path of a new check on an existing suite: `warn`, then `fail` with a
[baseline](baseline.md), then fix the baseline down to zero.

## Examples

```yaml
architecture:
  rules: { no-standard-streams: warn }
gherkin:
  title-case: off        # read as boolean false, still means off
```

## See also

- [Check status](check-status.md)
- [Housekeeping problems](housekeeping-problems.md)
- [Adoption](adoption.md)
- [Guard config](../entities/guard-config.md)
