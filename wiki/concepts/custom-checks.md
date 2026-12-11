---
title: Custom checks
type: concept
summary: How a project adds its own checks as ordinary JUnit tests from the public building blocks, and how GuardEnforcer gives them severity, baseline and report without touching the guards' configuration.
sources:
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/enforcement/Baseline.java
  - src/main/java/eu/keystoneqa/guard/enforcement/CheckResult.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java
  - src/main/java/eu/keystoneqa/guard/enforcement/HtmlReport.java
  - src/main/java/eu/keystoneqa/guard/engine/Enforcement.java
updated: 2026-12-11
---

# Custom checks

"The building blocks of the guards are public API in `eu.keystoneqa.guard.*`, so a project can add stricter checks as
ordinary JUnit tests" ([user guide §13](../../docs/user-guide.md#13-writing-your-own-checks)). A custom check is a
project's own test; it runs in the project's normal test engine, not in the [guard engine](../entities/guard-engine.md).

## Building blocks

| Class | Use |
|---|---|
| `GuardConfig.load("keystoneqa-guards.yml")` | The merged, validated rules ([guard config](../entities/guard-config.md)). |
| `TagTaxonomy.from(config.tags())` | The [tag taxonomy](tag-taxonomy.md), ready to validate parsed features. |
| `FeatureChecks.tagViolations(dir, taxonomy)`, `tagTaxonomyTests(dir, taxonomy)` | Tag violations as a list, or one JUnit dynamic test per feature file. |
| `FeatureChecks.kebabCaseViolations(dir)`, `assertKebabCasePaths(dir)`, `featureFiles(dir)` | Feature path checks and listing. |
| `StepDefinitionCoverage.violations("classpath:features", glue...)`, `dryRun(...)`, `analyse(...)` | Undefined and ambiguous steps, dry-run exit status, step definitions with usage. Needs `cucumber-java`. |
| `StepHygiene.*` | The `steps.*` checks on compiled classes. |
| `GherkinFeature.read(dir, file)`, `GherkinChecks.*` | Parsed features and the `gherkin.*` checks. |
| `Environments.read(dir)`, `ReferenceChecks.*` | Environment properties and the `references.*` checks. |
| `JavaSource.readAll(dir)`, `SourceChecks.*`, `CodeRules.*` | Tokenised test sources and the `code.*` checks. |
| `KeystoneRules.*` | The ArchUnit rules of the architecture guard, reusable with other packages. |
| `GuardEnforcer`, `Baseline`, `GuardReport`, `CheckResult` | Severity, suppressions, baseline and report for your own violations. |

## Documented examples

1. **A stricter tag check for one folder** - a `@TestFactory` returning
   `FeatureChecks.tagTaxonomyTests(Path.of("src/test/resources/features/payment"), TagTaxonomy.from(config.tags()))`,
   one dynamic test per feature file so the IDE shows each file.
2. **An ArchUnit rule for another package** - `KeystoneRules.packageDoesNotDependOn("..support..", "..steps..", "io.cucumber..")`
   in an `@AnalyzeClasses` test. This needs `com.tngtech.archunit:archunit-junit5` in the project's test dependencies;
   keystoneqa-guard does not bring the ArchUnit JUnit engine.
3. **An own check with severity, baseline and report:**

```java
List<String> violations = findFeaturesWithoutDescription();          // one line per violation
Path baselineFile = Path.of("src/test/resources/project-guards-baseline.yml");
CheckResult result = new GuardEnforcer(List.of(), Baseline.load(baselineFile), LocalDate.now())
        .evaluate("project.feature-descriptions", Severity.FAIL, violations);
new GuardReport(Path.of("target/keystoneqa-guards")).write(result);
if (result.status() == CheckResult.Status.FAIL) {
    throw new AssertionError(result.describeProblems());
}
```

`GuardEnforcer` takes the suppressions, a `Baseline` and today's date, and classifies each violation as suppressed,
baselined or new; "it does no I/O" ([enforcement](../entities/enforcement.md)). The result carries a
[check status](check-status.md). Each violation line should identify the problem without a line number, as the
built-in checks do ([violation identity](violation-identity.md)).

## Rules for own check ids

- Own [check ids](check.md) are unknown to `keystoneqa-guards.yml`, so they cannot be configured or suppressed there.
- They must not be written to the guards' [baseline file](../entities/baseline-file.md), which rejects unknown check
  ids in a normal run and drops their sections when it is regenerated. Use a separate baseline file, as
  `project-guards-baseline.yml` above.
- Writing to the same report directory adds the check to `report.html`, `report.md` and `report.sarif`. The HTML report
  shows a check whose prefix belongs to no guard in its own section, named after the prefix (for example
  "Project checks", "Checks added by the project.") ([HTML report](../entities/html-report.md)).

To propose a check for every project instead, see the development guide ([docs-development](../sources/docs-development.md));
the roadmap lists the rules every new guard follows ([roadmap](roadmap.md)).

## See also

- [Check](check.md)
- [Enforcement](../entities/enforcement.md)
- [Guard report](../entities/guard-report.md)
- [Baseline](baseline.md)
