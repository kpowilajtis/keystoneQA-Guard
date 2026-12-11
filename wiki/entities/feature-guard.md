---
title: Feature guard
type: entity
summary: KeystoneFeatureGuard runs the features.* and steps.* checks, keeping feature files and their step definitions consistent; contributed only when the project has feature files.
sources:
  - docs/checks.md
  - docs/configuration.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
updated: 2026-12-09
---

# Feature guard

`KeystoneFeatureGuard` is the guard group that keeps the `.feature` files and their Cucumber step definitions
consistent as a suite grows. It runs eight [checks](../concepts/check.md): two `features.*` checks on the feature
files themselves ([tag taxonomy](../concepts/tag-taxonomy.md) and kebab-case paths) and six `steps.*` checks on the
step definitions (coverage, unused, near duplicates, Cucumber expressions, parameter types, length). Like every guard
it is a group of tests of the [guard engine](guard-engine.md): group id `features`, shown as
`keystoneQA Guard: features`, one test per check.

## When it runs

The guard is contributed at discovery only when `applies()` is true
([code](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java)):

- `keystoneqa.guard.features-dir` is set explicitly, or
- the features directory (default `src/test/resources/features`) is a directory that contains at least one
  `.feature` file (`ProjectScan.hasFeatureFiles`).

