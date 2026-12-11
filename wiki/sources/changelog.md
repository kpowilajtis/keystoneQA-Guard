---
title: Changelog
type: source
summary: CHANGELOG.md in Keep a Changelog format; so far one Unreleased section with the engine, 28 new checks, the reports, Maven Central publishing, Java 17 and the rename from keystoneqa-testkit.
sources:
  - CHANGELOG.md
updated: 2026-12-09
---

# Changelog

[`CHANGELOG.md`](../../CHANGELOG.md) records the notable changes of `keystoneqa-guard` in
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) format, with Semantic Versioning. It has a single
`[Unreleased]` section so far; there is no dated release section.

## Summary

### Added

- **New checks**, all defaulting to `fail` and adopted with `-Dkeystoneqa.guard.baseline.update=true`: eight
  `gherkin.*` ([Gherkin guard](../entities/gherkin-guard.md)), eight `references.*`
  ([reference guard](../entities/reference-guard.md)), five `steps.*` ([feature guard](../entities/feature-guard.md))
  and seven `code.*` ([code guard](../entities/code-guard.md)).
- **Tag taxonomy:** `allowed-if`, which together with `required-if` makes a group mandatory in one context and
  forbidden elsewhere ([tag taxonomy](../concepts/tag-taxonomy.md)); `references.tag-targets`
  ([tag targets](../concepts/tag-targets.md)).
- **Opt-in project conventions:** `references.path-matches-service` inactive until
  `references.service-path-pattern` is set; `references.persona-keys` defaults to `persona.{persona}.username`.
  No tag is built in ([generic tagging](../decisions/generic-tagging.md)).
- **Reports:** a self-contained HTML report written after every run, passed or failed
  ([HTML report](../entities/html-report.md)), and a SARIF 2.1.0 report with line-independent fingerprints
  ([SARIF report](../entities/sarif-report.md)).
- **Configurable assertions and performance tools:** `code.assertion-library`, `code.banned-assertions`,
  `code.banned-assertions-in-steps`; `references.perf-simulation-suffix` and `perf-simulation-base-classes`.
- **Environment files** in YAML as well as `.properties`
  ([environments, services and personas](../concepts/environments-services-personas.md)).
- **Publishing** to Maven Central under Apache 2.0, GPG-signed, with a CycloneDX SBOM; no repository declaration or
  token needed ([pom](pom.md)).
- **GitHub Actions** CI, release, CodeQL and Dependabot; `CONTRIBUTING.md`, `SECURITY.md`, `CODE_OF_CONDUCT.md`,
  issue and pull request templates ([CI workflows](ci-workflows.md), [community files](community-files.md)).
- **Engine:** the guards run as the JUnit Platform engine `keystoneqa-guards`, with base properties as JUnit
  configuration parameters and Surefire `-Dtest` applied to the guards
  ([guard engine](../entities/guard-engine.md), [Surefire test filter](../entities/surefire-test-filter.md)).
- **Consumer integration tests** in `src/it`, including the guards in their own Surefire execution before the tests
  ([integration tests](integration-tests.md)), and documentation of running the guards first (installation 3.4,
  [guard ordering](../concepts/guard-ordering.md)).
- Jar manifest with `Implementation-Version` and `Automatic-Module-Name`; reproducible builds; documentation in
  `docs/`; a documented API stability and versioning policy.

### Changed

- **Requires Java 17 or newer (was 21)** ([Java 17 baseline](../decisions/java-17-baseline.md)).
- ArchUnit 1.5.1 (reads Java 25 class files) and Jackson 2.23.0.
- **Renamed** from `keystoneqa-testkit` to `eu.keystoneqa:keystoneqa-guard`; packages from `eu.keystoneqa.testkit` to
  `eu.keystoneqa.guard`.
- Guards apply only when the project has something to check; an explicitly configured `features-dir` or
  `test-classes` that does not exist fails the guard.
- **Cucumber is an optional dependency** ([Cucumber optional](../decisions/cucumber-optional.md)).
- Feature files, compiled classes and the dry-run are read once per run and shared
  ([project scan](../entities/project-scan.md)).
- Leaner transitive dependencies: `archunit` instead of `archunit-junit5`, no AssertJ.

### Removed

- Publishing to the GitLab package registry, `.gitlab-ci.yml` and `ci_settings.xml`.
- The test classes `KeystoneFeatureGuardTest` and `KeystoneArchitectureGuardTest`, replaced by the engine
  ([JUnit Platform engine decision](../decisions/junit-platform-engine.md)).

## Key points

- The changelog is the first thing to read when upgrading; *Changed* and *Removed* need attention
  ([installation manual](docs-installation.md)).
- Contributors add a line under *Unreleased* with every user-facing change ([community files](community-files.md)).
- On release, the `[Unreleased]` entries move under a dated version heading ([development guide](docs-development.md)).

> [!WARNING]
> Contradiction: the changelog announces "29 new checks", but the list under it names 28 (8 `gherkin`, 8
> `references`, 5 `steps`, 7 `code`), [PLANS.md](../../PLANS.md) says "28 checks" are implemented, and 39 total
> checks minus the 11 earlier ones (`features.*` 2, `steps.coverage`, `architecture.*` 8) is 28.

> [!WARNING]
> Contradiction: the changelog says "CI on JDK 17, 21 and 25 (Linux and Windows)".
> [`ci.yml`](../../.github/workflows/ci.yml) runs 17, 21 and 25 on Ubuntu and only 21 on Windows, as the
> [development guide](../../docs/development.md#ci-githubworkflows) says.

## Pages fed

[Roadmap](../concepts/roadmap.md), [Java 17 baseline](../decisions/java-17-baseline.md),
[Cucumber optional](../decisions/cucumber-optional.md), [guard ordering](../concepts/guard-ordering.md),
[CI workflows](ci-workflows.md), the guard and report entity pages.

## See also

- [Plans](plans.md)
- [Development guide](docs-development.md)
- [README](readme.md)
