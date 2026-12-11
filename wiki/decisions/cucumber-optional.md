---
title: Cucumber optional
type: decision
summary: Cucumber is an optional dependency confined to the steps package, so API-only projects stay free of it and projects with feature files bring their own.
sources:
  - pom.xml
  - docs/development.md
  - docs/installation.md
  - docs/troubleshooting.md
  - CHANGELOG.md
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - src/it/api-only
  - src/it/features-without-cucumber
updated: 2026-12-09
---

# Cucumber optional

`keystoneqa-guard` declares Cucumber (`io.cucumber:cucumber-core`) as an `optional` Maven dependency, so it never
reaches a consumer's classpath through the library. Projects with feature files bring their own Cucumber; API-only
projects never get it. The [changelog](../sources/changelog.md) lists the change under *Changed*: "Cucumber is an
optional dependency".

## Context

- The library serves JUnit 5 projects "with or without Cucumber" ([README](../sources/readme.md)). An API-only
  project gets only the architecture and code guards and "needs neither Cucumber nor any configuration".
- Only two checks need Cucumber at run time: `steps.coverage` and `steps.no-unused` run a Cucumber dry-run
  ([installation 3.1](../../docs/installation.md#31-cucumber-projects),
  [feature guard](../entities/feature-guard.md)).
- The development guide states the rule as "it must never reach an API-only consumer"
  ([dependency rules](../../docs/development.md#dependency-rules)), next to the same rule for logging backends,
  AssertJ and `archunit-junit5`: consumers choose those.

## Decision

- `cucumber-core` is `<optional>true</optional>` in [`pom.xml`](../../pom.xml).
- Only `eu.keystoneqa.guard.steps` may reference `io.cucumber`; `ModuleArchitectureTest` enforces it
  ([steps package](../entities/steps-package.md)).
- `ProjectScan` checks for `io.cucumber.core.cli.Main` with `Class.forName` before running the dry-run, so the step
  classes are never loaded without Cucumber
  ([`ProjectScan.java`](../../src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java),
  [project scan](../entities/project-scan.md)).
- Without Cucumber, the two checks fail with a message that says what to add, instead of the engine failing:
  `The step definition checks run Cucumber, which is not on the test classpath: add the test dependency
  io.cucumber:cucumber-java (7.x)` ([troubleshooting](../../docs/troubleshooting.md#missing-setup)).

## Consequences

- API-only consumers keep a small classpath. The [`api-only`](../../src/it/api-only/verify.groovy) integration test
  lists the consumer's dependencies and fails if `io.cucumber`, `org.assertj`, `archunit-junit5` or `logback`
  appear.
- A project with feature files but no Cucumber still gets the other checks:
  [`features-without-cucumber`](../../src/it/features-without-cucumber/verify.groovy) expects two failures in the
  feature guard with the hint, a passing Gherkin guard, and no `NoClassDefFoundError`
  ([integration tests](../sources/integration-tests.md)).
- Cucumber projects add `cucumber-java` (and the Cucumber engine and BOM for their own scenarios); the supported
  range is Cucumber 7.x. Dependabot ignores Cucumber major updates, which would change that contract
  ([community files](../sources/community-files.md)).

## Alternatives

The sources describe the earlier state only implicitly: the changelog lists Cucumber becoming optional under
*Changed*, together with "leaner transitive dependencies".

> [!WARNING]
> Contradiction: the [`pom.xml`](../../pom.xml) comment on the optional dependency says "only steps.coverage needs
> it"; the installation manual, troubleshooting and the `features-without-cucumber` test say `steps.coverage` and
> `steps.no-unused` both need it ([pom](../sources/pom.md)).

## See also

- [Steps package](../entities/steps-package.md)
- [Project scan](../entities/project-scan.md)
- [Feature guard](../entities/feature-guard.md)
- [Java 17 baseline](java-17-baseline.md)
