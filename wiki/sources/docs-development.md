---
title: Development guide
type: source
summary: The maintainers' guide; build commands and artifacts, project layout, dependency rules, test suites, adding a check, the versioning contract, releasing to Maven Central and CI.
sources:
  - docs/development.md
  - .github/workflows/ci.yml
updated: 2026-12-11
---

# Development guide

[`docs/development.md`](../../docs/development.md) is written for maintainers of the library, not its users. It
describes how to build and test it, how the source tree is laid out, the rules that keep the consumer classpath
small, how to add a check, what counts as the public contract for versioning, how releases reach Maven Central and
what CI runs.

## Summary

- **Requirements:** JDK 17+ (CI also builds on 21 and 25) and Maven 3.9+, both checked by `maven-enforcer-plugin`
  ([pom](pom.md)).
- **Build** ([build](../../docs/development.md#build)): `mvn spotless:apply` formats with palantir-java-format
  (`mvn verify` fails on unformatted code, except on JDK 25); `mvn verify` runs unit, engine and architecture tests, Javadoc and the consumer
  integration tests; `-Dinvoker.skip` leaves the integration tests out; `-Dinvoker.test=api-only` runs one;
  `mvn install -DskipTests` installs a local snapshot.
- **Artifacts:** a reproducible jar (`project.build.outputTimestamp`) with `Automatic-Module-Name: eu.keystoneqa.guard`
  and `Implementation-Version` (reported by the engine to the JUnit Platform), sources jar, Javadoc jar, and a
  CycloneDX SBOM of the runtime dependencies. The Javadoc plugin uses doclint `all,-missing`: broken Javadoc (a bad
  `{@link}`, malformed HTML) fails the build, missing Javadoc such as a missing `@param` does not. The SBOM is written
  to `target/bom.json`, attached with the classifier `cyclonedx` and published as
  `keystoneqa-guard-<version>-cyclonedx.json`.
- **Project layout** ([project layout](../../docs/development.md#project-layout)): the packages `config`,
  `enforcement`, `engine`, `tags`, `gherkin`, `steps`, `references`, `code` and `architecture`, the engine
  registration under `META-INF/services`, `guards-defaults.yml` and the JSON Schema under `META-INF/keystoneqa`
  ([guard engine](../entities/guard-engine.md), [guard config](../entities/guard-config.md)).
- **Dependency rules** ([dependency rules](../../docs/development.md#dependency-rules)): Cucumber is optional and only
  `eu.keystoneqa.guard.steps` may reference it, enforced by `ModuleArchitectureTest`; `ProjectScan.dryRun()` checks for
  Cucumber with `Class.forName` first ([Cucumber optional](../decisions/cucumber-optional.md),
  [steps package](../entities/steps-package.md), [project scan](../entities/project-scan.md)). No logging backend,
  AssertJ or `archunit-junit5` in compile scope. The engine must not fail discovery: problems become failing checks.
- **Tests** ([tests](../../docs/development.md#tests)): unit tests per package, `GuardConfigSchemaTest` (schema and
  records agree), `KeystoneGuardEngineTest` on fixtures, `ModuleArchitectureTest`, and the
  [integration tests](integration-tests.md) in `src/it`.
- **Adding a check** ([adding a check](../../docs/development.md#adding-a-check)): severity component in the config
  record (the id is `<section>.<kebab-case component>`), default `fail` in `guards-defaults.yml`, schema entry,
  implementation returning line-independent violation strings, registration in a `GuardGroup`, tests, documentation
  in `checks.md`, `configuration.md`, the README and the changelog, and removal from `PLANS.md`
  ([check](../concepts/check.md), [custom checks](../concepts/custom-checks.md),
  [violation identity](../concepts/violation-identity.md)). A new check is a minor release.
- **Versioning** ([versioning and compatibility](../../docs/development.md#versioning-and-compatibility)): the public
  contract is the coordinates and engine id, base property names and defaults, `keystoneqa-guards.yml` keys and check
  ids, the baseline format and its violation keys, `checks/<check>.json` and the SARIF rule ids and fingerprints, and
  the public Java packages (`engine` is internal). Raising the Java or JUnit baseline is a major release. Before 1.0,
  minor versions may break things.
- **Supported platforms:** Java 17+, JUnit Platform 1.11+, Cucumber 7.x, Surefire 3.x, Gradle with
  `useJUnitPlatform()` ([Java 17 baseline](../decisions/java-17-baseline.md)).
- **Releasing** ([releasing](../../docs/development.md#releasing)): one-time setup of the Central Portal namespace,
  token, GPG key and a `maven-central` GitHub environment with four secrets; each release sets the version, moves the
  `[Unreleased]` changelog entries, tags `v<version>` and lets the release workflow publish
  ([CI workflows](ci-workflows.md)). The release profile can be tried locally with `mvn -P release verify -Dgpg.skip`.
- **CI** ([CI](../../docs/development.md#ci-githubworkflows)): a table of the four automation files (`ci.yml`
  runs `mvn verify` on JDK 17, 21 and 25 on Ubuntu and JDK 21 on Windows, with formatting checked on every JDK
  except 25, where `-Dspotless.check.skip=true` is set because the Palantir formatter uses javac internals that
  changed in JDK 25; it keeps integration-test logs on failure, and
  lints the wiki in a second job; Dependabot groups updates and ignores JUnit and Cucumber majors), and recommended
  repository settings (protected `main`, secret scanning with push protection, private vulnerability reporting,
  Discussions).
- **Project wiki** ([project wiki](../../docs/development.md#project-wiki)): introduces this wiki, its
  [schema](../AGENTS.md) and `wiki/tools/wiki.py`; changed sources are ingested in the same pull request, and CI lints
  the wiki. The layout also lists `wiki/` and the root `AGENTS.md` and `CLAUDE.md` for coding agents.
- **Code conventions:** Spotless, `.editorconfig`, Javadoc on every public type and method (doclint only fails the
  build on broken Javadoc, so reviews check that it is there), messages treated as user
  documentation and covered by tests, records for configuration, no mutable static state.

## Key points

- When a change affects what a consumer sees (messages, which checks run, the classpath), extend or add an
  integration test.
- The integration-test table describes three builds of `guards-first` (failing guard, passing guards,
  `-Dtest=OrderTest`); the project also runs a fourth build with `keystoneqa.guard.continue-on-failure=true`
  ([`invoker.properties`](../../src/it/guards-first/invoker.properties), [integration tests](integration-tests.md)).
- When `versions:set` does not update `project.build.outputTimestamp`, set it by hand to keep builds reproducible.
- The schema URL on `main` is what projects reference; a release tag pins it.

## Pages fed

[Pom](pom.md), [CI workflows](ci-workflows.md), [integration tests](integration-tests.md),
[Cucumber optional](../decisions/cucumber-optional.md), [Java 17 baseline](../decisions/java-17-baseline.md),
[no network access](../decisions/no-network-access.md), [check](../concepts/check.md),
[custom checks](../concepts/custom-checks.md), [guard engine](../entities/guard-engine.md).

## See also

- [Integration tests](integration-tests.md)
- [CI workflows](ci-workflows.md)
- [Community files](community-files.md)
- [Roadmap](../concepts/roadmap.md)
