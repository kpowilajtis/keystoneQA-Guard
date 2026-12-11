---
title: Gradle 9 and no discovered tests
type: gotcha
summary: On Gradle 9 a guards-only test task fails when the guards are switched off, because the engine then discovers no tests; set failOnNoDiscoveredTests = false on that task.
sources:
  - docs/installation.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
updated: 2026-12-09
---

# Gradle 9 and no discovered tests

In the Gradle variant of the guards-first setup, the guards run in their own `Test` task (`keystoneGuards`) that
includes only the `keystoneqa-guards` engine. On Gradle 9 or later that task needs
`failOnNoDiscoveredTests = false` if the guards may be switched off
([installation 4](../../docs/installation.md#4-add-the-dependency-gradle)).

## Symptom

With `keystoneqa.guard.enabled=false` (for example forwarded as a system property, or set in
`junit-platform.properties`), the `keystoneGuards` task fails on Gradle 9 or later, and with it the build, because
`test` depends on it.

## Cause

When `keystoneqa.guard.enabled` is `false`, the engine's discovery returns an empty engine descriptor: no guard and no
check is discovered ([`KeystoneGuardEngine.discover`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java),
[guard engine](../entities/guard-engine.md)). A task that runs only this engine therefore discovers no tests at all,
which Gradle 9 treats as a failure unless `failOnNoDiscoveredTests` is turned off. The installation manual gives the
setting; Gradle's default behaviour is not described further in the sources.

## Fix

```kotlin
val keystoneGuards by tasks.registering(Test::class) {
    // ...
    useJUnitPlatform { includeEngines("keystoneqa-guards") }
    failOnNoDiscoveredTests = false
}
```

Also forward `-D` options to `keystoneGuards` rather than `test`, since Gradle does not pass them to the test JVM
by itself ([Gradle ignores command-line properties](gradle-ignores-command-line-properties.md)).

## How it was found

It is documented in the installation manual next to the Gradle guards-first task. Gradle is not covered by the
consumer integration tests, so no automated test pins it ([integration tests](../sources/integration-tests.md)).

## See also

- [Guard ordering](../concepts/guard-ordering.md)
- [Guards-first Surefire execution](../decisions/guards-first-surefire-execution.md)
- [Installation manual](../sources/docs-installation.md)
