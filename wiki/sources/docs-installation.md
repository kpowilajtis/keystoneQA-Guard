---
title: Installation manual
type: source
summary: How to add keystoneqa-guard to a Maven or Gradle project, run the guards first, verify the setup, wire up IDE and CI, upgrade and uninstall.
sources:
  - docs/installation.md
updated: 2026-12-09
---

# Installation manual

[`docs/installation.md`](../../docs/installation.md) is the setup manual for projects that use the library. It
covers prerequisites, where the artifact comes from, the Maven and Gradle dependency, the optional guards-first
setup, base properties and the rules file, how to check that the guards run, IDE and CI setup, upgrading and
uninstalling, and a table of installation error messages.

## Summary

- **Prerequisites** ([1](../../docs/installation.md#1-prerequisites)): JDK 17 or newer (compiled with
  `maven.compiler.release=17`, tested on 17, 21 and 25); Maven 3.9+ with Surefire 3.x (2.x is not supported) or
  Gradle with `useJUnitPlatform()`; JUnit 5.11+ through `org.junit:junit-bom`; Cucumber 7.x only for projects with
  `.feature` files ([Java 17 baseline](../decisions/java-17-baseline.md),
  [Cucumber optional](../decisions/cucumber-optional.md)).
- **Transitive dependencies:** `junit-platform-engine`, `junit-jupiter-api`, `archunit` (core, not the ArchUnit
  JUnit engine), `jackson-databind` and `jackson-dataformat-yaml`, `slf4j-api`. The library never adds Cucumber,
  AssertJ, a logging backend or `archunit-junit5` ([pom](pom.md)).
- **Artifact** ([2](../../docs/installation.md#2-get-the-artifact)): Maven Central, no repository declaration or token.
  Proxies of Maven Central serve it too; air-gapped builds deploy the jar, sources jar and POM to an internal
  repository; snapshots are not published. Each release also has a CycloneDX SBOM, and every artifact is
  GPG-signed.
- **Maven** ([3](../../docs/installation.md#3-add-the-dependency-maven)): dependency in scope `test`, `junit-bom`
  imported so all JUnit Platform artifacts share one version, no plugin configuration and no `<includes>` for the
  guards. Cucumber projects add `cucumber-java`, `cucumber-junit-platform-engine` and `junit-platform-suite` and import
  the Cucumber BOM ([3.1](../../docs/installation.md#31-cucumber-projects)).
- **Failsafe** ([3.2](../../docs/installation.md#32-failsafe)): the guards run a second time under Failsafe; switch
  them off there with `keystoneqa.guard.enabled=false` in `configurationParameters`
  ([gotcha](../gotchas/failsafe-runs-guards-twice.md)).
- **Multi-module** ([3.3](../../docs/installation.md#33-multi-module-builds)): each module is checked on its own, with
  its own properties, rules file, baseline and report; share the version through `<dependencyManagement>`.
- **Guards first** ([3.4](../../docs/installation.md#34-run-the-guards-before-the-tests)): a separate Surefire
  execution `keystoneqa-guards` in `process-test-classes` with `includeJUnit5Engines`, its own `reportsDirectory`
  and `failIfNoSpecifiedTests=false`; `default-test` excludes the engine. See
  [guard ordering](../concepts/guard-ordering.md), the
  [decision](../decisions/guards-first-surefire-execution.md) and the
  [checksum collision](../gotchas/surefire-checksum-collision.md).
- **Gradle** ([4](../../docs/installation.md#4-add-the-dependency-gradle)): detected when the project has a
  `build.gradle(.kts)` and no `pom.xml`; compiled tests are read from `build/classes/java/test` and the report goes to
  `build/keystoneqa-guards`. Gradle does not forward `-D` options to the test JVM
  ([gotcha](../gotchas/gradle-ignores-command-line-properties.md)). Guards first is a separate `Test` task with
  `includeEngines("keystoneqa-guards")` that `test` depends on; on Gradle 9 it needs
  `failOnNoDiscoveredTests = false` ([gotcha](../gotchas/gradle-9-no-discovered-tests.md)). Gradle is not covered by
  an automated test.
- **Base properties** ([5](../../docs/installation.md#5-base-properties)) live in `junit-platform.properties`; only
  Cucumber projects must set `cucumber.glue` ([guard settings](../entities/guard-settings.md)).
- **Rules file** ([6](../../docs/installation.md#6-rules-file)): optional for API-only projects (every check then
  runs with severity `fail`), required with at least a tag taxonomy for projects with feature files
  ([rules file](../entities/rules-file.md)).
- **Verify** ([7](../../docs/installation.md#7-verify-the-installation)): the guards show up in the Surefire output as
  test classes `eu.keystoneqa.guard.engine.Keystone*Guard`, `TEST-...KeystoneArchitectureGuard.xml` exists, and so
  does `target/keystoneqa-guards/report.html`. A checklist covers the guards not appearing.
- **IDE** ([8](../../docs/installation.md#8-ide-setup)): no plugin; the guards run when a module, package or class is
  run, not for a single method. `-D` options of Maven do not reach IDE runs. The JSON Schema in the jar gives
  editor support for `keystoneqa-guards.yml` ([guard config](../entities/guard-config.md)).
- **CI** ([9](../../docs/installation.md#9-ci-pipeline)): no pipeline change needed; examples for GitHub Actions with
  SARIF upload and GitLab CI with a JUnit report ([CI integration](../concepts/ci-integration.md)).
- **Upgrading** ([10](../../docs/installation.md#10-upgrading)): read the changelog, change the version, run
  `mvn test`. Semantic Versioning, with breaking changes allowed in minor versions before `1.0.0`. Moving from the
  old artifact `keystoneqa-testkit` means a new artifact id and `eu.keystoneqa.guard.*` imports; engine id,
  properties and file names are unchanged.
- **Disabling** ([11](../../docs/installation.md#11-disabling-and-uninstalling)): `-Dkeystoneqa.guard.enabled=false`
  for one run, `off` for one check, the property in `junit-platform.properties` for the whole project.
- **Installation problems** ([12](../../docs/installation.md#12-installation-problems)): artifact not found,
  `UnsupportedClassVersionError` (class file version 61.0, a JDK older than 17), mixed JUnit Platform versions
  ([gotcha](../gotchas/junit-platform-version-mismatch.md)), missing Cucumber, missing glue, missing rules file.

## Key points

- With the plain dependency the guards are one more engine in the same Surefire execution; their order is not
  guaranteed and a failing guard does not stop the tests. Section 3.4 is the documented way to change that.
- The guards-first setup makes `mvn test-compile` and `mvn process-test-classes` run the guards too, and moves their
  JUnit XML to `target/surefire-reports/keystoneqa-guards/`, so CI collectors need
  `target/surefire-reports/**/TEST-*.xml`.
- Never run `-Dkeystoneqa.guard.baseline.update=true` in CI ([baseline](../concepts/baseline.md)).

> [!WARNING]
> Contradiction: the sample output in [installation 7](../../docs/installation.md#7-verify-the-installation) shows
> `Tests run: 7` for `KeystoneReferenceGuard`, while the [README](../../README.md) lists 8 `references.*` checks,
> `KeystoneReferenceGuard` defines 8 rules, and the `cucumber-compliant` integration test asserts `tests="8"`
> ([`verify.groovy`](../../src/it/cucumber-compliant/verify.groovy)).

> [!WARNING]
> Contradiction: the transitive-dependency table says `junit-jupiter-api` is there "for `TestAbortedException` and
> the public building blocks". The comment in [`pom.xml`](../../pom.xml) says it is only for the `DynamicTest`
> helpers of `FeatureChecks`, and the engine imports `TestAbortedException` from `org.opentest4j`, not from Jupiter
> ([`Enforcement.java`](../../src/main/java/eu/keystoneqa/guard/engine/Enforcement.java)).

> [!WARNING]
> Contradiction: [troubleshooting](../../docs/troubleshooting.md) says the installation manual covers "401/403"
> errors, but [installation 12](../../docs/installation.md#12-installation-problems) has no such entry; with Maven
> Central no token is needed ([changelog](changelog.md) removed the GitLab registry).

> [!NOTE]
> Open question: section 9 says the guards write "three reports" but its table lists four outputs
> (`report.html`, `report.md`, `report.sarif`, `checks/<check>.json`). The sources do not say whether the JSON files
> are counted as a report.

## Pages fed

[Guard ordering](../concepts/guard-ordering.md), [CI integration](../concepts/ci-integration.md),
[guards-first Surefire execution](../decisions/guards-first-surefire-execution.md),
[Java 17 baseline](../decisions/java-17-baseline.md), [Cucumber optional](../decisions/cucumber-optional.md),
[Surefire checksum collision](../gotchas/surefire-checksum-collision.md),
[Gradle 9 and no discovered tests](../gotchas/gradle-9-no-discovered-tests.md),
[Failsafe runs the guards twice](../gotchas/failsafe-runs-guards-twice.md),
[Gradle ignores command-line properties](../gotchas/gradle-ignores-command-line-properties.md),
[JUnit Platform version mismatch](../gotchas/junit-platform-version-mismatch.md),
[guard settings](../entities/guard-settings.md), [rules file](../entities/rules-file.md).

## See also

- [Troubleshooting](docs-troubleshooting.md)
- [User guide](docs-user-guide.md)
- [Integration tests](integration-tests.md)
- [Run the guards before the tests](../questions/run-guards-before-tests.md)
