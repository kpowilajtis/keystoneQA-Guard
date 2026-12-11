---
title: JUnit Platform engine
type: decision
summary: The guards are delivered as a JUnit Platform test engine found through ServiceLoader, replacing the earlier guard test classes; a Maven plugin or goal remains an open roadmap question.
sources:
  - CHANGELOG.md
  - PLANS.md
  - README.md
  - docs/user-guide.md
  - docs/installation.md
  - docs/development.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
  - src/main/resources/META-INF/services/org.junit.platform.engine.TestEngine
updated: 2026-12-09
---

# JUnit Platform engine

This decision is about how the guards reach a project's build: as a JUnit Platform test engine (id
`keystoneqa-guards`) that the platform discovers through `ServiceLoader`, rather than as test classes the project
contains or as a build plugin. The implementation is the [guard engine](../entities/guard-engine.md).

## Context

Before the unreleased version the guards were test classes, `KeystoneFeatureGuardTest` and
`KeystoneArchitectureGuardTest`; the [changelog](../../CHANGELOG.md#unreleased) lists them as removed, "replaced by
the engine". The aim the documents state is that guarding a project should take no setup in it: "adding the dependency
is enough, with no test class or Surefire configuration in the project" (changelog), and the guards "need no test
class, runner or plugin configuration in your project" ([user guide 1](../../docs/user-guide.md#1-concepts)).

## Decision

- `KeystoneGuardEngine` implements `org.junit.platform.engine.TestEngine` and is registered in
  `META-INF/services/org.junit.platform.engine.TestEngine`, so Surefire, Gradle and IDEs pick it up "the same way they
  pick up the Jupiter or Cucumber engine" ([README](../../README.md)).
- Each guard is shown as a test class and each check as a test method (see
  [check run pipeline](../concepts/check-run-pipeline.md)).
- Base properties are JUnit configuration parameters ([guard settings](../entities/guard-settings.md)); the changelog
  lists this together with the engine.
- The library depends on `junit-platform-engine` ([installation 1](../../docs/installation.md#1-prerequisites)).

## Consequences

From the sources:

- **No project code.** `mvn test`, `mvn verify`, `gradle test` and IDE runs of a module, package or class run the
  guards ([user guide 4](../../docs/user-guide.md#4-when-the-guards-run)).
- **Engine rules apply.** A `@Suite` runs the guards only with `@IncludeEngines("keystoneqa-guards")`; Failsafe runs
  them a second time unless switched off there ([installation 3.2](../../docs/installation.md#32-failsafe)).
- **No order between engines.** The JUnit Platform does not guarantee the order of engines and a failing guard does not
  stop the other engines; running the guards first needs a separate Surefire execution or Gradle task
  ([installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests),
  [guards-first Surefire execution](guards-first-surefire-execution.md),
  [Surefire checksum collision](../gotchas/surefire-checksum-collision.md)).
- **`-Dtest` needs special handling.** Surefire narrows `-Dtest` by scanning the project's classes, which the engine
  never sees, so the engine applies the pattern itself ([Surefire test filter](../entities/surefire-test-filter.md)).
  `-Dtest='Keystone*'` alone still runs nothing, because Surefire starts no engine when no project class matches.
- **JUnit versions must align.** Different JUnit Platform versions on one classpath fail; the installation manual
  recommends importing `junit-bom` ([installation 3](../../docs/installation.md#3-add-the-dependency-maven)).
- **Discovery must not fail.** The development guide makes it a rule that problems such as invalid configuration or
  missing Cucumber are reported as failing checks, never as an engine error that would hide the project's own tests
  ([development guide](../../docs/development.md#dependency-rules)).
- **Results come through the build tool.** Surefire's XML reports and console show guards and checks like tests; the
  roadmap notes that JUnit XML "comes from Surefire" ([plans 7](../../PLANS.md#7-report-and-feedback-improvements)).

## Alternatives

- **Test classes in the project or the library** - the previous form, removed in the unreleased version.
- **A Maven plugin or goal.** The roadmap proposes a `keystoneqa:guards` Maven goal or CLI to run the guards without
  the full test phase, for pre-commit hooks ([plans 7](../../PLANS.md#7-report-and-feedback-improvements)), and its
  open questions ask: "Is a separate `keystoneqa-guards-maven-plugin` worth it, or is the guard test engine enough?"
  ([plans](../../PLANS.md#open-questions)). See [roadmap](../concepts/roadmap.md).

> [!NOTE]
> Open question: the sources state the benefit of the engine (no setup in the project) but do not record why test
> classes were dropped or why a Maven plugin was not chosen first.

## See also

- [Guard engine](../entities/guard-engine.md)
- [Check run pipeline](../concepts/check-run-pipeline.md)
- [Guard ordering](../concepts/guard-ordering.md)
- [Guards-first Surefire execution](guards-first-surefire-execution.md)
- [Roadmap](../concepts/roadmap.md)
