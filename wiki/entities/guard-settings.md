---
title: Guard settings
type: entity
summary: GuardSettings, the base properties of the guards (on/off, rules resource, project directories, baseline, report directory) read from JUnit configuration parameters with Maven and Gradle conventions.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/GuardSettings.java
  - src/main/java/eu/keystoneqa/guard/engine/package-info.java
  - docs/configuration.md
updated: 2026-12-09
---

# Guard settings

`GuardSettings` holds the base properties of one guard run: whether the guards run at all, which classpath resource
holds the rules, and where the project's files, the [baseline file](baseline-file.md) and the report are. Every value
is a JUnit Platform configuration parameter, so it can be set in `src/test/resources/junit-platform.properties`, as
`-Dkey=value`, or in Surefire `configurationParameters`. What the guards check is configured separately, in the
[rules file](rules-file.md). The user-facing reference is
[configuration: base properties](../../docs/configuration.md#base-properties).

## Properties

| Property | Default in the code | Used for |
|---|---|---|
| `keystoneqa.guard.enabled` | `true` | `false`: the [engine](guard-engine.md) contributes no tests |
| `keystoneqa.guard.config` | `keystoneqa-guards.yml` (`GuardConfig.PROJECT_RESOURCE`) | classpath resource with the rules, loaded by [guard config](guard-config.md) |
| `keystoneqa.guard.project-dir` | system property `basedir` (set by Maven), else the working directory | base of every relative path below |
| `keystoneqa.guard.features-dir` | `src/test/resources/features` | feature sources |
| `keystoneqa.guard.features` | `classpath:features` | Cucumber feature location of the step dry-run |
| `cucumber.glue` | none | glue packages, comma-separated, shared with the Cucumber engine |
| `keystoneqa.guard.test-classes` | `target/test-classes`; Gradle `build/classes/java/test` | compiled test classes |
| `keystoneqa.guard.test-sources` | `src/test/java` | Java test sources |
| `keystoneqa.guard.test-resources` | `src/test/resources` | payloads, schemas, data; also where the [violation locator](violation-locator.md) looks for the rules file |
| `keystoneqa.guard.environments-dir` | `src/test/resources/environments` | environment files |
| `keystoneqa.guard.baseline` | `src/test/resources/keystoneqa-guards-baseline.yml` | [baseline](../concepts/baseline.md) file |
| `keystoneqa.guard.baseline.update` | `false` | `true` regenerates the baseline instead of enforcing it |
| `keystoneqa.guard.continue-on-failure` | `false` | `true`: [enforcement](enforcement.md) ends a failing check's test as aborted (skipped) instead of failed, so the build continues; the report keeps `FAIL` |
| `keystoneqa.guard.report-dir` | `target/keystoneqa-guards`; Gradle `build/keystoneqa-guards` | [guard report](guard-report.md) directory |

## Behaviour

- **Blank values are unset.** Every value is trimmed; an empty value counts as not set.
- **Paths** are resolved against the project directory and normalised; absolute paths stay as they are.
- **Gradle detection.** The project counts as Gradle when the project directory has no `pom.xml` but has
  `build.gradle` or `build.gradle.kts`. Only the defaults of `test-classes` and `report-dir` depend on it.
- **`isSet(key)`** tells whether the project set a parameter itself. [Project scan](project-scan.md) and the
  `applies()` methods of the guard groups use it: an explicit location must exist, a conventional one may be missing.
- **Shared state.** `config()` loads the rules once per run and `scan()` creates one [project scan](project-scan.md)
  per run; both are lazy and synchronized, so all guard groups share them. The engine creates one `GuardSettings` per
  discovery and passes it to all five groups.

> [!WARNING]
> Contradiction: the Javadoc in the code gives fixed Maven defaults. `GuardSettings.TEST_CLASSES` says "Default
> `target/test-classes`" and "checked by the architecture guard", and the
> [package documentation](../../src/main/java/eu/keystoneqa/guard/engine/package-info.java) lists
> `target/test-classes` and `target/keystoneqa-guards` as the defaults. The implementation (`testClasses()`,
> `reportDir()`) switches to `build/classes/java/test` and `build/keystoneqa-guards` for Gradle projects, and the
> test classes are also read by the code guard and the `steps.*` checks, as
> [configuration](../../docs/configuration.md#base-properties) says.

## Where in the code

[`GuardSettings.java`](../../src/main/java/eu/keystoneqa/guard/engine/GuardSettings.java), package-private in
`eu.keystoneqa.guard.engine`.

## See also

- [Guard engine](guard-engine.md)
- [Project scan](project-scan.md)
- [Guard config](guard-config.md)
- [Rules file](rules-file.md)
- [Check run pipeline](../concepts/check-run-pipeline.md)
