---
title: Integration tests
type: source
summary: The five consumer projects in src/it that maven-invoker builds against the packaged jar; what each one sets up and what its verify.groovy asserts.
sources:
  - src/it
updated: 2026-12-09
---

# Integration tests

[`src/it`](../../src/it/settings.xml) holds five small consumer projects. `maven-invoker-plugin` installs the packaged
jar into `target/it-repo`, copies each project to `target/it/<project>`, builds it with `mvn test` (or the goals in
its `invoker.properties`) and then runs its `verify.groovy` ([pom](pom.md)). They prove what a real consumer sees:
which guards run, the messages, the reports, the classpath and the Surefire wiring. They double as the working
examples the [README](readme.md) points to.

## Summary

### Shared setup

- [`settings.xml`](../../src/it/settings.xml) adds the outer build's local repository (`@localRepositoryUrl@`, filled
  in by the invoker plugin) as a repository and plugin repository, before Maven Central.
- Each `pom.xml` takes its versions from the library POM through `@project.groupId@`, `@project.artifactId@`,
  `@project.version@`, `@junit.version@`, `@cucumber.version@`, `@compiler-plugin.version@` and
  `@surefire.version@`, imports the JUnit and Cucumber BOMs and compiles with release 17.
- `verify.groovy` files contain no such tokens; they hard-code the expected values
  ([invoker does not filter verify.groovy](../gotchas/invoker-verify-not-filtered.md)).
- `build.log` of a project with several builds in `invoker.properties` holds all of them, in order.
- `mvn verify -Dinvoker.test=<project>` runs one; logs are in `target/it/<project>/build.log`
  ([development guide](docs-development.md)).

### The projects

| Project | Setup | `invoker.properties` | `verify.groovy` asserts |
|---|---|---|---|
| [`api-only`](../../src/it/api-only/verify.groovy) | JUnit only, one `OrderTest`, no Cucumber, no rules file | `test` plus `dependency:list` | `KeystoneArchitectureGuard` ran 8 tests and `KeystoneCodeGuard` 7, no failures; no feature, Gherkin or reference guard report exists (not even skipped); `report.md` exists; `report.html` says "All 15 checks pass"; the dependency list contains `com.tngtech.archunit:archunit:jar` and none of `io.cucumber`, `org.assertj`, `archunit-junit5`, `logback` |
| [`cucumber-compliant`](../../src/it/cucumber-compliant/verify.groovy) | Cucumber engine and `junit-platform-suite`, a `@Suite` runner including only `cucumber`, glue `com.example.steps`, a `layer` taxonomy, one tagged, described feature under `features/login/` | (default `test`) | Feature 8, Gherkin 8, Reference 8, Architecture 8 and Code 7 tests, all without failures; `report.md` lists `steps.coverage`, `steps.no-unused`, `gherkin.single-when`, `references.resources-exist`, `code.naming` and no `**FAIL**`; the project's Cucumber runner ran 1 test without failures |
| [`cucumber-drifting`](../../src/it/cucumber-drifting/verify.groovy) | `cucumber-java` without the Cucumber engine; feature `features/Checkout/PayOrder.feature` tagged `@smoke`, no description, one undefined step; a step that calls `Thread.sleep` | 1. `test` (failure) 2. `test -Dtest=OrderTest` 3. `test -Dkeystoneqa.guard.enabled=false` | `features.tag-taxonomy`, `features.kebab-case-paths`, `steps.coverage`, `gherkin.no-empty-feature` and `architecture.no-thread-sleep` fail; `architecture.no-standard-streams` and `code.forbidden-apis` pass; every SARIF result has a location, with URIs relative to the project for the feature and the step class; `report.html` says "5 of 39 checks fail" and links the files relative to the report; one failure and two successes in the log, the feature and Gherkin guards ran once, `OrderTest` three times |
| [`features-without-cucumber`](../../src/it/features-without-cucumber/verify.groovy) | Feature files and a rules file, no Cucumber dependency | `test`, expected failure | `KeystoneFeatureGuard` ran 8 tests with 2 failures and the message "add the test dependency io.cucumber:cucumber-java"; `KeystoneGherkinGuard` ran 8 without failures; no `NoClassDefFoundError` in the log |
| [`guards-first`](../../src/it/guards-first/verify.groovy) | The Maven setup of [installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests): execution `keystoneqa-guards` in `process-test-classes` with `includeJUnit5Engines`, own `reportsDirectory` and `failIfNoSpecifiedTests=false`; `default-test` with `excludeJUnit5Engines`. `OrderTest` calls `Thread.sleep`, so the architecture guard fails | 1. `test` (failure) 2. `test -Dkeystoneqa.guard.enabled=false` 3. `test -Dtest=OrderTest` 4. `test -Dkeystoneqa.guard.continue-on-failure=true` | Build 1: the `keystoneqa-guards` execution ran and `KeystoneArchitectureGuard` failed, `default-test` never appeared and `OrderTest` did not run. Builds 2 and 3: `(keystoneqa-guards)` comes before `(default-test)`, no "already been run for this configuration", no guard ran, `OrderTest` ran exactly once. Build 4: `KeystoneArchitectureGuard` has no failures but skipped tests, `default-test` follows and `OrderTest` runs once; `architecture.no-thread-sleep.json` still says `FAIL`. Guard XML is under `target/surefire-reports/keystoneqa-guards/`, `OrderTest` XML stays in `target/surefire-reports/` |

## Key points

- `api-only` is the test of the [Cucumber optional](../decisions/cucumber-optional.md) decision and of the minimal
  classpath; `features-without-cucumber` proves the engine survives a missing optional dependency and explains it.
- `cucumber-drifting` shows that `-Dtest=OrderTest` and `keystoneqa.guard.enabled=false` run without the guards
  ([Surefire test filter](../entities/surefire-test-filter.md)), and pins the paths in the
  [SARIF report](../entities/sarif-report.md) and the [HTML report](../entities/html-report.md).
- `guards-first` pins the [guards-first Surefire execution](../decisions/guards-first-surefire-execution.md) and
  guards against the [Surefire checksum collision](../gotchas/surefire-checksum-collision.md) with the assertion
  that "already been run for this configuration" never appears.
- Only Maven is covered. Gradle support relies on the same JUnit Platform mechanism without an automated test
  ([installation manual](docs-installation.md)).
- The compliant project's `@Suite` runner includes only the `cucumber` engine; the guards still run, because
  Surefire runs the engine on its own ([Cucumber suite leaves out the guards](../gotchas/cucumber-suite-leaves-out-guards.md)).

## Pages fed

[Guard ordering](../concepts/guard-ordering.md),
[guards-first Surefire execution](../decisions/guards-first-surefire-execution.md),
[Surefire checksum collision](../gotchas/surefire-checksum-collision.md),
[invoker does not filter verify.groovy](../gotchas/invoker-verify-not-filtered.md),
[Cucumber optional](../decisions/cucumber-optional.md), the guard and report entity pages.

## See also

- [Development guide](docs-development.md)
- [Pom](pom.md)
- [CI workflows](ci-workflows.md)
- [Run the guards before the tests](../questions/run-guards-before-tests.md)
