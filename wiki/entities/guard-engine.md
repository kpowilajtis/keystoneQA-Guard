---
title: Guard engine
type: entity
summary: KeystoneGuardEngine, the JUnit Platform test engine with id keystoneqa-guards that the ServiceLoader finds and that turns guard groups and checks into test descriptors.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
  - src/main/java/eu/keystoneqa/guard/engine/GuardGroup.java
  - src/main/java/eu/keystoneqa/guard/engine/package-info.java
  - src/main/resources/META-INF/services/org.junit.platform.engine.TestEngine
  - docs/user-guide.md
  - docs/troubleshooting.md
  - docs/development.md
  - README.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGherkinGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneReferenceGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneArchitectureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneCodeGuard.java
updated: 2026-12-09
---

# Guard engine

`KeystoneGuardEngine` is the JUnit Platform `TestEngine` through which every guard of keystoneqa-guard runs. Its
engine id is `keystoneqa-guards`. It is registered in
[`META-INF/services/org.junit.platform.engine.TestEngine`](../../src/main/resources/META-INF/services/org.junit.platform.engine.TestEngine),
so Maven Surefire and Failsafe, Gradle and IDEs find it through `java.util.ServiceLoader` like the Jupiter or
Cucumber engine. Putting the library on the test classpath is enough; the project needs no test class, runner or
plugin configuration ([user guide 1](../../docs/user-guide.md#1-concepts)). Why the guards are an engine is recorded
in [JUnit Platform engine](../decisions/junit-platform-engine.md).

## What it is

| Item | Value |
|---|---|
| Class | `eu.keystoneqa.guard.engine.KeystoneGuardEngine` (public, final; the rest of the `engine` package is package-private) |
| Engine id | `keystoneqa-guards` (`ENGINE_ID`), for `@IncludeEngines`, `@ExcludeEngines`, Surefire `includeJUnit5Engines` / `excludeJUnit5Engines`, Gradle `includeEngines` |
| Group id / artifact id | `eu.keystoneqa` / `keystoneqa-guard` |
| Root display name | `KeystoneQA guards` |
| Guard groups | `KeystoneFeatureGuard`, `KeystoneGherkinGuard`, `KeystoneReferenceGuard`, `KeystoneArchitectureGuard`, `KeystoneCodeGuard`, in this order (`groups()`) |

The development guide says the jar's `Implementation-Version` is reported by the engine to the JUnit Platform
([development guide](../../docs/development.md#build)); the engine itself does not override `getVersion()`.

## Guard groups

A guard is a `GuardGroup`: a package-private interface for checks that share their preparation (feature files,
imported classes) and are reported together like the tests of one class.

| Method | Meaning |
|---|---|
| `id()` | Unique id segment: `features`, `gherkin`, `references`, `architecture`, `code` |
| `displayName()` | Shown in IDEs and reports, for example `KeystoneQA guard: features` |
| `checks()` | The checks in execution order, each a `Check(id, description)` record. Fixed, so discovery does not read the project. |
| `applies()` | Whether the project has anything this group checks. Called during discovery. |
| `run(checkId)` | Runs one check through [enforcement](enforcement.md) |

`applies()` of the five groups:

| Group | Applies when |
|---|---|
| [feature guard](feature-guard.md), [Gherkin guard](gherkin-guard.md) | `keystoneqa.guard.features-dir` is set, or the features directory contains at least one feature file |
| [reference guard](reference-guard.md) | as above, or `keystoneqa.guard.environments-dir` is set, or the environments directory exists |
| [architecture guard](architecture-guard.md), [code guard](code-guard.md) | `keystoneqa.guard.test-classes` is set, or the test classes directory exists |

A location the project configured explicitly always applies, so a wrong path fails a check instead of hiding the
group (see [project scan](project-scan.md)).

> [!WARNING]
> Contradiction: the Javadoc of `KeystoneGuardEngine` says "an API-only project without feature files gets the
> architecture guard only". The code contributes the code guard under the same condition as the architecture guard,
> and the [README](../../README.md) and [user guide 1](../../docs/user-guide.md#1-concepts) say an API-only project
> gets "the architecture and code guards only". The README and user guide in turn leave out that the reference guard
> also applies when `src/test/resources/environments` exists, which the user guide's table and
> [troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run) do mention.

## Discovery

`discover(request, uniqueId)` builds the descriptor tree:

1. Read the [guard settings](guard-settings.md) from the request's configuration parameters. With
   `keystoneqa.guard.enabled=false` it returns an empty engine descriptor.
2. Decide whether this is a "whole run": the request has a class, classpath root, package or module selector. A
   request with only method selectors (an IDE running one test method) gets no guards.
3. Collect unique-id selectors under the engine's own id (an IDE re-running one guard or one check).
4. If neither applies, return the empty engine.
5. Read Surefire's `-Dtest` value (configuration parameter `test`) into a [Surefire test filter](surefire-test-filter.md).
6. For each group whose `applies()` is true: in a whole run, keep every check if the filter is absent or includes the
   group's class name; otherwise keep only the checks whose unique id is under a selected unique id. Groups without
   checks are dropped.

Discovery reads only the file system for `applies()`; the rules file is loaded lazily when a check runs. This follows
the development rule that the engine must not fail discovery: invalid configuration or missing Cucumber show up as
failing checks, never as an engine error that would hide the project's own tests
([development guide](../../docs/development.md#dependency-rules)).

## Test descriptors

| Level | Unique id segment | Display name | Source | Type |
|---|---|---|---|---|
| Engine | `[engine:keystoneqa-guards]` | `KeystoneQA guards` | | |
| Group | `[guard:<group id>]` | `KeystoneQA guard: features` | `ClassSource` of the group class, for example `eu.keystoneqa.guard.engine.KeystoneFeatureGuard` | container |
| Check | `[check:<check id>]` | `<check id>: <description>` | `MethodSource(<group class>, <check id>)` | test |

The legacy reporting name of a check is its id. Surefire therefore reports each group as a test class
(`TEST-eu.keystoneqa.guard.engine.KeystoneArchitectureGuard.xml`) and each check as a method, and prints a failure as
`eu.keystoneqa.guard.engine.KeystoneFeatureGuard.features.tag-taxonomy`
([user guide 7](../../docs/user-guide.md#7-reading-a-failure)).

## Execution

`execute()` walks the tree sequentially: for each group, each check is started, run with `group.run(checkId)` and
finished. The outcome maps as follows:

| `run` ends with | Test result |
|---|---|
| normal return | successful |
| `TestAbortedException` (severity `off`) | aborted (skipped) |
| `OutOfMemoryError` | rethrown, "like JUnit itself" |
| any other `Throwable` (an `AssertionError` from enforcement, a configuration error) | failed |

Group and engine containers always finish successfully; only checks fail. See
[check run pipeline](../concepts/check-run-pipeline.md) for what happens inside `run`.

## When it runs

The [user guide](../../docs/user-guide.md#4-when-the-guards-run) lists when the engine contributes tests: plain
`mvn test`, `mvn verify` and `gradle test` run the guards; `-Dtest=OrderTest` does not; a single IDE test method does
not; a `@Suite` only with `@IncludeEngines("keystoneqa-guards")`; Failsafe runs them a second time unless switched
off there. Order relative to the project's tests is not guaranteed; see [guard ordering](../concepts/guard-ordering.md).

## Adding a group

A new group implements `GuardGroup` and is registered in `KeystoneGuardEngine.groups()`
([development guide](../../docs/development.md#adding-a-check)).

## Where in the code

- [`KeystoneGuardEngine.java`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java)
- [`GuardGroup.java`](../../src/main/java/eu/keystoneqa/guard/engine/GuardGroup.java)
- [`package-info.java`](../../src/main/java/eu/keystoneqa/guard/engine/package-info.java)

## See also

- [Check run pipeline](../concepts/check-run-pipeline.md)
- [Guard settings](guard-settings.md)
- [Surefire test filter](surefire-test-filter.md)
- [Enforcement](enforcement.md)
- [JUnit Platform engine](../decisions/junit-platform-engine.md)
- [Guard ordering](../concepts/guard-ordering.md)
