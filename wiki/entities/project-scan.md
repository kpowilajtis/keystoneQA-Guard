---
title: Project scan
type: entity
summary: ProjectScan reads the project's feature files, compiled test classes, test sources, environment files and the Cucumber dry-run at most once per run and shares them with all guards.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - docs/user-guide.md
  - docs/configuration.md
  - docs/development.md
  - CHANGELOG.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGherkinGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneReferenceGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneArchitectureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneCodeGuard.java
updated: 2026-12-09
---

# Project scan

`ProjectScan` is the cache of project files that the checks read. Each kind of input is read lazily, at most once per
run, and shared by every guard group: parsed feature files, compiled test classes, tokenised test sources,
environment files and one Cucumber dry-run. It is created once per run by [guard settings](guard-settings.md)
(`settings.scan()`). The [user guide](../../docs/user-guide.md#4-when-the-guards-run) states the effect: the guards
parse each input once, run one dry-run and import the compiled classes once, which takes a few seconds on typical
suites. The [changelog](../../CHANGELOG.md#unreleased) lists this sharing as a change of the unreleased version.

## Inputs

| Method | Reads | Missing conventional location | Used by |
|---|---|---|---|
| `features()` | every feature file under the features directory, parsed into `GherkinFeature` ([Gherkin package](gherkin-package.md)) | empty list | [Gherkin guard](gherkin-guard.md), [reference guard](reference-guard.md) |
| `classes()` | the test classes directory, imported with ArchUnit's `ClassFileImporter` | fails (`No compiled test classes in ...`) | [architecture guard](architecture-guard.md), [code guard](code-guard.md), the `steps.*` checks of the [feature guard](feature-guard.md) |
| `classesIfPresent()` | as `classes()` | no classes | reference checks that also work without compiled code |
| `sources()` | Java test sources, tokenised into `JavaSource` ([code package](code-package.md)) | empty list | code guard, `steps.max-length`, reference guard |
| `environments()` | environment files, as file name to flattened keys ([references package](references-package.md)) | empty map | reference guard |
| `dryRun()` | one Cucumber dry-run over all features with the configured glue ([steps package](steps-package.md)) | see below | `steps.coverage`, `steps.no-unused` |
| `testResources()`, `featuresDir()`, `environmentsLabel()` | locations only | | reference guard |

## Explicit versus conventional locations

A location the project set itself must exist; a missing conventional location means there is nothing of that kind to
check. When a parameter is set (see `GuardSettings.isSet`) and the directory is missing, the check that asks for it
fails with an `AssertionError` that names the parameter:

- `No feature files in <dir>, the directory configured as keystoneqa.guard.features-dir; fix the path or remove the parameter`
- `No compiled test classes in <dir>, the directory configured as keystoneqa.guard.test-classes; fix the path or remove the parameter`
- `No directory <dir>, the directory configured as <key>; fix the path or remove the parameter` (test sources, test
  resources, environments)

[Configuration](../../docs/configuration.md#base-properties) documents the same messages.

## The Cucumber dry-run

Cucumber is an optional dependency ([Cucumber optional](../decisions/cucumber-optional.md)). Before the dry-run,
`ProjectScan` checks with `Class.forName("io.cucumber.core.cli.Main")` whether Cucumber is on the test classpath, so
`StepDefinitionCoverage` is never loaded without it ([development guide](../../docs/development.md#dependency-rules)).
The dry-run fails its checks with an explanation when:

- Cucumber is missing: "add the test dependency io.cucumber:cucumber-java (7.x)";
- `cucumber.glue` is not declared: "Declare the glue packages as cucumber.glue in
  src/test/resources/junit-platform.properties".

The dry-run uses `keystoneqa.guard.features` (default `classpath:features`). The user guide notes that a
`-Dcucumber.filter.tags=...` does not narrow it: it always covers every feature.

Because these failures happen while a check runs, not during discovery, they appear as failing checks rather than an
engine error.

## Where in the code

[`ProjectScan.java`](../../src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java), package-private in
`eu.keystoneqa.guard.engine`. Static helper `hasFeatureFiles(dir)` is also used by the `applies()` methods of the
feature, Gherkin and reference guards.

## See also

- [Guard settings](guard-settings.md)
- [Guard engine](guard-engine.md)
- [Check run pipeline](../concepts/check-run-pipeline.md)
- [Steps package](steps-package.md)
- [Cucumber optional](../decisions/cucumber-optional.md)
