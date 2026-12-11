---
title: Guards-first Surefire execution
type: decision
summary: To stop the build before the tests when a guard fails, the documented setup runs the guard engine in its own Surefire execution in process-test-classes, with its own reports directory, and excludes it from default-test.
sources:
  - docs/installation.md
  - docs/user-guide.md
  - docs/troubleshooting.md
  - src/it/guards-first
  - CHANGELOG.md
updated: 2026-12-09
---

# Guards-first Surefire execution

The guards-first Surefire execution is the documented, opt-in Maven setup that runs the guards before the project's
tests and skips the tests when a guard fails. It splits the JUnit Platform engines over two Surefire executions:
one for the `keystoneqa-guards` engine only, bound to an earlier phase, and `default-test` for everything else. It is
documented in [installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests) and covered by the
[`guards-first`](../../src/it/guards-first/pom.xml) integration test.

## Context

- With only the dependency, the guards are one more engine in `default-test`. The engine order depends on the
  classpath and is not guaranteed, and a failing guard does not stop the other engines, so a long test run still
  happens and the build fails only at the end ([guard ordering](../concepts/guard-ordering.md)).
- The library is delivered as an engine so that adding the dependency is enough and no Surefire configuration is
  needed ([JUnit Platform engine](junit-platform-engine.md)). Running first therefore has to be configured by the
  project, not by the library.

## Decision

The project adds a Surefire execution and changes `default-test`:

| Setting | In | Why (from the docs and the integration test) |
|---|---|---|
| `<id>keystoneqa-guards</id>`, `<phase>process-test-classes</phase>`, goal `test` | new execution | `process-test-classes` is the phase just before `test`, so a guard failure stops the build before `default-test` starts |
| `includeJUnit5Engines` = `keystoneqa-guards` | new execution | Runs only the guards (Surefire 3.0.0-M6 or later) |
| `excludeJUnit5Engines` = `keystoneqa-guards` | `default-test` | Runs everything else, without the guards a second time |
| `reportsDirectory` = `${project.build.directory}/surefire-reports/keystoneqa-guards` | new execution | Required: without a difference, Surefire treats both executions as the same configuration and skips `default-test` ([Surefire checksum collision](../gotchas/surefire-checksum-collision.md)) |
| `failIfNoSpecifiedTests` = `false` | new execution | Keeps `mvn test -Dtest=OrderTest` working: `-Dtest` deselects the guards, so the guard execution runs no test ([gotcha](../gotchas/guards-first-dtest-no-tests-matching.md)) |

For Gradle the same idea is a separate `Test` task that includes only the engine and that `test` depends on
([installation 4](../../docs/installation.md#4-add-the-dependency-gradle)).

## Consequences

- A guard failure ends the build in the `keystoneqa-guards` execution; `default-test` does not start
  (build 1 of `guards-first`).
- `-Dkeystoneqa.guard.enabled=false`, `-Dtest='OrderTest,Keystone*'`, the baseline and the report work as before.
- `-Dkeystoneqa.guard.continue-on-failure=true` turns failing checks into skipped tests, so the guard execution
  passes and `default-test` still runs (build 4 of `guards-first`); the report keeps the failures.
- `mvn test-compile` and `mvn process-test-classes` also run the guards.
- The guards' JUnit XML moves to `target/surefire-reports/keystoneqa-guards/`; CI collectors need
  `target/surefire-reports/**/TEST-*.xml` ([CI integration](../concepts/ci-integration.md)).
- In a multi-module build the configuration belongs in the parent's `<pluginManagement>`.

## Alternatives

- **The plain dependency** (the default): no configuration, but no ordering guarantee and no early stop.
- **A `keystoneqa:guards` Maven goal or CLI** is a proposal on the [roadmap](../concepts/roadmap.md), to run the guards
  without the full test phase, for example in pre-commit hooks; PLANS.md asks whether a separate Maven plugin is
  worth it. It is not implemented.

## See also

- [Guard ordering](../concepts/guard-ordering.md)
- [Surefire checksum collision](../gotchas/surefire-checksum-collision.md)
- [Run the guards before the tests](../questions/run-guards-before-tests.md)
- [Integration tests](../sources/integration-tests.md)
