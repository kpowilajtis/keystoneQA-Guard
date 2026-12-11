---
title: Test selection in the guards-first setup
type: gotcha
summary: With the guards in their own Surefire execution, mvn test -Dtest=OrderTest fails with No tests matching pattern unless that execution sets failIfNoSpecifiedTests to false.
sources:
  - docs/installation.md
  - docs/troubleshooting.md
  - src/it/guards-first
updated: 2026-12-09
---

# Test selection in the guards-first setup

In the [guards-first Surefire execution](../decisions/guards-first-surefire-execution.md), the guards run in an
execution of their own. A `-Dtest` selection for a project test applies to that execution too, which then has
nothing to run.

## Symptom

`mvn test -Dtest=OrderTest` fails with `No tests matching pattern`
([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run-first)).

## Cause

`-Dtest` deselects the guards like any test class that does not match
([Surefire test filter](../entities/surefire-test-filter.md)). The `keystoneqa-guards` execution therefore runs no
test, and Surefire fails an execution in which a specified test selection matched nothing.

## Fix

Set `failIfNoSpecifiedTests` to `false` in the guard execution
([installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests)):

```xml
<failIfNoSpecifiedTests>false</failIfNoSpecifiedTests>
```

## How it was found

Build 3 of the [`guards-first`](../../src/it/guards-first/invoker.properties) integration test runs
`test -Dtest=OrderTest` and expects success, with the guard execution first and `OrderTest` run once
([integration tests](../sources/integration-tests.md)).

## See also

- [Surefire checksum collision](surefire-checksum-collision.md)
- [Surefire `-Dtest` with guard names only](surefire-dtest-guard-names-only.md)
- [Guard ordering](../concepts/guard-ordering.md)
