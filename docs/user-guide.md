# User guide

This guide explains what `keystoneqa-guard` checks, how to set it up for your kind of project, and how a team works
with it every day. It assumes the library is installed; see the [installation manual](installation.md) first.

- [1. Concepts](#1-concepts)
- [2. Quick start: API-only project](#2-quick-start-api-only-project)
- [3. Quick start: Cucumber project](#3-quick-start-cucumber-project)
- [4. When the guards run](#4-when-the-guards-run)
- [5. Designing a tag taxonomy](#designing-a-tag-taxonomy)
- [6. Project layout and architecture rules](#6-project-layout-and-architecture-rules)
- [7. Reading a failure](#7-reading-a-failure)
- [8. Dealing with violations](#8-dealing-with-violations)
- [9. The baseline](#the-baseline)
- [10. Suppressions](#10-suppressions)
- [11. Adopting the guards on an existing suite](#11-adopting-the-guards-on-an-existing-suite)
- [12. The guard report](#12-the-guard-report)
- [13. Writing your own checks](#13-writing-your-own-checks)
- [14. Team practices](#14-team-practices)

## 1. Concepts

Test suites drift. Tags multiply and stop meaning anything, feature files are renamed in five different styles, steps
are copied, `Thread.sleep` creeps in, step definitions start building HTTP requests. Reviews do not catch this
reliably. `keystoneqa-guard` turns the conventions into checks that run with every `mvn test` and fail the build when
the suite drifts.

| Term | Meaning |
|---|---|
| **Guard** | A group of related checks, shown as a test class: `KeystoneFeatureGuard`, `KeystoneGherkinGuard`, `KeystoneReferenceGuard`, `KeystoneArchitectureGuard` and `KeystoneCodeGuard` in the Maven/Surefire output, *keystoneQA Guard: features*, *gherkin*, *references*, *architecture* and *code* in the IDE test tree. |
| **Check** | One rule, shown as a test of its guard. It has an id such as `features.tag-taxonomy` or `architecture.no-thread-sleep`. There are 39 checks, see the [checks reference](checks.md). |
| **Violation** | One finding of a check, as one line of text, for example `features/a.feature:2 Feature: unknown tag @smoke - ...`. |
| **Severity** | Per check, in `keystoneqa-guards.yml`: `fail` (default), `warn` or `off`. |
| **Baseline** | A generated file with the violations that existed when a check was introduced. They do not fail the build; new ones do. |
| **Suppression** | A reviewed exception in `keystoneqa-guards.yml`, with a reason, a ticket and an end date. |
| **Report** | `target/keystoneqa-guards/report.html` (open it in a browser), `report.md`, `report.sarif` (for code scanning) and one JSON file per check. |
| **Base properties** | Where things are (glue, folders, files). JUnit configuration parameters in `junit-platform.properties`. |
| **Rules** | What is checked and how strictly. `src/test/resources/keystoneqa-guards.yml`. |

The guards run as a JUnit Platform **test engine** with the id `keystoneqa-guards`, next to the Jupiter and Cucumber
engines. That is why they need no test class, runner or plugin configuration in your project.

**What is checked depends on the project:**

| The project has | Guards that run |
|---|---|
| compiled test classes | `KeystoneArchitectureGuard` (8 checks: layering, logging, sleeps), `KeystoneCodeGuard` (7 checks: forbidden APIs, naming, TODOs, hard-coded URLs and credentials, test order, assertions) |
| `.feature` files in `src/test/resources/features` | `KeystoneFeatureGuard` (8 checks: tags, paths, step definitions), `KeystoneGherkinGuard` (8 checks: declarative, well-formed Gherkin), `KeystoneReferenceGuard` (8 checks: services, personas, resources, environments, SLAs, tag targets) |
| environment directory `src/test/resources/environments`, without features | `KeystoneReferenceGuard` |

An API-only project (no feature files) therefore gets the architecture and code guards, plus the reference guard when
it has a `src/test/resources/environments` directory, and needs neither Cucumber nor any configuration.

## 2. Quick start: API-only project

A JUnit 5 project that tests REST APIs, without Cucumber.

1. Add the dependency (see [installation](installation.md#3-add-the-dependency-maven)).
2. Run `mvn test`.

That is all. `KeystoneArchitectureGuard` and `KeystoneCodeGuard` check the test code:

```
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneArchitectureGuard
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneCodeGuard
```

Optionally add `src/test/resources/keystoneqa-guards.yml` to tune checks, for example when your project has no
`..steps..` package but uses another name, or to set a check to `warn`:

```yaml
architecture:
  packages: { domain: "com.example.qa.client.." }
  rules: { no-standard-streams: warn }
```

## 3. Quick start: Cucumber project

A project with feature files in `src/test/resources/features` and step definitions in `com.example.qa.steps`.

**1. Dependencies.** `keystoneqa-guard`, `cucumber-java`, `cucumber-junit-platform-engine` (see
[installation](installation.md#31-cucumber-projects)).

**2. Base properties.** `src/test/resources/junit-platform.properties`:

```properties
cucumber.glue=com.example.qa.steps
```

**3. Rules.** `src/test/resources/keystoneqa-guards.yml`, with at least the tag taxonomy:

```yaml
tags:
  groups:
    layer: { tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
```

**4. Features.** Kebab-case paths, one layer tag on each feature, a description, declarative steps:

```gherkin
# src/test/resources/features/login/user-login.feature
@api
Feature: User login
  As a registered user, I want to log in, so that I can see my orders.

  Scenario: Registered user logs in
    Given a registered user
    When the user logs in
```

**5. Run** `mvn test`:

```
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneFeatureGuard
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneGherkinGuard
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneReferenceGuard
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneArchitectureGuard
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- in eu.keystoneqa.guard.engine.KeystoneCodeGuard
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.RunCucumberTest
```

The guards run next to your own Cucumber suite. They do not execute scenarios: `steps.coverage` and `steps.no-unused`
use a Cucumber dry-run, which matches steps to step definitions without running them. The guards therefore need no environment,
no test data and no network.

## 4. When the guards run

| How you run tests | Guards |
|---|---|
| `mvn test`, `mvn verify`, `gradle test` | Run. |
| `mvn test -Dtest=OrderTest` | Do not run: the Surefire filter applies to the guards like to any test class. |
| `mvn test -Dtest='OrderTest,Keystone*'` | Run, together with `OrderTest`. |
| `mvn test -Dkeystoneqa.guard.enabled=false` | Do not run. |
| IDE: run a module, package or test class | Run. |
| IDE: run a single test method | Do not run. |
| `@Suite` class | Only if the suite includes the engine, see below. |
| Failsafe (`mvn verify`) | Run a second time, unless switched off for Failsafe ([installation 3.2](installation.md#32-failsafe)). |

**Order.** By default the guards run in the same Surefire execution as the project's tests. The JUnit Platform does
not guarantee the order of the engines, and a failing guard does not stop the tests: the build fails at the end. To
run the guards first and skip the tests when one fails, give them their own Surefire execution or Gradle task
([installation 3.4](installation.md#34-run-the-guards-before-the-tests)).

**JUnit suites.** A `@Suite` runs only the engines it includes. The usual Cucumber runner
(`@IncludeEngines("cucumber")`) therefore does not run the guards; Surefire runs them anyway, as their own test
classes. To run the guards as part of a suite, include the engine:

```java
@Suite
@IncludeEngines({"cucumber", "keystoneqa-guards"})
@SelectClasspathResource("features")
class RunCucumberTest {}
```

**`-Dtest` with guard names only.** Surefire first selects the project's own test classes that match `-Dtest`; when
none matches, it starts no test engine at all, so `-Dtest='Keystone*'` alone runs nothing. Combine guard names with
at least one project test class, or run plain `mvn test`.

**Tag filters.** A `-Dcucumber.filter.tags=...` for the acceptance run does not narrow the `steps.*` checks: the
dry-run always covers every feature.

**Cost.** The guards parse the feature files, the test sources and the environment files once, run one Cucumber
dry-run and import the compiled test classes once, shared by all guards.
On typical suites this takes a few seconds.

<a id="designing-a-tag-taxonomy"></a>
## 5. Designing a tag taxonomy

Tags select what runs (`-Dcucumber.filter.tags="@api and not @wip"`), link scenarios to tickets and feed reports.
They are only useful if everyone uses the same ones in the same way. The taxonomy in `keystoneqa-guards.yml` defines
the allowed tags, in **groups**, and how many of each group a feature or scenario must have.

**No tag is built in.** The library ships no taxonomy: `@api`, `@smoke` or `@page_*` in this guide are examples. Every
team designs its own groups, names and prefixes; the guard only enforces what you declare. Section
[5.6](#example-taxonomies) shows starting points for API, UI and mixed suites.

### 5.1 Groups

A group is a set of tags with one meaning. Each tag belongs to exactly one group. A tag of no group is an
*unknown tag* and fails the check (unless `unknown-tags: ignore`).

```yaml
tags:
  groups:
    layer:
      description: test layer, selects the CI job
      tags: ["@api", "@ui"]
      applies-to: feature
      min: 1
      max: 1
```

Write tags in quotes: YAML reserves `@`.

### 5.2 Where a tag may be placed: `applies-to`

| Value | Tags of the group may be placed | Counted against `min`/`max` |
|---|---|---|
| `feature` | only on the `Feature:` line | once per feature, on the feature tags |
| `scenario` | only below the `Feature:` line (`Rule`, `Scenario`, `Scenario Outline`, `Examples`) | per executable scenario, on its own tags |
| `any` (default) | anywhere | per executable scenario, on its **effective** tags |

Effective tags of a scenario are the feature tags plus its `Rule`, `Scenario`/`Scenario Outline` and `Examples` tags.
Every `Examples` block of a `Scenario Outline` is a separate executable scenario, as in Cucumber.

### 5.3 How many: `min` and `max`

| Setting | Meaning |
|---|---|
| `min: 1, max: 1` | exactly one |
| `min: 1` | at least one |
| `max: 1` | at most one (optional) |
| neither | any number (optional) |

### 5.4 Conditional groups: `required-if` and `allowed-if`

A group can be required only when another tag is present. Example: every `@api` scenario must name the endpoint it
tests, `@ui` scenarios do not:

```yaml
    endpoint:
      description: API endpoint under test
      pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*'
      applies-to: scenario
      min: 1
      required-if: ["@api"]
```

`required-if` is evaluated on the effective tags, so a feature-level `@api` makes the group required in every
scenario of the feature. `max` is always enforced.

`required-if` does not forbid the group elsewhere: a `@ui` scenario may still carry an endpoint tag. To restrict a
group to a context, add `allowed-if`:

```yaml
    endpoint:
      pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*'
      applies-to: scenario
      min: 1
      required-if: ["@api"]   # every @api scenario names its endpoint
      allowed-if: ["@api"]    # and only @api scenarios may
```

A tag outside its context fails with `tag @endpoint_orders (endpoint) is only allowed together with one of [@api]`.
For `applies-to: feature` groups the context is the feature tags; otherwise it is the effective tags. When both are
set, every `required-if` tag must also be in `allowed-if`.

| You want | Use |
|---|---|
| Group X is mandatory with tag T, optional elsewhere | `min: 1, required-if: [T]` |
| Group X may be used only with tag T | `allowed-if: [T]` |
| Group X is mandatory with T and forbidden elsewhere | `min: 1, required-if: [T], allowed-if: [T]` |

### 5.5 Open-ended tags: `pattern`

Ticket ids, endpoints or owners cannot be listed one by one. A group can accept every tag that matches a Java regular
expression (the whole tag must match). Write regexes in single quotes so that backslashes stay as written:

```yaml
    issue:
      description: ticket the scenario covers
      pattern: '@issue=ORDERS-\d+'
      applies-to: scenario
```

A group can have `tags`, a `pattern` or both.

<a id="example-taxonomies"></a>
### 5.6 Example taxonomies

These are starting points, not defaults. Rename, drop or add groups to match how your team selects, reports and
owns tests.

**API-only suite.** Tests are selected by service and level; every scenario names its endpoint and ticket.

```yaml
tags:
  groups:
    service:  { pattern: '@service_[a-z0-9-]+', applies-to: feature, min: 1, max: 1 }
    level:    { tags: ["@smoke", "@regression"], min: 1, max: 1 }
    type:     { tags: ["@positive", "@negative", "@security"], applies-to: scenario, max: 1 }
    endpoint: { pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*', applies-to: scenario, min: 1 }
    issue:    { pattern: '@issue=[A-Z][A-Z0-9]+-\d+', applies-to: scenario }
    status:   { tags: ["@wip", "@flaky"], max: 1 }
```

**UI suite.** UI tests are selected by user journey and page, and some run only in certain browsers. Page tags can
also be [linked to their page objects](#linking-tags-to-code).

```yaml
tags:
  groups:
    journey:  { pattern: '@journey_[a-z0-9-]+', applies-to: feature, min: 1, max: 1 }
    page:     { pattern: '@page_[a-z0-9-]+', min: 1 }
    browser:  { tags: ["@chromium", "@firefox", "@webkit"] }
    viewport: { tags: ["@desktop", "@mobile"], max: 1 }
    level:    { tags: ["@smoke", "@regression"], min: 1, max: 1 }
    a11y:     { tags: ["@accessibility"] }
    status:   { tags: ["@wip", "@flaky"], max: 1 }
```

**Mixed suite.** A layer tag on every feature decides which family applies: endpoints only for API, pages and
browsers only for UI. `required-if` makes a family mandatory in its layer, `allowed-if` keeps it out of the other.

```yaml
tags:
  groups:
    layer:    { tags: ["@api", "@ui", "@e2e"], applies-to: feature, min: 1, max: 1 }
    level:    { tags: ["@smoke", "@regression"], min: 1, max: 1 }
    service:  { pattern: '@service_[a-z0-9-]+', applies-to: feature, max: 1,
                min: 1, required-if: ["@api"] }
    endpoint: { pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*', applies-to: scenario,
                min: 1, required-if: ["@api"], allowed-if: ["@api"] }
    page:     { pattern: '@page_[a-z0-9-]+',
                min: 1, required-if: ["@ui"], allowed-if: ["@ui", "@e2e"] }
    browser:  { tags: ["@chromium", "@firefox", "@webkit"], allowed-if: ["@ui", "@e2e"] }
    issue:    { pattern: '@issue=[A-Z][A-Z0-9]+-\d+', applies-to: scenario }
    status:   { tags: ["@wip", "@flaky"], max: 1 }
```

Other dimensions teams tag by: owner team (`@team_payments`), risk (`@critical`), data needs (`@dataset_*`), test
type (`@contract`, `@visual`), release (`@since_2_4`). Prefer one group per question a tag answers ("which CI job?",
"which page?", "who owns it?"); a tag answering two questions is a sign of two groups.

### 5.7 A worked example

```yaml
# yaml-language-server: $schema=https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
tags:
  unknown-tags: fail
  groups:
    layer:
      description: test layer, selects the CI job
      tags: ["@api", "@ui"]
      applies-to: feature
      min: 1
      max: 1
    suite:
      description: pipeline the scenario runs in
      tags: ["@smoke", "@regression"]
      min: 1
      max: 1
    endpoint:
      description: API endpoint under test
      pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*'
      applies-to: scenario
      min: 1
      required-if: ["@api"]
    issue:
      description: ticket the scenario covers
      pattern: '@issue=ORDERS-\d+'
      applies-to: scenario
    status:
      description: temporarily excluded from CI
      tags: ["@wip", "@flaky"]
      max: 1
```

A feature with one deliberate mistake:

```gherkin
@api @regression
Feature: Order payment

  @endpoint_orders-pay @issue=ORDERS-142
  Scenario: Customer pays an order by card
    Given an open order
    When the customer pays by card
    Then the order is paid

  @endpoint_orders-pay
  Scenario Outline: Payment is rejected
    Given an open order
    When the customer pays with <method>
    Then the payment is rejected

    @smoke
    Examples: smoke
      | method       |
      | expired card |

    Examples: full
      | method        |
      | blocked card  |
```

Here `@regression` on the feature line satisfies `suite` for every scenario, but the `smoke` examples block then has
two `suite` tags (`@regression` and `@smoke`) and fails with
`group 'suite' (pipeline the scenario runs in) requires exactly 1 tag(s) of [@smoke, @regression], found 2 [...]`.
Rules like this make conflicting selections visible before CI runs the wrong scenarios.

<a id="linking-tags-to-code"></a>
### 5.8 Linking tags to code

The taxonomy checks that a tag is well-formed; it does not know whether `@page_checkout` still has a page object.
`references.tag-targets` does: for each tag family you declare what every tag points to, a class or a resource.

```yaml
references:
  tag-target-list:
    - { tag: '@page_([a-z0-9-]+)', class-name: '{Name}Page', in-package: '..pages..' }
    - { tag: '@dataset_([a-z0-9-]+)', resource: 'data/{name}.csv' }
```

Group 1 of `tag` is the name; `{name}` inserts it as written, `{Name}` in PascalCase. `@page_order-history` then needs
a class `OrderHistoryPage` in a `..pages..` package, `@dataset_users` a file `data/users.csv`. The list is empty by
default; see the [checks reference](checks.md#referencestag-targets).

Service folders work the same way: if your features live in one folder per service, set
`references.service-path-pattern` (for example `'api/([^/]+)/.+'`) and `references.path-matches-service` checks that
each feature carries the tag of its folder. Without the setting the check is inactive.

### 5.9 Validation of the taxonomy itself

A broken taxonomy fails every guard with `Invalid tags section of keystoneqa-guards.yml: ...`, for example when a tag
is in two groups, a literal tag also matches another group's pattern, `min > max`, `required-if` names an unknown
tag or is used without `min > 0`, an `allowed-if` tag is unknown or excludes a `required-if` tag, or a regex does not
compile. The [configuration reference](configuration.md#tags)
lists every rule.

## 6. Project layout and architecture rules

The architecture guard checks the compiled test code (`target/test-classes`) against these conventions:

| Package (default pattern) | Contains | May not use |
|---|---|---|
| `..steps..` | Cucumber step definitions: express intent, delegate work | RestAssured request building, UI drivers (Playwright, Selenium WebDriver, Selenide) |
| `..domain..` | API clients, page objects, models, test data builders: reusable | step definitions, Cucumber |
| `..perf..` | performance tests (Gatling, JMeter DSL, ...) | step definitions, Cucumber |
| everywhere | | mutable `static` fields, `System.out`/`System.err`, `java.util.logging`, `Thread.sleep` |

A suggested layout:

```
src/test/java/com/example/qa/
  steps/            OrderSteps.java          -> calls domain, no HTTP, no UI driver
  domain/api/       OrdersClient.java        -> RestAssured lives here
  domain/ui/        CheckoutPage.java        -> Playwright, Selenium or Selenide live here
  domain/model/     Order.java
  perf/             OrdersSimulation.java    -> reuses domain, not steps
```

If your packages are named differently, change the patterns (ArchUnit syntax: `..` matches any number of packages):

```yaml
architecture:
  packages:
    steps: "com.example.qa.glue.."
    domain: "com.example.qa.support.."
    perf: "com.example.qa.load.."
```

A pattern that matches no class makes its rules pass, so an API-only project without `..steps..` is fine. Why each
rule exists and how to fix a violation is in the [checks reference](checks.md#architecture-checks).

The code guard adds conventions on top of the layers: classes named `*Steps`, `*Simulation`, `*Client` and `*Service`
live in their layer (`code.naming`), APIs your project bans are listed with their replacement
(`code.forbidden-apis`), and one assertion library is used (AssertJ by default; `code.assertion-library` and
`code.banned-assertions` choose another). Step definitions never use Playwright, Selenium WebDriver or Selenide
(`architecture.steps-do-not-use-ui-driver`); to also keep another UI driver, or any driver outside page objects, add a
`code.forbidden-api-list` entry with `allowed-in: ["..pages.."]`. See the
[code checks](checks.md#code-checks).

### Environments, services and personas

The reference guard expects one file per environment in `src/test/resources/environments` (`local.properties`,
`qa.properties`, ... or `qa.yml`, `qa.yaml`), with the same keys in every file. YAML files are flattened to
dot-separated keys, so these two are equivalent:

```properties
# src/test/resources/environments/qa.properties
service.checkout.base-url=https://checkout.qa.example.eu
persona.buyer.username=buyer@example.eu
perf.checkout-load.sla.p95-ms=800
```

```yaml
# src/test/resources/environments/qa.yml
service:
  checkout:
    base-url: https://checkout.qa.example.eu
persona:
  buyer:
    username: buyer@example.eu
perf:
  checkout-load:
    sla:
      p95-ms: 800
```

By default personas appear in steps as `Given the "buyer" is logged in` and need `persona.<name>.username` (add
other keys, such as a realm or tenant, with `references.persona-keys`); payloads live in `payloads/`, `schemas/` or
`data/`. If features live in one folder per service, set `references.service-path-pattern` to check that each carries
`@service_<service>`. Every name is configurable in the [`references`](configuration.md#references) section, and every
check passes while the convention is not used (no service tags, no environment files, no simulations). A project that
keeps its configuration in Maven profiles or elsewhere has no environment files: the environment checks then pass
without verifying anything, including `references.perf-sla-matches-simulation`.

## 7. Reading a failure

A failed check is a failed test. Surefire prints its message:

```
[ERROR] eu.keystoneqa.guard.engine.KeystoneFeatureGuard.features.tag-taxonomy -- Time elapsed: 0.250 s <<< FAILURE!
java.lang.AssertionError:
features.tag-taxonomy (severity fail in keystoneqa-guards.yml, report: .../target/keystoneqa-guards/report.html)
2 new violation(s) - fix them, or accept them with a suppression in keystoneqa-guards.yml:
  - features/Checkout/PayOrder.feature:2 Feature: unknown tag @smoke - use a tag of tags.groups in keystoneqa-guards.yml or add it there
  - features/Checkout/PayOrder.feature:2 Feature: group 'layer' (layer) requires exactly 1 tag(s) of [@api, @ui], found 0 []
```

1. **First line:** the check id, why it fails the build (`severity fail` in which file), and where the full report is.
2. **Sections:** up to four kinds of problems, each with what to do:

| Section | Meaning |
|---|---|
| `N new violation(s) - fix them, or accept them with a suppression ...` | Violations that are neither baselined nor suppressed. |
| `N baseline entr(ies) no longer occur - remove them ...` | Debt that was fixed. Good news, but the baseline must shrink with it. |
| `N suppression(s) expired - fix the violation, or renew the suppression ...` | The `until` date of a suppression has passed. |
| `N suppression(s) match nothing - remove them ...` | A suppression that no longer matches any violation. |

3. **Each violation** starts with its location (`file:line` for features, `(Class.java:line)` for code).

Every check also logs a one-line summary, even when it passes:

```
features.tag-taxonomy: FAIL (severity fail) - 2 new, 0 baselined, 0 suppressed, 0 stale baseline, 0 expired / 0 unused suppressions
```

## 8. Dealing with violations

In order of preference:

| Option | When | How |
|---|---|---|
| **Fix it** | Almost always | Change the feature, step or code. The message says what is expected. |
| **Change the rules** | The convention is wrong or incomplete for the whole project | Edit `keystoneqa-guards.yml`, for example add a tag to a group. Review it like code. |
| **Suppress it** | A specific, known exception with an owner and an end date | Add a [suppression](#10-suppressions). |
| **Baseline it** | Existing debt when a check is introduced, too much to fix at once | [Regenerate the baseline](#the-baseline). |
| **Warn** | You want to see the size of a problem before enforcing it | `warn` for the check. |
| **Switch off** | The check does not apply to the project at all | `off` for the check. It is reported as skipped. |

Precedence when several apply to one violation: **suppressed > baselined > new**.

<a id="the-baseline"></a>
## 9. The baseline

The baseline is the ratchet that lets you introduce a check on a suite that does not comply yet: what exists is
accepted, nothing new may be added, and the file can only shrink.

**File.** `src/test/resources/keystoneqa-guards-baseline.yml`, generated, committed with the project:

```yaml
# keystoneQA Guard baseline: known violations that do not fail the build (existing debt).
# GENERATED - do not edit by hand. Regenerate with: mvn test -Dkeystoneqa.guard.baseline.update=true
# Entries that no longer occur fail the build until removed, so this file only shrinks.
architecture.no-thread-sleep:
  - "Method <com.example.steps.CheckoutSteps.aRegisteredUser()> calls method <java.lang.Thread.sleep(long)> in (CheckoutSteps.java)"
features.tag-taxonomy:
  - "features/checkout/pay-order.feature Feature: unknown tag @smoke - use a tag of tags.groups in keystoneqa-guards.yml or add it there"
```

**Keys.** An entry is the violation text without line numbers (`a.feature:12` → `a.feature`,
`(Steps.java:118)` → `(Steps.java)`) and with whitespace collapsed. Moving code or adding lines above a violation
does not change its key; renaming the file or the method does.

**Generate or update it:**

```
mvn test -Dkeystoneqa.guard.baseline.update=true
```

This records, for each check that runs, every violation that is not suppressed, and removes entries that no longer
occur. Checks that pass are removed from the file; an empty baseline is deleted. Review the diff before you commit:
the baseline must only grow when the team decided to accept more debt (for example when adopting a new check).

**Rules:**

- A baselined violation does not fail the build. It is listed in the report under *Baselined (existing debt)*.
- An entry that no longer occurs **fails** the check (`baseline entr(ies) no longer occur`). Delete the line, or
  regenerate the file. This keeps the baseline honest: fixed debt cannot come back unnoticed.
- A baseline with a check id that does not exist (a renamed or removed check) fails every check:
  `Invalid ...keystoneqa-guards-baseline.yml: unknown check(s) [...] - regenerate it with -Dkeystoneqa.guard.baseline.update=true`.
  Regenerating drops the sections of unknown checks (with a warning in the log) and records the current violations
  under the current ids; review the diff. A baseline file that is not valid YAML
  (`Invalid ...keystoneqa-guards-baseline.yml: ...`) cannot be regenerated: delete it, then regenerate it.
- Never generate the baseline in CI. It is a reviewed change.

## 10. Suppressions

A suppression is an individual, reviewed exception: "this violation is accepted, for this reason, until this ticket is
done". Unlike the baseline, it is written by hand, has an owner and expires.

```yaml
suppressions:
  - check: architecture.no-thread-sleep
    match: 'LegacyPollingSteps'
    reason: legacy polling, replaced by the Waiter
    issue: ORDERS-1234
    until: 2026-06-30
```

| Field | Required | Meaning |
|---|---|---|
| `check` | yes | Check id, see the [checks reference](checks.md). |
| `match` | yes | Java regex, searched (not fully matched) in the violation key: the text without line numbers. |
| `reason` | yes | Why the violation is accepted. |
| `issue` | yes | Ticket that removes the suppression. |
| `until` | yes | Last day the suppression applies, `yyyy-mm-dd`. |

Behaviour:

- From the day after `until`, the suppression no longer applies: it is reported as **expired** and fails the check.
  Its violations count as new (or baselined) again. Fix them, or renew `until` in a reviewed change.
- A suppression that matches no violation is **unused** and fails the check. When the violation is fixed, remove the
  suppression.
- One suppression can match several violations. Keep `match` as narrow as possible: a class or method name, a feature
  file, a tag.
- Unknown check ids, missing fields, invalid regexes and invalid dates fail every guard with
  `Invalid keystoneqa-guards.yml at suppressions[N]...`.

**Suppression or baseline?** Use the baseline for anonymous existing debt when you introduce a check. Use a
suppression for a specific, deliberate decision that someone owns.

## 11. Adopting the guards on an existing suite

A large suite will not pass all checks on the first run. Introduce the guards in steps, without stopping delivery:

1. **Measure.** Set every check to `warn` and run `mvn test`. Nothing fails; open `target/keystoneqa-guards/report.html`
   to see what each check finds.

   ```yaml
   features: { tag-taxonomy: warn, kebab-case-paths: warn }
   steps: { coverage: warn, no-unused: warn, no-near-duplicates: warn, cucumber-expressions-only: warn,
            parameter-types-registered: warn, max-length: warn }
   gherkin: { banned-phrases: warn, single-when: warn, max-steps: warn, unique-scenario-names: warn,
              scenario-outline-rows: warn, no-empty-feature: warn, title-case: warn, background-size: warn }
   references: { path-matches-service: warn, service-is-configured: warn, personas-are-defined: warn,
                 resources-exist: warn, no-orphan-resources: warn, environment-parity: warn,
                 perf-sla-matches-simulation: warn, tag-targets: warn }
   code: { forbidden-apis: warn, naming: warn, todo-has-issue: warn, no-hardcoded-urls: warn,
           no-hardcoded-credentials: warn, no-test-order-dependency: warn, assertions-library: warn }
   architecture:
     rules:
       static-fields-are-final: warn
       no-standard-streams: warn
       no-java-util-logging: warn
       no-thread-sleep: warn
       steps-do-not-call-http: warn
       steps-do-not-use-ui-driver: warn
       domain-does-not-depend-on-steps: warn
       perf-does-not-depend-on-cucumber: warn
   ```

2. **Fix the rules.** Many tag violations come from tags that are legitimate but missing in the taxonomy. Complete the
   taxonomy, adapt package patterns, and set checks that do not apply to `off`.
3. **Freeze.** Remove the `warn` settings (back to `fail`), generate the baseline, review and merge it:

   ```
   mvn test -Dkeystoneqa.guard.baseline.update=true
   ```

   From now on new drift fails the build, and existing debt is visible in the report.
4. **Burn down.** Fix baselined violations in normal work. Each fix makes an entry stale; remove it in the same merge
   request. Track the number of baselined violations from `checks/*.json` if you want a trend.
5. **Done** when the baseline file is gone.

## 12. The guard report

Every run writes `target/keystoneqa-guards/` (Gradle: `build/keystoneqa-guards/`):

```
target/keystoneqa-guards/
  report.html                every check with its violations, to read in a browser
  report.md                  summary table + details of every check that found something
  report.sarif               new violations as SARIF 2.1.0, with file and line
  checks/<check-id>.json     one machine-readable result per check
```

`report.html` is a single self-contained page: no external fonts, scripts or styles, so it opens offline, from a CI
artifact and behind a firewall. It shows:

- a summary: the verdict (for example *5 of 39 checks fail*), a ring chart of failing, warning, passing and
  switched-off checks with the pass rate (of the checks that ran), and the number of new, baselined and suppressed
  violations and housekeeping problems (stale baseline entries, expired or unused suppressions);
- *Checks per guard*: one row per guard with a stacked bar of its check results, its counts and its new violations;
- one section per guard (Feature, Gherkin, Reference, Architecture and Code guard; checks with another id prefix,
  such as `myteam.*`, get a section of their own), with a side menu that shows which guards fail. Each section is a
  table of its checks, failing ones first. Failing and warning checks are open; each lists its new violations, stale
  baseline entries, expired and unused suppressions, suppressed and baselined violations, with what to do and a link
  to the file (relative to the report, so it works when opened from `target/keystoneqa-guards`);
- filters by status and a search over check ids and violation texts.

Status is never shown by colour alone: every badge also has a symbol and a word.

It opens in a dark theme, whatever the system setting. The toggle in the header switches between dark and light, and
the browser remembers the choice (`localStorage`) for the next report it opens. Printing always uses the light colours
and prints the open checks.

![HTML report of a project with five failing checks](images/html-report.png)

`report.md` starts with a summary of all checks:

```
# keystoneQA Guard report

Checks: 39 - {PASS=35, FAIL=4}

| Check | Severity | Status | New | Baselined | Suppressed | Stale baseline | Expired / unused suppressions | Evaluated |
|---|---|---|---:|---:|---:|---:|---:|---|
| `architecture.no-thread-sleep` | fail | **FAIL** | 1 | 0 | 0 | 0 | 0 / 0 | 2026-12-07T23:06:30+01:00 |
| `features.kebab-case-paths` | fail | **FAIL** | 2 | 0 | 0 | 0 | 0 / 0 | 2026-12-07T23:06:29+01:00 |
...
```

followed by one section per check with findings: new violations, stale baseline entries, expired and unused
suppressions, suppressed violations (with the suppression that matched) and baselined violations.

Status values: `PASS` (no problems), `FAIL` (problems, severity `fail`), `WARN` (problems, severity `warn`), `OFF`
(not run).

`checks/<check-id>.json`:

```json
{
  "check" : "steps.coverage",
  "severity" : "fail",
  "status" : "FAIL",
  "evaluatedAt" : "2026-12-07T23:06:29+01:00",
  "violations" : [ "features/Checkout/PayOrder.feature:6 Scenario 'Customer pays': undefined step \"When the customer pays by card\"" ],
  "baselined" : [ ],
  "suppressed" : [ ],
  "staleBaseline" : [ ],
  "expiredSuppressions" : [ ],
  "unusedSuppressions" : [ ],
  "baselineUpdated" : false
}
```

The report is rebuilt after every check from all JSON files. A check that did not run in this build (for example
because of `-Dtest`) keeps its previous result and timestamp until `mvn clean`; compare the *Evaluated* column.

`report.sarif` lists every new violation (not the baselined or suppressed ones) as a result of the rule with the
check id, at level `error` (severity `fail`) or `warning` (severity `warn`), located at the feature, source or
resource file it is about, relative to the project directory. Violations that concern no single file point at
`keystoneqa-guards.yml`. Each result has a fingerprint without line numbers, the same key as the baseline, so code
scanning tools recognise a violation that only moved.

Uses: open `report.html` locally or as a CI artifact, attach `report.md` to pull or merge requests, upload `report.sarif` to GitHub code scanning for inline
annotations (see [installation 9](installation.md#9-ci-pipeline)), or collect the JSON files to chart the debt over
time.

## 13. Writing your own checks

The building blocks of the guards are public API in `eu.keystoneqa.guard.*`, so a project can add stricter checks as
ordinary JUnit tests.

| Class | Use |
|---|---|
| `GuardConfig.load("keystoneqa-guards.yml")` | The merged, validated rules, for example the tag taxonomy. |
| `TagTaxonomy.from(config.tags())` | The taxonomy, ready to validate parsed features. |
| `FeatureChecks.tagViolations(dir, taxonomy)`, `tagTaxonomyTests(dir, taxonomy)` | Tag violations as a list, or one JUnit dynamic test per feature file. |
| `FeatureChecks.kebabCaseViolations(dir)`, `assertKebabCasePaths(dir)`, `featureFiles(dir)` | Feature path checks and listing. |
| `StepDefinitionCoverage.violations("classpath:features", glue...)`, `dryRun(...)`, `analyse(...)` | Undefined and ambiguous steps; dry-run exit status; step definitions with their usage. Needs `cucumber-java`. |
| `StepHygiene.*` | The `steps.*` checks on compiled classes (unused, near duplicates, regexes, parameter types, length). |
| `GherkinFeature.read(dir, file)`, `GherkinChecks.*` | Parsed features (backgrounds, rules, outlines, tables) and the `gherkin.*` checks. |
| `Environments.read(dir)`, `ReferenceChecks.*` | Environment properties and the `references.*` checks. |
| `JavaSource.readAll(dir)`, `SourceChecks.*`, `CodeRules.*` | Tokenised test sources and the `code.*` checks. |
| `KeystoneRules.*` | The ArchUnit rules of the architecture guard, to reuse with other packages. |
| `GuardEnforcer`, `Baseline`, `GuardReport`, `CheckResult` | Severity, suppressions, baseline and report for your own violations. |

**Example: a stricter tag check for one folder.** One dynamic test per feature file, so the IDE shows each file:

```java
class PaymentFeatureTagsTest {

    @TestFactory
    Stream<DynamicTest> paymentFeaturesFollowTheTaxonomy() {
        GuardConfig config = GuardConfig.load(GuardConfig.PROJECT_RESOURCE);
        return FeatureChecks.tagTaxonomyTests(
                Path.of("src/test/resources/features/payment"), TagTaxonomy.from(config.tags()));
    }
}
```

**Example: an ArchUnit rule for another package.** Add `com.tngtech.archunit:archunit-junit5` to your test
dependencies (keystoneqa-guard does not bring the ArchUnit JUnit engine):

```java
@AnalyzeClasses(packages = "com.example.qa")
class ProjectRulesTest {

    @ArchTest
    static final ArchRule SUPPORT_DOES_NOT_USE_STEPS =
            KeystoneRules.packageDoesNotDependOn("..support..", "..steps..", "io.cucumber..");
}
```

**Example: your own check with severity, baseline and report.** `GuardEnforcer` classifies violations; it does no
I/O:

```java
@Test
void everyFeatureHasADescription() {
    List<String> violations = findFeaturesWithoutDescription();          // your logic, one line per violation
    Path baselineFile = Path.of("src/test/resources/project-guards-baseline.yml");
    CheckResult result = new GuardEnforcer(List.of(), Baseline.load(baselineFile), LocalDate.now())
            .evaluate("project.feature-descriptions", Severity.FAIL, violations);
    new GuardReport(Path.of("target/keystoneqa-guards")).write(result);
    if (result.status() == CheckResult.Status.FAIL) {
        throw new AssertionError(result.describeProblems());
    }
}
```

Own check ids are not known to `keystoneqa-guards.yml`, so they cannot be configured or suppressed there, and must
not be written to the guards' baseline file (it rejects unknown check ids). Use a separate baseline file as above.
Writing to the same report directory adds the check to `report.html`, `report.md` and `report.sarif`.

To propose a check for every keystoneQA project, see [development](development.md#adding-a-check).

## 14. Team practices

- **Treat `keystoneqa-guards.yml` like code.** Changes to severities, taxonomy and suppressions go through review. A
  CODEOWNERS entry for the file makes this explicit.
- **`off` is a team decision.** It is visible as a skipped test that names the setting.
- **Prefer fixing over suppressing**, and suppressing over baselining once a check is in place.
- **Keep `until` short** (weeks, not years). A renewed suppression is a conscious decision; a forgotten one fails.
- **Remove stale entries in the same merge request** that fixed them. The guard tells you which.
- **Run `mvn test` before pushing.** The guards take seconds and need no environment.