An API-only project without feature files therefore shows no feature checks at all. When the directory is set
explicitly but holds no feature files, every check fails with
`No feature files in <dir>, the directory configured as keystoneqa.guard.features-dir; fix the path or remove the parameter`
([configuration](../../docs/configuration.md#base-properties)). The [Gherkin guard](gherkin-guard.md) uses the same
condition.

> [!WARNING]
> Contradiction: [docs/checks.md](../../docs/checks.md#checks-reference) says "has feature files" means that
> `keystoneqa.guard.features-dir` exists. `KeystoneFeatureGuard.applies()` and `ProjectScan.hasFeatureFiles` require
> the default directory to exist *and* contain at least one `.feature` file, or the property to be set explicitly.

Inputs beyond the feature files:

- `steps.coverage` and `steps.no-unused` share one Cucumber dry-run (`ProjectScan.dryRun()`); they need
  `cucumber.glue` in `junit-platform.properties`, `io.cucumber:cucumber-java` 7.x on the test classpath and the
  features at `keystoneqa.guard.features` (default `classpath:features`). A `-Dcucumber.filter.tags` of the current
  run is ignored, so every feature is covered.
- `steps.no-unused`, `steps.no-near-duplicates`, `steps.cucumber-expressions-only`,
  `steps.parameter-types-registered` and `steps.max-length` read the compiled test classes
  (`keystoneqa.guard.test-classes`); `ProjectScan.classes()` fails with `No compiled test classes in <dir>, ...` when
  that directory does not exist. `steps.max-length` also reads the test sources (`keystoneqa.guard.test-sources`).
- `features.tag-taxonomy` needs a `keystoneqa-guards.yml` on the test classpath with `tags.groups`.

## Checks

All default severities are `fail` in
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml), matching the
[configuration reference](../../docs/configuration.md#features). The test name is `<id>: <description>`.

| Id | Test description | Catches | Default | Key settings |
|---|---|---|---|---|
| [`features.tag-taxonomy`](../../docs/checks.md#featurestag-taxonomy) | every feature follows the tag taxonomy | Unknown tags, tags on the wrong line (`applies-to`), too few or too many tags of a group | `fail` | `tags.groups`, `tags.unknown-tags` (`fail` or `ignore`, default `fail`) |
| [`features.kebab-case-paths`](../../docs/checks.md#featureskebab-case-paths) | feature paths are kebab-case | Feature files and folders not matching `[a-z0-9]+(-[a-z0-9]+)*` | `fail` | none |
| [`steps.coverage`](../../docs/checks.md#stepscoverage) | every step has exactly one step definition | Undefined and ambiguous steps, found by a Cucumber dry-run | `fail` | `cucumber.glue`, `keystoneqa.guard.features` |
| [`steps.no-unused`](../../docs/checks.md#stepsno-unused) | every step definition is used | Project step definitions no Gherkin step uses (library steps outside `test-classes` are not reported) | `fail` | same dry-run as `steps.coverage` |
| [`steps.no-near-duplicates`](../../docs/checks.md#stepsno-near-duplicates) | no near-duplicate step expressions | Step expressions whose normalised Levenshtein distance is at most the threshold | `fail` | `steps.near-duplicate-threshold` (`0.1`) |
| [`steps.cucumber-expressions-only`](../../docs/checks.md#stepscucumber-expressions-only) | step definitions use Cucumber expressions | Step expressions that are regular expressions (start with `^` or end with `$`) | `fail` | none |
| [`steps.parameter-types-registered`](../../docs/checks.md#stepsparameter-types-registered) | parameter types are registered once, in one package | `@ParameterType` methods outside the parameter types package, and duplicate registrations | `fail` | `steps.parameter-types-package` (falls back to `architecture.packages.steps`, `..steps..`) |
| [`steps.max-length`](../../docs/checks.md#stepsmax-length) | step definitions are short | Step methods with more statements than the limit (every `;` plus `if`, `for`, `while`, `do`, `switch`, `try`) | `fail` | `steps.max-statements` (`10`) |

The fallback of `steps.parameter-types-package` to `architecture.packages.steps` is in the guard itself
(`parameterTypesPackage`); the key has no entry in the defaults file.

## Violations

Feature-file violations start with the path below the features directory and the line of the `Feature:` line,
scenario or `Examples` block; step-definition violations start with the method and `(File.java:line)`. Examples from
[docs/checks.md](../../docs/checks.md#feature-checks):

```
features/checkout/pay-order.feature:2 Feature: unknown tag @smoke - use a tag of tags.groups in keystoneqa-guards.yml or add it there
Checkout/PayOrder.feature (PayOrder.feature) is not kebab-case
features/checkout/pay-order.feature:6 Scenario 'Customer pays': undefined step "When the customer pays by card"
com.example.steps.OrderSteps.theCustomerPays() (OrderSteps.java:52) has more than 10 statements - move the logic to the domain layer and keep the step a one-liner
```

For a `Scenario Outline`, `features.tag-taxonomy` reports each `Examples` block separately, for example
`Scenario 'Customer pays [Examples: cards]'`. Missing prerequisites fail the check with a setup message instead of
violations, for example
`Projects with feature files must define their tag taxonomy in keystoneqa-guards.yml on the test classpath (src/test/resources)`
or `Declare the glue packages as cucumber.glue in src/test/resources/junit-platform.properties`. When Cucumber fails
for another reason, `steps.coverage` reports
`Cucumber dry-run failed with exit status N (no undefined or ambiguous step reported) - see the console`.

How a violation becomes a pass, warning or failure is the same for every guard: see
[enforcement](enforcement.md) and [severity](../concepts/severity.md).

## Where in the code

| What | Where |
|---|---|
| Guard group, check ids, dispatch | [`engine/KeystoneFeatureGuard.java`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java) |
| `applies()` condition, dry-run, class and source loading | [`engine/ProjectScan.java`](../../src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java), see [project scan](project-scan.md) |
| `features.*` checks (`FeatureChecks`, `TagTaxonomy`) | [tags package](tags-package.md) |
| `steps.*` checks (`StepHygiene`, dry-run) | [steps package](steps-package.md) |
| Default severities and limits | [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) |

## See also

- [Gherkin guard](gherkin-guard.md), the other guard on feature files.
- [Tag taxonomy](../concepts/tag-taxonomy.md) and [rules file](rules-file.md).
- [Checks reference](../sources/docs-checks.md) and [configuration reference](../sources/docs-configuration.md).
- [Cucumber as an optional dependency](../decisions/cucumber-optional.md).
- [Guard engine](guard-engine.md) and [check run pipeline](../concepts/check-run-pipeline.md).
