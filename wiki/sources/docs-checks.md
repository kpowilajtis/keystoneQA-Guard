---
title: Checks reference (docs/checks.md)
type: source
summary: The user-facing catalogue of all 39 checks in five guards, with what each finds, why, sample violations and the fix.
sources:
  - docs/checks.md
updated: 2026-12-11
---

# Checks reference (docs/checks.md)

[`docs/checks.md`](../../docs/checks.md) is the reference for every [check](../concepts/check.md) of
keystoneqa-guard. It opens with a table of all 39 check ids, the guard that runs each one and when that guard runs.
It then has one section per check with the same parts: **Finds**, **Why**, sample **Violations**, **Fix** and, where
needed, **Requires**. Each check has a [severity](../concepts/severity.md) in `keystoneqa-guards.yml` (default `fail`)
and can be [baselined](../concepts/baseline.md) and [suppressed](../concepts/suppressions.md) by its id.

## Summary

| Section | Guard | Checks | Runs when |
|---|---|---|---|
| [Feature checks](../../docs/checks.md#feature-checks) | [feature guard](../entities/feature-guard.md) | `features.*` (2), `steps.*` (6) | the project has feature files |
| [Gherkin checks](../../docs/checks.md#gherkin-checks) | [Gherkin guard](../entities/gherkin-guard.md) | `gherkin.*` (8) | the project has feature files |
| [Reference checks](../../docs/checks.md#reference-checks) | [reference guard](../entities/reference-guard.md) | `references.*` (8) | the project has feature files or environment files |
| [Architecture checks](../../docs/checks.md#architecture-checks) | [architecture guard](../entities/architecture-guard.md) | `architecture.*` (8) | the project has compiled test classes |
| [Code checks](../../docs/checks.md#code-checks) | [code guard](../entities/code-guard.md) | `code.*` (7) | the project has compiled test classes |

## Key points

- **When a guard runs.** The document defines "has feature files" as: `keystoneqa.guard.features-dir` is set, or
  the default `src/test/resources/features` exists and contains at least one `.feature` file; "has environment
  files" as: `keystoneqa.guard.environments-dir` is set, or the default `src/test/resources/environments` exists;
  "has compiled test classes" as: `keystoneqa.guard.test-classes` is set, or the default (Maven
  `target/test-classes`, Gradle `build/classes/java/test`) exists. A directory set explicitly that does not exist
  fails the checks that read it. This matches the `applies()` methods of the guards.
- **Violation format.** Every violation starts with its location: `file:line`, or the class and `(File.java:line)`.
  The line number is removed from the key used by the baseline and suppressions, so editing a file above a baselined
  violation does not make it new ([violation identity](../concepts/violation-identity.md)).
- **Inputs per guard.** Feature checks read `.feature` files as text and need no environment; Gherkin checks read the
  parsed features and skip features whose `# language:` is not English; reference checks read features, test sources,
  test resources and environment files (`.properties`, `.yml`, `.yaml`, YAML flattened to dot-separated keys);
  architecture checks run [ArchUnit](https://www.archunit.org) on the compiled test classes; code checks use the
  compiled classes for four checks and the test sources for three.
- **Opt-in checks.** `references.path-matches-service` is inactive until `references.service-path-pattern` is set,
  and `references.tag-targets` until `references.tag-target-list` has entries. A reference check whose input does
  not exist passes; that includes `references.perf-sla-matches-simulation` without environment files, which then has
  nothing to compare and does not verify SLAs kept elsewhere (Maven profiles, system properties). A package-based architecture rule whose pattern matches no class passes.
- **HTTP clients in steps.** `architecture.steps-do-not-call-http` covers RestAssured only; the document notes that
  other clients (OkHttp, the JDK `HttpClient`, Spring `WebClient`) are not covered yet and links the planned
  configurable client list ([PLANS.md §9](../../PLANS.md#9-configurable-http-clients-for-steps),
  [roadmap](../concepts/roadmap.md)).
- **Requirements of `features.tag-taxonomy` and the step checks.** The tag check needs a `keystoneqa-guards.yml` with
  `tags.groups`. `steps.coverage` and `steps.no-unused` share one Cucumber dry-run and need `cucumber.glue` and
  `io.cucumber:cucumber-java` 7.x on the test classpath.
- **Problems that fail any check.** Besides its own violations, every check with severity `fail` also fails on stale
  baseline entries, expired suppressions and suppressions that match nothing
  ([housekeeping problems](../concepts/housekeeping-problems.md),
  [section](../../docs/checks.md#problems-that-fail-any-check)).

## Pages fed

- Guards: [feature guard](../entities/feature-guard.md), [Gherkin guard](../entities/gherkin-guard.md),
  [reference guard](../entities/reference-guard.md), [architecture guard](../entities/architecture-guard.md),
  [code guard](../entities/code-guard.md).
- Concepts: [check](../concepts/check.md), [severity](../concepts/severity.md),
  [violation identity](../concepts/violation-identity.md), [baseline](../concepts/baseline.md),
  [suppressions](../concepts/suppressions.md), [housekeeping problems](../concepts/housekeeping-problems.md),
  [tag taxonomy](../concepts/tag-taxonomy.md), [tag targets](../concepts/tag-targets.md),
  [environments, services and personas](../concepts/environments-services-personas.md).
- Implementation packages: [tags](../entities/tags-package.md), [steps](../entities/steps-package.md),
  [gherkin](../entities/gherkin-package.md), [references](../entities/references-package.md),
  [architecture](../entities/architecture-package.md), [code](../entities/code-package.md).

## See also

- [Configuration reference](docs-configuration.md), where every check's severity and settings are configured.
- [User guide](docs-user-guide.md), for dealing with violations.
- [Check](../concepts/check.md) and [drift](../concepts/drift.md).
