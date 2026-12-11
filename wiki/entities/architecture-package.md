---
title: Architecture package
type: entity
summary: eu.keystoneqa.guard.architecture holds KeystoneRules, the ArchUnit rules behind the architecture.* checks, also usable directly in a project's own ArchitectureTest.
sources:
  - src/main/java/eu/keystoneqa/guard/architecture
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneArchitectureGuard.java
  - docs/checks.md
  - docs/configuration.md
  - PLANS.md
updated: 2026-12-11
---

# Architecture package

`eu.keystoneqa.guard.architecture` contains one class, `KeystoneRules`, with static factory methods that return
ArchUnit `ArchRule`s for the keystoneQA design principles: no static mutable state, no standard streams or
`java.util.logging`, no `Thread.sleep`, and a layering of step definitions, domain code and performance tests. The
[architecture guard](architecture-guard.md) evaluates these rules as the `architecture.*` checks; a project can also
use them directly in its own ArchUnit test, as the Javadoc example shows.

## Rules

| Check id | Factory method | Rule | `because` text |
|---|---|---|---|
| `architecture.static-fields-are-final` | `staticFieldsAreFinal()` | `fields().that().areStatic().should().beFinal()` | static mutable state leaks between parallel scenarios - use scenario-scoped objects |
| `architecture.no-standard-streams` | `noStandardStreams()` | ArchUnit's `NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS` | use SLF4J |
| `architecture.no-java-util-logging` | `noJavaUtilLogging()` | ArchUnit's `NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING` | none added |
| `architecture.no-thread-sleep` | `noThreadSleep()` | no class calls `Thread.sleep(long)` | wait for a condition (Awaitility, the UI driver's auto-waiting or explicit waits) instead of fixed sleeps |
| `architecture.steps-do-not-call-http` | `stepsDoNotCallHttpDirectly(steps)` | classes in the steps package do not depend on `io.restassured.specification..`, `io.restassured.builder..` or the class `io.restassured.RestAssured` | HTTP calls belong to domain API clients - steps only express intent |
| `architecture.steps-do-not-use-ui-driver` | `stepsDoNotUseUiDriver(steps)` | classes in the steps package do not depend on a package of `UI_DRIVER_PACKAGES`: `com.microsoft.playwright..`, `org.openqa.selenium..`, `com.codeborne.selenide..` | locators, UI interactions and UI assertions belong to page objects |
| `architecture.domain-does-not-depend-on-steps` | `domainDoesNotDependOnSteps(domain, steps)` | classes in the domain package do not depend on the steps package or `io.cucumber..` | the domain layer is reusable outside Cucumber |
| `architecture.perf-does-not-depend-on-cucumber` | `packageDoesNotDependOn(perf, steps, "io.cucumber..")` | classes in the perf package do not depend on the steps package or `io.cucumber..` | none (generic rule) |

`packageDoesNotDependOn(pattern, forbidden...)` is a generic rule without a `because`; the guard uses it for the perf
layer. Only the one-argument `Thread.sleep(long)` is matched; other sleep methods are not part of the rule.
`stepsDoNotCallHttpDirectly` leaves `io.restassured.response` alone, so steps may still assert on responses. The
RestAssured entries are fixed in the code; making the client list configurable is planned
([roadmap](../concepts/roadmap.md)).

## How the guard evaluates them

`KeystoneArchitectureGuard` maps each check id to a factory call with the package patterns of
`architecture.packages` (defaults `..steps..`, `..domain..`, `..perf..`), then:

1. calls `allowEmptyShould(true)`, so a rule whose package matches no class passes;
2. evaluates the rule against the compiled test classes of the [project scan](project-scan.md);
3. hands the lines of ArchUnit's failure report to [enforcement](enforcement.md), one violation per line. The checks
   reference states that the line number in `in (X.java:9)` is removed from the key used by the baseline and
   suppressions (see [violation identity](../concepts/violation-identity.md)).

The guard is contributed only when `keystoneqa.guard.test-classes` is set or exists. Every rule is `fail` by default
and has its own severity under `architecture.rules`.

## Using the rules directly

The class Javadoc shows a project-level ArchUnit test:

```java
@AnalyzeClasses(packages = "com.example.qa", importOptions = ImportOption.DoNotIncludeJars.class)
class ArchitectureTest {
    @ArchTest static final ArchRule noStaticState = KeystoneRules.staticFieldsAreFinal();
    @ArchTest static final ArchRule stepsAreThin = KeystoneRules.stepsDoNotCallHttpDirectly("..steps..");
}
```

For checks that run inside the guard engine, with severity, baseline and suppressions, see
[custom checks](../concepts/custom-checks.md).

## See also

- [Architecture guard](architecture-guard.md)
- [Code package](code-package.md)
- [Guard engine](guard-engine.md)
- [Checks reference summary](../sources/docs-checks.md)
