---
title: Pom
type: source
summary: pom.xml; coordinates and versions, the minimal runtime dependency list with Cucumber optional, and the build plugins for enforcement, formatting, Javadoc, integration tests, SBOM and the release profile.
sources:
  - pom.xml
updated: 2026-12-09
---

# Pom

[`pom.xml`](../../pom.xml) is the Maven build of the library. It fixes the coordinates
`eu.keystoneqa:keystoneqa-guard` (currently `0.1.0-SNAPSHOT`), keeps the dependencies that consumers inherit to a
minimum, and configures the plugins that enforce versions, format code, build Javadoc, run the consumer integration
tests, produce the SBOM and, in the `release` profile, sign and publish to Maven Central.

## Summary

### Project data

Name *KeystoneQA :: Guard*, URL and SCM on GitHub, issue management on GitHub, CI on GitHub Actions, licence
Apache-2.0, developers "KeystoneQA contributors", inception year 2025.

### Properties

| Property | Value |
|---|---|
| `maven.compiler.release` | 17 ([Java 17 baseline](../decisions/java-17-baseline.md)) |
| `project.build.outputTimestamp` | fixed timestamp for reproducible jars, updated on release |
| Libraries | Cucumber 7.20.1, JUnit 5.11.4, Jackson 2.23.0, AssertJ 3.27.3 (tests only), ArchUnit 1.5.1, SLF4J 2.0.16, Logback 1.5.18 (tests only) |
| Plugins | compiler 3.13.0, Surefire 3.5.2, enforcer 3.5.0, invoker 3.10.1, Spotless 2.44.2 with palantir-java-format 2.50.0, CycloneDX 2.9.3, GPG 3.2.8, Central publishing 0.12.0, among others |

### Dependencies

The comment above the list says it: consumers inherit everything that is not optional or test-scoped, so the list
is kept minimal.

| Dependency | Scope | Note in the POM |
|---|---|---|
| `junit-platform-engine` | compile | The engine API ([guard engine](../entities/guard-engine.md)). |
| `junit-jupiter-api` | compile | "Only for the DynamicTest helpers of FeatureChecks" ([tags package](../entities/tags-package.md)). |
| `archunit` | compile | Core only; `archunit-junit5` is test-scoped ([architecture package](../entities/architecture-package.md)). |
| `cucumber-core` | **optional** | "Only steps.coverage needs it, and projects with feature files bring their own Cucumber" ([Cucumber optional](../decisions/cucumber-optional.md)). |
| `jackson-databind`, `jackson-dataformat-yaml` | compile | Reading the rules file, writing reports. |
| `slf4j-api` | compile | No backend. |
| `junit-jupiter`, `junit-platform-testkit`, `assertj-core`, `archunit-junit5`, `cucumber-java`, `logback-classic` | test | The library's own tests. |

BOMs imported: Cucumber, JUnit and Jackson.

### Build plugins

| Plugin | Configuration |
|---|---|
| `maven-enforcer-plugin` | Java `[17,)`, Maven `[3.9,)`, `banDuplicatePomDependencyVersions`. |
| `spotless-maven-plugin` | palantir-java-format and unused-import removal; `check` bound to `validate`, so unformatted code fails the build. |
| `maven-compiler-plugin` | `release` 17, `-Xlint:all,-processing,-serial`, `-parameters`. |
| `maven-jar-plugin` | Default implementation entries (feeding `TestEngine.getVersion()`) and `Automatic-Module-Name: eu.keystoneqa.guard`. |
| `maven-invoker-plugin` | Clones `src/it` to `target/it`, uses the local repository `target/it-repo` and `src/it/settings.xml`, runs goal `test`, then the `verify` post-build script, streams logs on failure and writes a JUnit report ([integration tests](integration-tests.md)). |
| `maven-source-plugin` | Sources jar. |
| `maven-javadoc-plugin` | `doclint` `all,-missing`, quiet: broken Javadoc fails the build, missing Javadoc does not. |
| `cyclonedx-maven-plugin` | Library SBOM in JSON at `package`, without test scope. |

The `release` profile adds `maven-gpg-plugin` (sign at `verify`) and `central-publishing-maven-plugin`
(`publishingServerId` `central`, auto-publish, wait until published). It is run by the release workflow
([CI workflows](ci-workflows.md)).

## Key points

- Only `cucumber-core` is optional; projects with feature files bring `cucumber-java` themselves, which is what the
  error message asks for ([installation manual](docs-installation.md)).
- The integration-test consumers get their versions from this POM: `@project.version@`, `@junit.version@`,
  `@cucumber.version@`, `@surefire.version@` and `@compiler-plugin.version@` are filtered into their POMs by the
  invoker plugin ([invoker does not filter verify.groovy](../gotchas/invoker-verify-not-filtered.md)).
- The `<description>` still names only "tag taxonomy, feature paths, step definition coverage and architecture
  rules", the set before the four sections of the [roadmap](../concepts/roadmap.md) were implemented.

> [!WARNING]
> Contradiction: the comment on `cucumber-core` says only `steps.coverage` needs Cucumber. The
> [installation manual](../../docs/installation.md#31-cucumber-projects), troubleshooting and the
> `features-without-cucumber` integration test (`failures="2"`) say both `steps.coverage` and `steps.no-unused` need
> it.

> [!WARNING]
> Contradiction: the POM comment and the [development guide](../../docs/development.md#build) disagree on doclint
> (missing Javadoc does not fail here; the guide says a missing `@param` fails) and on the SBOM file name
> (`target/keystoneqa-guard-<version>-cyclonedx.json` here, `target/bom.json` in the guide and the release workflow).
> See [development guide](docs-development.md).

> [!WARNING]
> Contradiction: the POM comment says `junit-jupiter-api` is only for the `DynamicTest` helpers; the
> [installation manual](../../docs/installation.md#1-prerequisites) says it is for `TestAbortedException` and the
> public building blocks.

## Pages fed

[Java 17 baseline](../decisions/java-17-baseline.md), [Cucumber optional](../decisions/cucumber-optional.md),
[integration tests](integration-tests.md), [CI workflows](ci-workflows.md),
[invoker does not filter verify.groovy](../gotchas/invoker-verify-not-filtered.md).

## See also

- [Development guide](docs-development.md)
- [Integration tests](integration-tests.md)
- [CI workflows](ci-workflows.md)
