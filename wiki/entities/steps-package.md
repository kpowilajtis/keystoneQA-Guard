---
title: Steps package
type: entity
summary: eu.keystoneqa.guard.steps implements the steps.* checks with one Cucumber dry-run (coverage, unused steps) and ArchUnit-based hygiene checks on the compiled step definitions.
sources:
  - src/main/java/eu/keystoneqa/guard/steps
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - docs/checks.md
updated: 2026-12-09
---

# Steps package

`eu.keystoneqa.guard.steps` implements the six `steps.*` checks of the [feature guard](feature-guard.md). Two of them
(`steps.coverage`, `steps.no-unused`) run Cucumber in dry-run mode, so they need Cucumber on the test classpath; the
other four read the compiled test classes with ArchUnit and, for `steps.max-length`, the tokenised test sources of the
[code package](code-package.md). They find step definitions by annotation name, so they do not need Cucumber.

## Classes

| Class | Responsibility |
|---|---|
| [`StepDefinitionCoverage`](../../src/main/java/eu/keystoneqa/guard/steps/StepDefinitionCoverage.java) | Runs `io.cucumber.core.cli.Main` with `--dry-run` and collects undefined/ambiguous steps and step definition usage. |
| [`StepIssueCollector`](../../src/main/java/eu/keystoneqa/guard/steps/StepIssueCollector.java) | Cucumber plugin: writes one line per `UNDEFINED` or `AMBIGUOUS` step to a file when the run finishes. |
| [`StepUsageCollector`](../../src/main/java/eu/keystoneqa/guard/steps/StepUsageCollector.java) | Cucumber plugin: writes every defined step (`used`/`unused`, location, pattern, tab-separated) to a file. |
| [`StepDryRun`](../../src/main/java/eu/keystoneqa/guard/steps/StepDryRun.java) | Result record (issues, definitions) free of Cucumber types. |
| [`StepHygiene`](../../src/main/java/eu/keystoneqa/guard/steps/StepHygiene.java) | Unused, near-duplicate, regex, parameter type and length checks on step definitions. |

## The dry-run

`StepDefinitionCoverage.analyse(features, glue...)` creates two temporary files, runs Cucumber with
`--dry-run --monochrome --plugin summary`, both collector plugins (`<class>:<file>`), one `--glue` per package and the
feature location, then reads the files back and deletes them. Details:

- The system property `cucumber.filter.tags` is cleared for the run and restored afterwards, so a tag filter of the
  acceptance run does not narrow the check.
- The two plugins are public only because Cucumber instantiates plugins by class name. Issue lines look like
  `<uri>:<line> Scenario '<name>': undefined step "<keyword><text>"`; for ambiguous steps Cucumber's error message is
  appended with line breaks replaced by `; `.
- When Cucumber exits non-zero without reporting a step (for example a Gherkin syntax error), the single issue is
  `Cucumber dry-run failed with exit status N (no undefined or ambiguous step reported) - see the console`.
- `dryRun(...)` returns only the exit status and `violations(...)` only the issues; the engine uses `analyse`.

The [project scan](project-scan.md) runs the dry-run once per run and shares it between `steps.coverage` and
`steps.no-unused`. It takes the feature location from `keystoneqa.guard.features` and the glue from `cucumber.glue`,
and fails with a clear message when Cucumber is missing or `cucumber.glue` is not set (see
[Cucumber as an optional dependency](../decisions/cucumber-optional.md)).

## Hygiene checks

`StepHygiene.stepDefinitions(classes)` lists every method annotation whose type lives in a package matching
`io\.cucumber\.java\.[a-z_]+` (`io.cucumber.java.en.Given` and the other languages), including repeated annotations,
sorted by class and method name. Each entry keeps Cucumber's location format (`pkg.Class.method(params)`), the
keyword (annotation simple name) and the expression.

| Check id | Method | Algorithm |
|---|---|---|
| `steps.no-unused` | `noUnused(dryRun, classes)` | Every dry-run definition with `used = false` whose declaring class (location without method and parameters) is among the project's compiled classes. Library step definitions are skipped. |
| `steps.no-near-duplicates` | `noNearDuplicates(classes, threshold)` | See below. |
| `steps.cucumber-expressions-only` | `cucumberExpressionsOnly(classes)` | An expression that starts with `^` or ends with `$` is a regular expression. |
| `steps.parameter-types-registered` | `parameterTypesRegistered(classes, pkg)` | Every `@io.cucumber.java.ParameterType` method must be in a package matching the ArchUnit pattern, and each name (annotation `name`, else method name) may be registered once; repeats point at the first registration. |
| `steps.max-length` | `maxLength(classes, sources, max)` | Counts statements of each step method in its source file, see below. |

### Near duplicates

1. Each expression is normalised: lower case (root locale), every character that is not a letter, digit, `{`, `}`
   or whitespace replaced by a space, whitespace collapsed and trimmed.
2. Every pair of step definitions is compared (quadratic in the number of step annotations). Pairs whose length
   difference already exceeds `threshold × longest` are skipped, and so are pairs of two empty strings.
3. The Levenshtein distance is computed with two rolling rows; the pair is a near duplicate when
   `distance ≤ threshold × longest`. The threshold is `steps.near-duplicate-threshold` (default `0.1`).

Expressions that differ only by a trailing period or similar punctuation therefore have distance 0 and are always
reported.

> [!WARNING]
> Contradiction: the [checks reference](../../docs/checks.md#stepsno-near-duplicates) describes the normalisation
> as "lower case, whitespace collapsed"; `StepHygiene.normalise` also replaces punctuation and other non-word
> characters (except `{` and `}`) by spaces before the distance is computed, so for example a trailing period does
> not count at all.

### Statement count

`maxLength` maps each step method to its source by package plus the class's source file name (taken from the class
file), skips methods it cannot map, and asks [`JavaSource.statementCount`](code-package.md#statement-counting) for
the first declaration with that name and parameter count. A method annotated twice is counted once. The limit is
`steps.max-statements` (default `10`).

## Inputs

- Compiled test classes (`keystoneqa.guard.test-classes`) for all hygiene checks.
- Test sources (`keystoneqa.guard.test-sources`) for `steps.max-length`.
- The feature location and glue packages for the dry-run.
- `steps.parameter-types-package`, falling back to `architecture.packages.steps` when blank (resolved in
  `KeystoneFeatureGuard`).

## See also

- [Feature guard](feature-guard.md)
- [Code package](code-package.md)
- [Project scan](project-scan.md)
- [Tags package](tags-package.md)
- [Checks reference summary](../sources/docs-checks.md)
