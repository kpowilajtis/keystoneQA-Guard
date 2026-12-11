# Changelog

All notable changes to `keystoneqa-guard` are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.1.1] - 2026-12-11

## [0.1.0] - 2026-12-11

### Added

- `keystoneqa.guard.continue-on-failure` (default `false`): `true` reports failing checks as skipped instead of
  failed, so the build goes on; in the guards-first Surefire setup the project's tests then still run. The guard
  report keeps the checks as failed.

- keystoneQA brand release 1.0: the HTML report uses the brand tokens (ink, cobalt, paper and dark surfaces, semantic
  status colors), Inter with a system fallback, a 2 px focus ring, 40 px controls, the keystoneQA Guard logo in the
  header (with "Guard" in the Guard green) and the Guard favicon, all inlined. The report opens in a dark theme and has
  a light/dark toggle that remembers the reader's choice; print stays light. The README shows the logo.

- 28 new checks, all defaulting to `fail` (adopt them with `-Dkeystoneqa.guard.baseline.update=true`):
  - `KeystoneGherkinGuard`: `gherkin.banned-phrases`, `single-when`, `max-steps`, `unique-scenario-names`,
    `scenario-outline-rows`, `no-empty-feature`, `title-case`, `background-size`.
  - `KeystoneReferenceGuard`: `references.path-matches-service`, `service-is-configured`, `personas-are-defined`,
    `resources-exist`, `no-orphan-resources`, `environment-parity`, `perf-sla-matches-simulation`, `tag-targets`.
  - `KeystoneFeatureGuard`: `steps.no-unused`, `no-near-duplicates`, `cucumber-expressions-only`,
    `parameter-types-registered`, `max-length`.
  - `KeystoneCodeGuard`: `code.forbidden-apis`, `naming`, `todo-has-issue`, `no-hardcoded-urls`,
    `no-hardcoded-credentials`, `no-test-order-dependency`, `assertions-library`.
- Tag taxonomy: `allowed-if` restricts a group to features or scenarios carrying one of its condition tags (for
  example page tags only with `@ui`); combined with `required-if` a group is mandatory in one context and forbidden
  elsewhere.
- `references.tag-targets` with `references.tag-target-list`: tag families point to a class (`{Name}Page` in
  `..pages..`) or a test resource (`data/{name}.csv`). Empty, and therefore inactive, by default.
- Project-specific conventions are opt-in: `references.path-matches-service` is inactive until
  `references.service-path-pattern` describes the service folder, and compares folder and tag ignoring case and
  separators (`user-roles/` matches `@service_userRoles`). `references.persona-keys` defaults to
  `persona.{persona}.username` only.
- Documentation: example taxonomies for API, UI and mixed suites; no tag is built in.
- HTML report `target/keystoneqa-guards/report.html`, rewritten after every check whether it passes or fails: the
  verdict, a ring chart of check results, a stacked bar per guard, one section per guard with its checks and their
  violations, links to the files, status filters and search. Self-contained (works offline), light and dark, responsive. A failing guard now names
  this file.
- SARIF 2.1.0 report `target/keystoneqa-guards/report.sarif`: new violations with file, line and a line-independent
  fingerprint, for GitHub code scanning and other SARIF tools.
- `code.assertion-library`, `code.banned-assertions` and `code.banned-assertions-in-steps`: `code.assertions-library`
  works with any assertion library. The defaults keep AssertJ.
- `references.perf-simulation-suffix` and `references.perf-simulation-base-classes`: simulations of JMeter DSL, k6
  wrappers or other tools are found besides Gatling's.
- Environment files may be YAML (`<environment>.yml` or `.yaml`), flattened to dot-separated keys, as well as
  `.properties`. Violations name the actual file.
- Published to Maven Central under the Apache License 2.0, with GPG signatures and a CycloneDX SBOM; no repository
  declaration or token is needed any more. The jar contains `META-INF/LICENSE` and `META-INF/NOTICE`; `NOTICE` sets
  the terms for the keystoneQA brand assets, which are not covered by the Apache License.
- GitHub Actions: CI on JDK 17, 21 and 25 on Linux and JDK 21 on Windows, release to Maven Central on a version tag,
  CodeQL and Dependabot. `CONTRIBUTING.md`, `SECURITY.md`, `CODE_OF_CONDUCT.md`, issue and pull request templates.
