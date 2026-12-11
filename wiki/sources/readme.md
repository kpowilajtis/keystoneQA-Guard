---
title: README
type: source
summary: The repository front page; what the library does, the five guards, the three-step quick start and where the documentation lives.
sources:
  - README.md
updated: 2026-12-11
---

# README

[`README.md`](../../README.md) is the front page of the repository. It says what `keystoneqa-guard` is (guards that
keep JUnit 5 test projects, with or without Cucumber, from [drifting](../concepts/drift.md)), lists the five guards
with their check prefixes, gives a three-step quick start and points to the documentation in `docs/`. Since the
documentation moved to `docs/`, the README is an overview with a quick start
([changelog](changelog.md)).

## Summary

- The page opens with the keystoneQA Guard logo (a dark-mode and a light variant from `docs/images/brand/`), then
  badges for CI, Maven Central and the licence. The logo is a brand asset that `NOTICE` excludes from the Apache
  licence while allowing its unmodified redistribution with the product ([community files](community-files.md)).
- The library is added as a test dependency. Its guards then run on every `mvn test`, next to the project's own
  tests, and fail the build on drift. No test class, runner or build plugin configuration is needed.
- The guards are a JUnit Platform test engine with the id `keystoneqa-guards`, registered through `ServiceLoader`,
  so Surefire, Gradle and IDEs pick them up like the Jupiter or Cucumber engine
  ([guard engine](../entities/guard-engine.md), [JUnit Platform engine decision](../decisions/junit-platform-engine.md)).
- A guard runs only when the project has something it checks: an API-only project without feature files gets
  the architecture and code guards (plus the reference guard when it has a `src/test/resources/environments`
  directory) and needs neither Cucumber nor configuration.

## Key points

| Guard (reported as) | Check prefix and count in the README | Wiki page |
|---|---|---|
| `KeystoneFeatureGuard` | `features.*` (2), `steps.*` (6) | [Feature guard](../entities/feature-guard.md) |
| `KeystoneGherkinGuard` | `gherkin.*` (8) | [Gherkin guard](../entities/gherkin-guard.md) |
| `KeystoneReferenceGuard` | `references.*` (8) | [Reference guard](../entities/reference-guard.md) |
| `KeystoneArchitectureGuard` | `architecture.*` (8) | [Architecture guard](../entities/architecture-guard.md) |
| `KeystoneCodeGuard` | `code.*` (7) | [Code guard](../entities/code-guard.md) |

The counts add up to the 39 checks the README and the [checks reference](docs-checks.md) name.

Quick start ([README, quick start](../../README.md#quick-start)):

1. **Dependency** `eu.keystoneqa:keystoneqa-guard:0.1.0`, scope `test`, from Maven Central. Requires Java 17+,
   JUnit 5.11+ (import `org.junit:junit-bom`) and Maven Surefire 3.x or Gradle `useJUnitPlatform()`; Cucumber 7.x
   only for projects with feature files ([Java 17 baseline](../decisions/java-17-baseline.md),
   [Cucumber optional](../decisions/cucumber-optional.md)).
2. **Base properties** in `src/test/resources/junit-platform.properties`. API-only projects need none; Cucumber
   projects declare `cucumber.glue` ([guard settings](../entities/guard-settings.md)).
3. **Rules** in `src/test/resources/keystoneqa-guards.yml`, optional for API-only projects; Cucumber projects declare
   their [tag taxonomy](../concepts/tag-taxonomy.md) ([rules file](../entities/rules-file.md)). The README shows the
   `yaml-language-server` schema comment pointing at the schema on the `main` branch.

After `mvn test` the guards appear in the Maven output as `KeystoneFeatureGuard`, ... and in the IDE as
*keystoneQA Guard: features*, *gherkin*, *references*, *architecture* and
*code*. Reports are written to `target/keystoneqa-guards/` after every run, passed or failed: `report.html`
([HTML report](../entities/html-report.md), shown in a screenshot with the verdict "5 of 39 checks fail"),
`report.md` for pull request comments
([guard report](../entities/guard-report.md)) and `report.sarif` ([SARIF report](../entities/sarif-report.md)).

Further points:

- Every convention is configurable; the defaults are a starting point. Working examples are the consumer projects
  in `src/it` ([integration tests](integration-tests.md)) and the example taxonomies of the user guide.
- Existing suites adopt the guards with a generated [baseline](../concepts/baseline.md) and reviewed, expiring
  [suppressions](../concepts/suppressions.md) ([adoption](../concepts/adoption.md)).
- Building: `mvn verify` runs tests, Javadoc and the consumer integration tests (JDK 17+, Maven 3.9+)
  ([development guide](docs-development.md)).
- A documentation table points to the installation manual, user guide, configuration reference, checks reference
  ("the 39 checks"), troubleshooting and the development guide ([docs index](docs-index.md)); changes are in
  `CHANGELOG.md`, planned guards in `PLANS.md` ([changelog](changelog.md), [plans](plans.md)).
- Contributing, code of conduct and private vulnerability reporting are in the [community files](community-files.md).
  The licence section names the Apache License 2.0 and adds that the keystoneQA names, logos and icons are brand
  assets not covered by it, which ship unmodified in the jar and in the generated reports, pointing to `NOTICE`.

> [!NOTE]
> Open question: the README tells users to take version `0.1.0` from Maven Central, while
> [`pom.xml`](../../pom.xml) is at `0.1.0-SNAPSHOT` and [`CHANGELOG.md`](../../CHANGELOG.md) has only an
> `[Unreleased]` section. The sources do not say whether `0.1.0` has been published yet.

## Pages fed

[Overview](../overview.md), [guard engine](../entities/guard-engine.md), the five guard pages,
[guard ordering](../concepts/guard-ordering.md), [CI integration](../concepts/ci-integration.md),
[docs index](docs-index.md), [installation manual](docs-installation.md).

## See also

- [Documentation index](docs-index.md)
- [Installation manual](docs-installation.md)
- [Changelog](changelog.md)
- [Roadmap](../concepts/roadmap.md)
