---
title: Gradle ignores command-line properties
type: gotcha
summary: Gradle does not pass -D options of the build to the test JVM, so -Dkeystoneqa.guard.* has no effect until it is forwarded with systemProperty or set in junit-platform.properties.
sources:
  - docs/installation.md
  - docs/troubleshooting.md
updated: 2026-12-09
---

# Gradle ignores command-line properties

With Maven, `-Dkeystoneqa.guard.enabled=false` or `-Dkeystoneqa.guard.baseline.update=true` on the command line
reaches the guards. With Gradle it does not: `-D` options configure the Gradle build, not the JVM that runs the tests.

## Symptom

`gradle test -Dkeystoneqa.guard.baseline.update=true` (or any other `keystoneqa.guard.*` option) behaves as if the
option were not there ([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run)).

## Cause

Base properties are read as JUnit Platform configuration parameters in the test JVM
([guard settings](../entities/guard-settings.md)). Gradle does not pass `-D` options of the command line to the test
JVM ([installation 4](../../docs/installation.md#4-add-the-dependency-gradle)).

## Fix

Set base properties in `src/test/resources/junit-platform.properties`, or forward them explicitly:

```kotlin
tasks.test {
    useJUnitPlatform()
    systemProperty("keystoneqa.guard.baseline.update", System.getProperty("keystoneqa.guard.baseline.update") ?: "false")
}
```

In the guards-first setup, forward them to the `keystoneGuards` task instead of `test`
([guard ordering](../concepts/guard-ordering.md)).

The same applies to IDE runs: Maven `-D` options are not used, and options belong in the VM options of the run
configuration ([installation 8](../../docs/installation.md#8-ide-setup)).

## How it was found

Documented in the installation manual and in troubleshooting. Gradle is not covered by an automated test.

## See also

- [Gradle 9 and no discovered tests](gradle-9-no-discovered-tests.md)
- [Guard settings](../entities/guard-settings.md)
- [Installation manual](../sources/docs-installation.md)