- Documented API stability and versioning policy (development guide).
- Settings for the new checks in the `steps`, `gherkin`, `references` and `code` sections of `keystoneqa-guards.yml`
  (limits, phrase and API lists, naming rules, key templates), validated with their YAML path.
- Base properties `keystoneqa.guard.test-sources`, `keystoneqa.guard.test-resources` and
  `keystoneqa.guard.environments-dir`.
- Public API for the new checks: `gherkin` (Gherkin parser, `GherkinChecks`), `references`, `code` (Java lexer,
  `SourceChecks`, `CodeRules`) and `StepHygiene`.
- The guards run as a JUnit Platform engine (`keystoneqa-guards`): adding the dependency is enough, with no test class
  or Surefire configuration in the project.
- Base properties as JUnit configuration parameters (`keystoneqa.guard.*`), with conventions for Maven and Gradle.
- A Surefire `-Dtest=...` selection applies to the guards like to any test class.
- Consumer integration tests (`src/it`): API-only, compliant and drifting Cucumber projects, feature files without
  Cucumber, and the guards in their own Surefire execution before the tests.
- Documentation: running the guards before the tests, so a failing guard stops the build before the test run
  (separate Surefire execution or Gradle task; installation manual 3.4).
- Jar manifest with `Implementation-Version` and `Automatic-Module-Name: eu.keystoneqa.guard`; reproducible builds.
- Documentation in `docs/`: installation manual, user guide, configuration and checks reference, troubleshooting and
  development guide. The README is now an overview with a quick start.

### Changed

- `architecture.steps-do-not-use-playwright` is now `architecture.steps-do-not-use-ui-driver` and also keeps Selenium
  WebDriver (`org.openqa.selenium..`) and Selenide (`com.codeborne.selenide..`) out of step definitions, besides
  Playwright. Rename the key under `architecture.rules` and the check id in baselines and suppressions. The Java API
  `KeystoneRules.stepsDoNotUsePlaywright` is now `stepsDoNotUseUiDriver`, with the packages in `UI_DRIVER_PACKAGES`.
  The hint of `architecture.no-thread-sleep` no longer names Playwright only.
- `references.perf-sla-matches-simulation` passes when there are no environment files (projects that keep their
  configuration in Maven profiles or elsewhere), instead of reporting every simulation.
- `-Dkeystoneqa.guard.baseline.update=true` drops the baseline sections of unknown (renamed or removed) checks with a
  warning, instead of failing like the normal run; the file no longer has to be edited by hand.

- Product name spelled `keystoneQA Guard` everywhere it is displayed: engine and guard display names (for example
  `keystoneQA Guard: features`), report titles, baseline header, SARIF tool name, Maven `name` and documentation.
  Package names, artifact ids and property keys are unchanged.
- Requires Java 17 or newer (was 21).
- The JSON Schema `$id` and the documented `yaml-language-server` URL point to the schema in the GitHub repository.
- ArchUnit 1.5.1 (reads class files of Java 25) and Jackson 2.23.0.
- Renamed from `keystoneqa-testkit` to `eu.keystoneqa:keystoneqa-guard`; packages moved from `eu.keystoneqa.testkit`
  to `eu.keystoneqa.guard` (the engine package is `eu.keystoneqa.guard.engine`), module name `eu.keystoneqa.guard`.
- Guards apply only when the project has something to check: an API-only project gets no feature checks (previously
  three skipped tests). An explicitly configured `features-dir` or `test-classes` that does not exist fails the guard.
- Cucumber is an optional dependency, and `steps.coverage` and `steps.no-unused` explain how to add it when feature
  files exist without it.
- Feature files, compiled classes and the Cucumber dry-run are read once per run and shared by all guards.
- Leaner transitive dependencies: `archunit` instead of `archunit-junit5`; AssertJ is no longer a dependency.

### Removed

- Publishing to the GitLab package registry, `.gitlab-ci.yml` and `ci_settings.xml`.
- The test classes `KeystoneFeatureGuardTest` and `KeystoneArchitectureGuardTest`, replaced by the engine.

