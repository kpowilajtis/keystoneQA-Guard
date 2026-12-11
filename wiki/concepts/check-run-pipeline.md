---
title: Check run pipeline
type: concept
summary: End to end, how a guard check runs - engine discovery through ServiceLoader, test descriptors, project scan, the check, enforcement against severity, baseline and suppressions, the reports, and how the result surfaces in JUnit and Surefire.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
  - src/main/java/eu/keystoneqa/guard/engine/GuardSettings.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java
  - src/main/resources/META-INF/services/org.junit.platform.engine.TestEngine
  - docs/user-guide.md
  - docs/development.md
  - docs/configuration.md
updated: 2026-12-11
---

# Check run pipeline

The check run pipeline is the path one [check](check.md) takes from "the library is on the test classpath" to "a
test passed, was skipped or failed, and the report says why". The same pipeline serves all 39 built-in checks of the
five guards. It has six stages: discovery, descriptors, scan, check, enforcement, and reporting; the result then
surfaces through the JUnit Platform like any test result.

## Definition

```
ServiceLoader ─► KeystoneGuardEngine.discover ─► engine / guard group / check descriptors
                                                   │
JUnit Platform ─► KeystoneGuardEngine.execute ─► GuardGroup.run(checkId)
                                                   │  ProjectScan (shared, lazy)
                                                   ▼
                                Enforcement.enforce(settings, checkId, violations)
                      severity ─► violations ─► GuardEnforcer (suppressions, baseline)
                                                   │
                        GuardReport.write ─► checks/<id>.json, report.md, report.html, report.sarif
                                                   │
         pass │ TestAbortedException (off, or fail with continue-on-failure) │ AssertionError (fail)
```

## Stages

### 1. Discovery through ServiceLoader

The jar registers `eu.keystoneqa.guard.engine.KeystoneGuardEngine` in
`META-INF/services/org.junit.platform.engine.TestEngine`. The JUnit Platform launcher used by Surefire, Failsafe,
Gradle and IDEs loads every registered engine and asks it to discover tests. See
[guard engine](../entities/guard-engine.md) and [JUnit Platform engine](../decisions/junit-platform-engine.md).

`discover` reads the [guard settings](../entities/guard-settings.md) from the JUnit configuration parameters. It
contributes nothing when `keystoneqa.guard.enabled=false`, or when the request selects only methods. In a run that
selects classes, packages, classpath roots or modules it applies the [Surefire test filter](../entities/surefire-test-filter.md)
to the guard group class names. Each guard group is asked whether it `applies()` to the project (feature files,
environment files, compiled test classes present or configured). Nothing else is read: the rules file is not loaded
during discovery, so configuration problems cannot break discovery and hide the project's own tests
([development guide](../../docs/development.md#dependency-rules)).

### 2. Test descriptors

The tree is engine (displayed as `keystoneQA Guard`) → guard group (a container with the group's class as `ClassSource`, displayed as
`keystoneQA Guard: features`) → check (a test with `MethodSource(<group class>, <check id>)`, displayed as
`<check id>: <description>`). Build tools therefore show a guard like a test class and a check like a test method:
Surefire writes `TEST-eu.keystoneqa.guard.engine.KeystoneFeatureGuard.xml` and names a failed check
`eu.keystoneqa.guard.engine.KeystoneFeatureGuard.features.tag-taxonomy`.

### 3. Project scan

When the first check runs, `settings.config()` loads the [rules file](../entities/rules-file.md) layered over the
defaults ([guard config](../entities/guard-config.md)) and `settings.scan()` creates the
[project scan](../entities/project-scan.md). Feature files, compiled classes, test sources, environment files and the
Cucumber dry-run are each read once, when a check first asks, and shared by all checks of the run. An explicitly
configured location that is missing fails the check that needs it.

### 4. The check

`execute` runs the checks sequentially, group by group. `GuardGroup.run(checkId)` calls
`Enforcement.enforce(settings, checkId, supplier)`, where the supplier computes the check's raw violations: a list of
strings, each starting with its location where there is one (`features/a.feature:2 ...`, `(Steps.java:118)`). The
supplier is only called when the check is not `off`.

### 5. Enforcement

[Enforcement](../entities/enforcement.md) looks up the [severity](severity.md). Under `off` it records an `OFF`
result and aborts the test. Otherwise it loads the [baseline file](../entities/baseline-file.md) (rejecting sections
of unknown checks), runs the check, and lets `GuardEnforcer` sort each violation, by its line-independent key
([violation identity](violation-identity.md)), into suppressed, baselined or new. It also collects the
[housekeeping problems](housekeeping-problems.md): stale baseline entries, expired and unused
[suppressions](suppressions.md). New violations plus housekeeping problems decide the
[status](check-status.md): `PASS` without problems, else `FAIL` under `fail` and `WARN` under `warn`. With
`keystoneqa.guard.baseline.update=true` it first rewrites the check's [baseline](baseline.md) section and evaluates
again.

### 6. Report

`GuardReport.write` stores the result as `checks/<check>.json` and rebuilds [report.md](../entities/guard-report.md),
[report.html](../entities/html-report.md) and [report.sarif](../entities/sarif-report.md) from every JSON file in the
directory, so the reports are complete after each check. Results of checks that did not run in this build stay until
the directory is cleaned. Enforcement then logs a one-line SLF4J summary.

## How the result surfaces

| Result | Enforcement | JUnit result | Surefire / IDE |
|---|---|---|---|
| `PASS` | returns | successful | passed test |
| `WARN` | logs the problems at warn level, returns | successful | passed test; problems in the log and the report |
| `OFF` | throws `TestAbortedException` | aborted | skipped test |
| `FAIL` | throws `AssertionError` with the check, the config resource, the report path and the problems | failed | failed test; the build fails at the end of the test phase |
| `FAIL` with `keystoneqa.guard.continue-on-failure=true` | logs the same message at error level, throws `TestAbortedException` (`FAILED, not failing the build because ...`) | aborted | skipped test; the build goes on, the report keeps `FAIL` |
| error (invalid baseline, missing Cucumber, missing configured directory, invalid configuration) | exception from the check | failed | failed test, also with `continue-on-failure` ([configuration reference](../../docs/configuration.md#base-properties)) |

The [user guide](../../docs/user-guide.md#7-reading-a-failure) shows the failure output. Because the guards are just
another engine, a failing guard does not stop the project's other tests in the same Surefire execution, and the order
of engines is not guaranteed ([user guide 4](../../docs/user-guide.md#4-when-the-guards-run)); running the guards
first needs a separate execution ([guard ordering](guard-ordering.md)).

## Examples

- `mvn test` in an API-only project without feature or environment files: discovery contributes the architecture and
  code guards only; each check imports
  the compiled classes from the shared scan, enforces, and writes `target/keystoneqa-guards/`.
- A check set to `off`: the test shows as skipped, the report lists it as *Off*, and no violations are computed.
- A fixed baselined violation: its baseline key no longer occurs, so it is a stale entry and the check fails until
  the baseline is regenerated or the entry removed.

## See also

- [Guard engine](../entities/guard-engine.md)
- [Enforcement](../entities/enforcement.md)
- [Guard report](../entities/guard-report.md)
- [Project scan](../entities/project-scan.md)
- [Guard ordering](guard-ordering.md)
- [Custom checks](custom-checks.md)
