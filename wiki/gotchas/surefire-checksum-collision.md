---
title: Surefire checksum collision
type: gotcha
summary: In the guards-first setup Surefire skips default-test as already run, because include and exclude of the same engine give the same configuration checksum; a distinct reportsDirectory fixes it.
sources:
  - docs/installation.md
  - docs/troubleshooting.md
  - src/it/guards-first
updated: 2026-12-09
---

# Surefire checksum collision

When the guards get their own Surefire execution ([guards-first Surefire execution](../decisions/guards-first-surefire-execution.md))
and the only difference between it and `default-test` is `includeJUnit5Engines` versus `excludeJUnit5Engines`,
Surefire considers the two executions equal and skips the second one. The project's own tests then silently do not
run.

## Symptom

With a separate guard execution, the project's tests no longer run, and the log says:

```
Skipping execution of surefire because it has already been run for this configuration
```

Nothing fails because of it; in the words of installation 3.4, "the project's tests silently do not run"
([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run-first)).

## Cause

Surefire skips an execution whose configuration it considers equal to one that already ran in the build, and its
comparison does not tell `includeJUnit5Engines` from `excludeJUnit5Engines`
([installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests)). The comment in the integration
test puts it in terms of the checksum: "Surefire skips an execution whose configuration checksum equals an earlier
one, and the checksum does not tell includeJUnit5Engines from excludeJUnit5Engines"
([`guards-first/pom.xml`](../../src/it/guards-first/pom.xml)).

The maintainers' explanation is that Surefire's `ChecksumCalculator` adds only the values of the include and exclude
arrays, not which parameter they came from. Both executions name the same engine, `keystoneqa-guards`, so both get
the same checksum.

> [!NOTE]
> Open question: the repository sources state only the effect; the detail about `ChecksumCalculator` appending only
> the array values comes from the maintainers and is not written down in a source file. Whether newer Surefire
> versions than 3.5.2 still behave this way is not recorded.

## Fix

Give the guard execution a configuration value that differs from `default-test`. The documented one is its own
reports directory:

```xml
<reportsDirectory>${project.build.directory}/surefire-reports/keystoneqa-guards</reportsDirectory>
```

It also keeps the guards' JUnit XML apart from the project's, so CI collectors need
`target/surefire-reports/**/TEST-*.xml` ([CI integration](../concepts/ci-integration.md)).

## How it was found

Setting up the guards-first execution: the documentation calls `reportsDirectory` "required" and explains the
skipped execution. The [`guards-first`](../../src/it/guards-first/verify.groovy) integration test pins the fix: for
the builds where the guards pass or are deselected it asserts that the log never contains "already been run for this
configuration" and that `OrderTest` runs exactly once after the guard execution
([integration tests](../sources/integration-tests.md)).

## See also

- [Guards-first Surefire execution](../decisions/guards-first-surefire-execution.md)
- [Guard ordering](../concepts/guard-ordering.md)
- [test selection in the guards-first setup](guards-first-dtest-no-tests-matching.md)
- [Run the guards before the tests](../questions/run-guards-before-tests.md)
