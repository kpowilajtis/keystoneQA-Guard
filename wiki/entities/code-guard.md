---
title: Code guard
type: entity
summary: KeystoneCodeGuard runs the seven code.* checks on test-code conventions (forbidden APIs, naming per layer, TODO issue keys, hard-coded URLs and credentials, test order, assertion library); contributed exactly when the architecture guard is.
sources:
  - docs/checks.md
  - docs/configuration.md
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneCodeGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
updated: 2026-12-09
---

# Code guard

`KeystoneCodeGuard` is the guard group that enforces conventions of the test code on top of the layers of the
[architecture guard](architecture-guard.md). Its seven `code.*` [checks](../concepts/check.md) ban APIs the project
lists with their replacement, keep classes named `*Steps`, `*Client` and so on in their layer, require an issue key on
every `TODO`/`FIXME`, forbid hard-coded URLs and credentials, forbid test-order dependencies and enforce one
assertion library. In the [guard engine](guard-engine.md) it is the group `code`, shown as `keystoneQA Guard: code`.

## When it runs

The guard is contributed exactly when the [architecture guard](architecture-guard.md) is: when
`keystoneqa.guard.test-classes` is set explicitly or the test classes directory exists (default
`target/test-classes`, Gradle `build/classes/java/test`)
([code](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneCodeGuard.java)).

It reads two inputs ([docs/checks.md](../../docs/checks.md#code-checks)):

- **Compiled test classes**, imported once and shared with the other guards: `code.forbidden-apis`, `code.naming`,
  `code.no-test-order-dependency`, `code.assertions-library`.
- **Test sources** in `keystoneqa.guard.test-sources` (default `src/test/java`), comments and string literals
  included: `code.todo-has-issue`, `code.no-hardcoded-urls`, `code.no-hardcoded-credentials`. When the default
  directory does not exist the project scan returns no sources, so these checks find nothing; an explicitly set
  directory that does not exist fails them.

Even the three source checks run only when the compiled test classes exist, because `applies()` looks at the test
classes directory alone.

> [!WARNING]
> Contradiction: the Javadoc of
> [`KeystoneGuardEngine`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneGuardEngine.java) says "an API-only
> project without feature files gets the architecture guard only". `KeystoneCodeGuard.applies()` uses the same
> condition as the architecture guard, so such a project also gets the code guard (and the
> [reference guard](reference-guard.md) when it has an environments directory).

## Checks

All severities default to `fail` in
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml), as in the
[`code` section](../../docs/configuration.md#code). Settings are under `code.` unless shown otherwise.

| Id | Test description | Catches | Default | Key settings (default) |
|---|---|---|---|---|
| [`code.forbidden-apis`](../../docs/checks.md#codeforbidden-apis) | no forbidden APIs | Uses of a listed class, method, constructor or package outside its `allowed-in` packages | `fail` | `forbidden-api-list` (`System#getenv` allowed in `..config..`; `Date#new`) |
| [`code.naming`](../../docs/checks.md#codenaming) | classes follow the naming of their layer | Classes with a configured suffix outside the configured package | `fail` | `naming-rules` (`Steps: steps`, `Simulation: perf`, `Client: domain`, `Service: domain`), `architecture.packages` |
| [`code.todo-has-issue`](../../docs/checks.md#codetodo-has-issue) | every TODO and FIXME names an issue | `TODO`/`FIXME` comments without an issue key on the same comment line | `fail` | `issue-pattern` (`[A-Z][A-Z0-9]+-\d+`) |
| [`code.no-hardcoded-urls`](../../docs/checks.md#codeno-hardcoded-urls) | no hard-coded URLs | String literals with `http://` or `https://` URLs | `fail` | `allowed-urls` (W3C and JSON Schema URLs), `urls-allowed-in` (`[..config..]`) |
| [`code.no-hardcoded-credentials`](../../docs/checks.md#codeno-hardcoded-credentials) | no hard-coded credentials | String literals assigned to fields, variables or annotation attributes with a credential-like name | `fail` | `credential-name-pattern` (contains `password`, `passwd`, `secret` or `token`, not ending in `key`, `name`, `url`, ...) |
| [`code.no-test-order-dependency`](../../docs/checks.md#codeno-test-order-dependency) | tests do not depend on their order | `@TestMethodOrder`, `@Order`, JUnit 4 `@FixMethodOrder`, and `static final` fields holding mutable state | `fail` | none |
| [`code.assertions-library`](../../docs/checks.md#codeassertions-library) | assertions use the project's assertion library | The `assert` keyword, banned assertion classes anywhere, and banned-in-steps classes in the steps package | `fail` | `assertion-library` (`AssertJ (Assertions.assertThat)`), `banned-assertions` (JUnit 4/3, TestNG, Hamcrest `MatcherAssert`), `banned-assertions-in-steps` (`[org.junit.jupiter.api.Assertions]`), `architecture.packages.steps` |

Notes on the settings ([configuration](../../docs/configuration.md#code)):

- `forbidden-api-list` and `banned-assertions` replace the defaults when set; `naming-rules` is merged key by key and
  `null` removes a default rule (`naming-rules: { Service: null }`).
- A `naming-rules` value is a layer of `architecture.packages` (`steps`, `domain`, `perf`) or an ArchUnit package
  pattern.
- `code.no-test-order-dependency` complements `architecture.static-fields-are-final`, which a `static final` mutable
  collection passes.
- The [user guide](../../docs/user-guide.md#6-project-layout-and-architecture-rules) suggests a
  `forbidden-api-list` entry with `allowed-in: ["..pages.."]` to keep UI driver calls in page objects.

## Violations

Class-based violations follow ArchUnit's style and end with the location and the fix; source-based violations start
with the source path and line. Examples from [docs/checks.md](../../docs/checks.md#code-checks):

```
Method <com.example.steps.OrderSteps.today()> calls constructor <java.util.Date.<init>()> in (OrderSteps.java:18) - use java.time (Instant, LocalDate) with an injectable Clock
Class <com.example.api.OrderSteps> is named *Steps but does not reside in a package matching '..steps..' in (OrderSteps.java:0) - move or rename it (code.naming-rules)
com/example/steps/CheckoutSteps.java:11 TODO without an issue key: "// TODO poll the user service instead"
com/example/steps/LoginSteps.java:12 'ADMIN_PASSWORD' is assigned a string literal - read credentials from the environment or a secret store
Class <com.example.OrderTest> is annotated with @TestMethodOrder in (OrderTest.java:0) - tests must not depend on their order
```

`code.no-hardcoded-credentials` never prints the value of the literal. Line numbers are removed from the
[violation key](../concepts/violation-identity.md).

## Where in the code

| What | Where |
|---|---|
| Guard group, rule table, dispatch | [`engine/KeystoneCodeGuard.java`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneCodeGuard.java) |
| Class-based rules (`CodeRules`) and source checks (`SourceChecks`) | [code package](code-package.md) |
| Class import and source reading | [`engine/ProjectScan.java`](../../src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java), see [project scan](project-scan.md) |
| Defaults | [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) |

## See also

- [Architecture guard](architecture-guard.md), the layers this guard builds on.
- [Code package](code-package.md).
- [Checks reference](../sources/docs-checks.md) and [configuration reference](../sources/docs-configuration.md).
- [Custom checks](../concepts/custom-checks.md), for conventions the built-in checks do not cover.
