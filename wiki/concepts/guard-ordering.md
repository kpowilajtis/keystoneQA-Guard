---
title: Guard ordering
type: concept
summary: When the guards run relative to the project's own tests; in one Surefire execution in no fixed order by default, or first in their own execution or Gradle task.
sources:
  - docs/installation.md
  - docs/user-guide.md
  - docs/troubleshooting.md
  - docs/configuration.md
  - src/it/guards-first
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
updated: 2026-12-11
---

# Guard ordering

Guard ordering is the question of whether the guards run before, after or among the project's own tests, and
whether a failing guard stops those tests. Because the guards are a JUnit Platform engine
([guard engine](../entities/guard-engine.md)), the answer depends on how the build runs the engines, not on the
library.

## Definition

- **Default (dependency only).** The guards are one more engine next to Jupiter and Cucumber in the same Surefire
  execution (`default-test`) or Gradle `test` task. The JUnit Platform runs the engines of one execution one after
  another, but their order depends on the classpath and is not guaranteed. A failing guard does not stop the other
  engines: the build fails only after all tests have run
  ([installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests),
  [user guide 4](../../docs/user-guide.md#4-when-the-guards-run)).
- **Guards first.** The guards get their own Surefire execution in `process-test-classes`, the phase before `test`,
  or their own Gradle task that `test` depends on. A guard failure then stops the build before the project's tests
  start ([guards-first Surefire execution](../decisions/guards-first-surefire-execution.md)).
- **Guards first, tests anyway.** With `keystoneqa.guard.continue-on-failure=true` (on the command line or in
  `junit-platform.properties`) a failing check is reported as a skipped test with its failure message and stays
  failed in the guard report; the guard execution passes and `default-test` runs the project's tests. Configuration
  errors still fail ([installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests),
  [configuration reference](../../docs/configuration.md#base-properties)).

## How the project uses it

### Maven

| Execution | Phase | Engines | Reports |
|---|---|---|---|
| `keystoneqa-guards` (added) | `process-test-classes` | `includeJUnit5Engines` = `keystoneqa-guards` | `target/surefire-reports/keystoneqa-guards` |
| `default-test` (existing) | `test` | `excludeJUnit5Engines` = `keystoneqa-guards` | `target/surefire-reports` |

The guard execution also sets `failIfNoSpecifiedTests=false`. The engine split needs Surefire 3.0.0-M6 or later.
Three details matter:

- The distinct `reportsDirectory` is required; without it Surefire skips `default-test`
  ([Surefire checksum collision](../gotchas/surefire-checksum-collision.md)).
- `-Dtest=OrderTest` deselects the guards, so the guard execution runs no test and would fail without
  `failIfNoSpecifiedTests=false` ([test selection in the guards-first setup](../gotchas/guards-first-dtest-no-tests-matching.md)).
- `mvn test-compile` and `mvn process-test-classes` now run the guards too, and CI report collectors need
  `target/surefire-reports/**/TEST-*.xml` ([CI integration](ci-integration.md)).

In a multi-module build the configuration goes into the parent's `<pluginManagement>`.

### Gradle

A `keystoneGuards` task of type `Test` with `useJUnitPlatform { includeEngines("keystoneqa-guards") }` and the test
source set's classes and classpath; `test` depends on it and excludes the engine. `-D` options must be forwarded to
`keystoneGuards`, and on Gradle 9 it needs `failOnNoDiscoveredTests = false` when the guards may be switched off
([Gradle 9 and no discovered tests](../gotchas/gradle-9-no-discovered-tests.md)). This setup is documented but not
covered by an automated test.

### Other ways the guards are left out or repeated

- Surefire's `-Dtest` filter applies to the guards like to test classes
  ([Surefire test filter](../entities/surefire-test-filter.md)); a pattern with only guard names runs nothing
  ([gotcha](../gotchas/surefire-dtest-guard-names-only.md)).
- `keystoneqa.guard.enabled=false` makes the engine discover nothing
  ([`KeystoneGuardEngine.discover`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java)).
- A `@Suite` runs only the engines it includes ([gotcha](../gotchas/cucumber-suite-leaves-out-guards.md)).
- Failsafe runs them a second time ([gotcha](../gotchas/failsafe-runs-guards-twice.md)).

## Examples

The [`guards-first`](../../src/it/guards-first/pom.xml) integration test runs four builds: with a failing guard the
build stops in the `keystoneqa-guards` execution and `default-test` never starts; with the guards switched off, and
with `-Dtest=OrderTest`, the guard execution runs first and `default-test` runs `OrderTest` exactly once; with
`-Dkeystoneqa.guard.continue-on-failure=true` the failing check is skipped, its JSON result still says `FAIL`, and
`default-test` runs `OrderTest` ([`verify.groovy`](../../src/it/guards-first/verify.groovy))
([integration tests](../sources/integration-tests.md)).

## See also

- [Guards-first Surefire execution](../decisions/guards-first-surefire-execution.md)
- [Run the guards before the tests](../questions/run-guards-before-tests.md)
- [Check run pipeline](check-run-pipeline.md)
- [Installation manual](../sources/docs-installation.md)
