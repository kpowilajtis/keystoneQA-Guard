---
title: Surefire test filter
type: entity
summary: SurefireTestFilter applies the class part of Surefire's -Dtest pattern to the guard groups, so -Dtest=OrderTest leaves the guards out and -Dtest='OrderTest,Keystone*' keeps them.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/SurefireTestFilter.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
  - docs/user-guide.md
  - docs/troubleshooting.md
  - CHANGELOG.md
updated: 2026-12-09
---

# Surefire test filter

`SurefireTestFilter` is a package-private class of the [guard engine](guard-engine.md) that makes Surefire's
`-Dtest=...` selection apply to the guards like to any test class. Surefire narrows a `-Dtest` run by scanning fewer
classes of the project, which an engine whose tests are not project classes never sees. The pattern reaches the
forked test JVM as the system property `test`, so the engine reads it (as JUnit configuration parameter `test`) and
applies it to the guard group class names itself. The [changelog](../../CHANGELOG.md#unreleased) lists this as a
feature of the unreleased version.

## Behaviour

| Pattern element | Handling |
|---|---|
| comma-separated list | each element is a pattern |
| `*`, `**`, `?` | glob over the class path with `/` separators; `*` and `?` stay within one segment, `**` crosses segments |
| simple or fully qualified name | `.` becomes `/`; the pattern must match the whole class path or a part of it that starts after a `/` |
| `.java` / `.class` suffix | removed |
| `%regex[...]` | regular expression, matched against `a/b/C.class` and against `a.b.C` |
| `!pattern` | exclusion |
| `#method` suffix | removed; method filtering is left to Surefire |

A group is included when there are no include patterns or one matches its class name
(`eu.keystoneqa.guard.engine.KeystoneFeatureGuard` and so on), and no exclusion matches. A blank `test` value means no
filter.

The engine applies the filter only in a "whole run" (class, package, classpath root or module selectors); checks
selected by unique id, as an IDE does when re-running a guard test, are not filtered.

## Effect

From [user guide 4](../../docs/user-guide.md#4-when-the-guards-run):

| Command | Guards |
|---|---|
| `mvn test -Dtest=OrderTest` | do not run |
| `mvn test -Dtest='OrderTest,Keystone*'` | run, with `OrderTest` |
| `mvn test -Dtest=KeystoneFeatureGuard` or `-Dtest='*Guard'` (from the class Javadoc) | the matching groups are kept |
| `mvn test -Dtest='Keystone*'` alone | nothing runs: Surefire starts no engine when no project class matches |

The last case is a Surefire limit, not a filter result; the fix is to add a project test class to the pattern or run
plain `mvn test` ([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run)). With the guards in their own
Surefire execution, `-Dtest=OrderTest` deselects every guard, so that execution needs `failIfNoSpecifiedTests=false`
([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run-first)).

## Where in the code

[`SurefireTestFilter.java`](../../src/main/java/eu/keystoneqa/guard/engine/SurefireTestFilter.java); used in
`KeystoneGuardEngine.discover`.

## See also

- [Guard engine](guard-engine.md)
- [Guard ordering](../concepts/guard-ordering.md)
- [Guards-first Surefire execution](../decisions/guards-first-surefire-execution.md)
- [Check run pipeline](../concepts/check-run-pipeline.md)
