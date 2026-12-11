---
title: Architecture guard
type: entity
summary: KeystoneArchitectureGuard applies eight ArchUnit design rules (architecture.*) to the compiled test classes; contributed when the project has compiled test classes.
sources:
  - docs/checks.md
  - docs/configuration.md
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneArchitectureGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/GuardSettings.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - PLANS.md
updated: 2026-12-11
---

# Architecture guard

`KeystoneArchitectureGuard` is the guard group that applies the keystoneQA design rules to the compiled test code
with [ArchUnit](https://www.archunit.org). Its eight `architecture.*` [checks](../concepts/check.md) keep the layers of
a test project apart (step definitions express intent, the domain layer holds API clients and page objects, the perf
layer holds load tests) and ban a few habits everywhere: mutable static fields, standard streams,
`java.util.logging` and `Thread.sleep`. In the [guard engine](guard-engine.md) it is the group `architecture`, shown
as `keystoneQA Guard: architecture`. The rules themselves are in `KeystoneRules` of the
[architecture package](architecture-package.md).

## When it runs

`applies()` is true when `keystoneqa.guard.test-classes` is set explicitly or the test classes directory exists
([code](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneArchitectureGuard.java)). The default directory is
`target/test-classes` for Maven and `build/classes/java/test` for Gradle (Gradle is detected by `build.gradle` or
`build.gradle.kts` and no `pom.xml`; [configuration](../../docs/configuration.md#base-properties)). The
[code guard](code-guard.md) uses the same condition. An explicitly configured directory that does not exist fails
every check with `No compiled test classes in <dir>, the directory configured as keystoneqa.guard.test-classes; ...`.

The [checks reference](../../docs/checks.md#checks-reference) gives the same defaults ("has compiled test classes":
the property is set, or Maven `target/test-classes` or Gradle `build/classes/java/test` exists), as do the
`GuardSettings` Javadoc and the [engine package documentation](../../src/main/java/eu/keystoneqa/guard/engine/package-info.java).

## Configuration

The [`architecture` section](../../docs/configuration.md#architecture) has two parts:

- `architecture.packages`: ArchUnit package patterns of the layers, default `steps: "..steps.."`,
  `domain: "..domain.."`, `perf: "..perf.."` (`..` matches any number of packages). The same patterns are used by
  `steps.parameter-types-registered` of the [feature guard](feature-guard.md), `code.naming` and
  `code.assertions-library` of the [code guard](code-guard.md) and `references.perf-sla-matches-simulation` of the
  [reference guard](reference-guard.md).
- `architecture.rules`: one severity per rule. The check id is `architecture.<rule>`, while the severity key is
  `architecture.rules.<rule>`, unlike the other guards whose keys sit directly in their section.

Each rule is evaluated with `allowEmptyShould(true)`, so a package pattern that matches no class makes its rule pass;
an API-only project without `..steps..` is fine ([user guide](../../docs/user-guide.md#6-project-layout-and-architecture-rules)).

## Checks

All severities default to `fail` in
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml).

| Id | Test description | Catches | Default | Packages used |
|---|---|---|---|---|
| [`architecture.static-fields-are-final`](../../docs/checks.md#architecturestatic-fields-are-final) | static fields are final | `static` fields that are not `final` | `fail` | all classes |
| [`architecture.no-standard-streams`](../../docs/checks.md#architectureno-standard-streams) | no System.out or System.err | Uses of `System.out`, `System.err`, including `printStackTrace()` | `fail` | all classes |
| [`architecture.no-java-util-logging`](../../docs/checks.md#architectureno-java-util-logging) | no java.util.logging | Uses of `java.util.logging` | `fail` | all classes |
| [`architecture.no-thread-sleep`](../../docs/checks.md#architectureno-thread-sleep) | no Thread.sleep | Calls to `Thread.sleep(long)` | `fail` | all classes |
| [`architecture.steps-do-not-call-http`](../../docs/checks.md#architecturesteps-do-not-call-http) | step definitions do not call HTTP directly | Step classes using `io.restassured.RestAssured`, `io.restassured.specification..` or `io.restassured.builder..` (response assertions stay allowed) | `fail` | `steps` |
| [`architecture.steps-do-not-use-ui-driver`](../../docs/checks.md#architecturesteps-do-not-use-ui-driver) | step definitions do not use a UI driver | Step classes depending on `com.microsoft.playwright..`, `org.openqa.selenium..` or `com.codeborne.selenide..` | `fail` | `steps` |
| [`architecture.domain-does-not-depend-on-steps`](../../docs/checks.md#architecturedomain-does-not-depend-on-steps) | domain code does not depend on step definitions | Domain classes depending on the steps package or `io.cucumber..` | `fail` | `domain`, `steps` |
| [`architecture.perf-does-not-depend-on-cucumber`](../../docs/checks.md#architectureperf-does-not-depend-on-cucumber) | performance code does not depend on steps or Cucumber | Perf classes depending on the steps package or `io.cucumber..` | `fail` | `perf`, `steps` |

## Violations

Each violation is one line of ArchUnit's failure report details, ending with the source location; the line number is
removed from the [violation key](../concepts/violation-identity.md) used by the [baseline](../concepts/baseline.md) and
[suppressions](../concepts/suppressions.md). Each line is a separate entry. Example from
[docs/checks.md](../../docs/checks.md#architectureno-thread-sleep):

```
Method <com.example.steps.CheckoutSteps.aRegisteredUser()> calls method <java.lang.Thread.sleep(long)> in (CheckoutSteps.java:9)
```

The checks reference quotes the reason of each rule (*Because:*), for example "use SLF4J" for
`no-standard-streams` and "HTTP calls belong to domain API clients - steps only express intent" for
`steps-do-not-call-http`.

`steps-do-not-call-http` covers RestAssured only. Other HTTP clients (OkHttp, the JDK `HttpClient`, Spring
`WebClient`) are not covered; a configurable client list is a plan, not a feature
([checks reference](../../docs/checks.md#architecturesteps-do-not-call-http),
[PLANS.md §9](../../PLANS.md#9-configurable-http-clients-for-steps), [roadmap](../concepts/roadmap.md)).

## Where in the code

| What | Where |
|---|---|
| Guard group, rule table, evaluation | [`engine/KeystoneArchitectureGuard.java`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneArchitectureGuard.java) |
| Rule definitions (`KeystoneRules`) | [architecture package](architecture-package.md) |
| Class import, shared with the other guards | [project scan](project-scan.md) |
| Test classes directory default | [`engine/GuardSettings.java`](../../src/main/java/eu/keystoneqa/guard/engine/GuardSettings.java), see [guard settings](guard-settings.md) |
| Defaults | [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) |

## See also

- [Code guard](code-guard.md), the other guard on compiled test classes.
- [Architecture package](architecture-package.md).
- [Checks reference](../sources/docs-checks.md) and [configuration reference](../sources/docs-configuration.md).
- [Severity](../concepts/severity.md) and [enforcement](enforcement.md).
