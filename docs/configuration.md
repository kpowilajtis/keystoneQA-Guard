# Configuration reference

`keystoneqa-guard` has two kinds of configuration:

| | File | Answers | Format |
|---|---|---|---|
| [Base properties](#base-properties) | `src/test/resources/junit-platform.properties` | *Where* are glue, features, classes, baseline, report? Are the guards on? | JUnit Platform configuration parameters |
| [Rules](#rules-keystoneqa-guardsyml) | `src/test/resources/keystoneqa-guards.yml` | *What* is checked, and how strictly? | YAML, validated against a JSON Schema |

## Base properties

Base properties are [JUnit Platform configuration parameters](https://junit.org/junit5/docs/current/user-guide/#running-tests-config-params).
They can be set, from lowest to highest priority:

1. in `src/test/resources/junit-platform.properties`;
2. as JVM system properties: `mvn test -Dkey=value` (Surefire passes Maven user properties to the test JVM);
3. in Surefire/Failsafe:
   ```xml
   <configuration>
       <properties>
           <configurationParameters>
               keystoneqa.guard.report-dir=target/reports/guards
           </configurationParameters>
       </properties>
   </configuration>
   ```

| Property | Default | Meaning |
|---|---|---|
| `cucumber.glue` | none | Comma-separated glue packages for the Cucumber dry-run of the `steps.*` checks. The same property configures the Cucumber engine, so it is usually already there. Required when the project has feature files. |
| `keystoneqa.guard.enabled` | `true` | `false` switches every guard off: the engine contributes no tests. |
| `keystoneqa.guard.config` | `keystoneqa-guards.yml` | Classpath resource with the rules. |
| `keystoneqa.guard.project-dir` | Maven `basedir`, else the working directory | Base directory of every relative path below. |
| `keystoneqa.guard.features-dir` | `src/test/resources/features` | Feature sources read by the `features.*`, `gherkin.*` and `references.*` checks. Searched recursively for `*.feature`. |
| `keystoneqa.guard.features` | `classpath:features` | Feature location passed to the Cucumber dry-run of `steps.coverage` and `steps.no-unused`. Any Cucumber feature path works (`classpath:`, file path). |
| `keystoneqa.guard.test-classes` | Maven `target/test-classes`, Gradle `build/classes/java/test` | Compiled test code checked by the architecture and code guards and the `steps.*` checks. |
| `keystoneqa.guard.test-sources` | `src/test/java` | Test sources read by `steps.max-length`, `code.todo-has-issue`, `code.no-hardcoded-urls`, `code.no-hardcoded-credentials` and the `references.*` resource checks. |
| `keystoneqa.guard.test-resources` | `src/test/resources` | Test resources: base of `references.orphan-dirs` and of resource references. |
| `keystoneqa.guard.environments-dir` | `src/test/resources/environments` | Environment files (`<environment>.properties`, `.yml` or `.yaml`) read by the `references.*` checks. |
| `keystoneqa.guard.baseline` | `src/test/resources/keystoneqa-guards-baseline.yml` | Baseline file. |
| `keystoneqa.guard.baseline.update` | `false` | `true` regenerates the baseline instead of enforcing it. Command line only, never commit it. |
| `keystoneqa.guard.continue-on-failure` | `false` | `true` lets the build go on when a check fails: the check's test is reported as skipped (aborted) with the failure message, logged at error level, and still shown as failed in the report. In the [guards-first setup](installation.md#34-run-the-guards-before-the-tests) the project's tests then run after the guards. Configuration errors still fail. |
| `keystoneqa.guard.report-dir` | Maven `target/keystoneqa-guards`, Gradle `build/keystoneqa-guards` | Report directory. |

Notes:

- Relative paths are resolved against `keystoneqa.guard.project-dir`. Absolute paths are used as they are.
- Empty values count as not set.
- **Gradle** is detected when the project directory contains `build.gradle` or `build.gradle.kts` and no `pom.xml`.
- **Defaults vs explicit values.** When a directory keeps its default and does not exist, the checks that need it
  are simply not contributed (an API-only project has no features) or find nothing (no environment files). When you
  set one explicitly and it does not exist, the checks that read it fail, so that a typo cannot silently disable them:
  `No feature files in <dir>, the directory configured as keystoneqa.guard.features-dir; fix the path or remove the parameter`,
  `No directory <dir>, the directory configured as keystoneqa.guard.environments-dir; fix the path or remove the parameter`.

### Examples

Cucumber project with two glue packages and features in a non-standard folder:

```properties
cucumber.glue=com.example.qa.steps, com.example.qa.hooks
keystoneqa.guard.features-dir=src/test/resources/acceptance
keystoneqa.guard.features=classpath:acceptance
```

Guards switched off for one module of a multi-module build:

```properties
keystoneqa.guard.enabled=false
```

Different rules file per environment (for example a stricter set in a nightly job):

```
mvn test -Dkeystoneqa.guard.config=keystoneqa-guards-strict.yml
```

## Rules: `keystoneqa-guards.yml`

The project's file on the test classpath (normally `src/test/resources/keystoneqa-guards.yml`), merged over the
defaults shipped in the library.

### Merging with the defaults

The defaults (`META-INF/keystoneqa/guards-defaults.yml` in the jar), abridged; every key and default is listed in
the sections below:

```yaml
tags:
  unknown-tags: fail
features:
  tag-taxonomy: fail
  kebab-case-paths: fail
steps:
  coverage: fail
  no-unused: fail
  # ... one severity per check, plus limits
  near-duplicate-threshold: 0.1
  max-statements: 10
gherkin:
  banned-phrases: fail
  # ...
  max-steps-limit: 10
references:
  path-matches-service: fail
  # ...
  service-url-key: "service.{service}.base-url"
  persona-keys: ["persona.{persona}.username"]
  tag-target-list: []
architecture:
  packages:
    steps: "..steps.."
    domain: "..domain.."
    perf: "..perf.."
  rules:
    static-fields-are-final: fail
    # ... one severity per rule
code:
  forbidden-apis: fail
  # ...
suppressions: []
```

Merge rules:

- **Mappings are merged key by key.** `architecture: { rules: { no-thread-sleep: warn } }` changes one rule and keeps
  the other seven at `fail`.
- **Lists and scalars replace.** `tags.groups.layer.tags`, `gherkin.banned-phrase-list`, `code.forbidden-api-list` and
  `suppressions` are taken as written in the project file: to extend a default list, copy it.
- A missing or empty project file means: defaults only.

So a project writes its tag taxonomy and only the values it deliberately changes.

### Strict validation

The file is itself a guard against drift, so it is read strictly. Any of the following fails **every** check, with
the file and the YAML path or line:

| Problem | Example message |
|---|---|
| Unknown or misspelt key | `Invalid keystoneqa-guards.yml at tags.groups.layer: unknown key 'mni' (allowed: [...])` |
| Wrong type | `Invalid keystoneqa-guards.yml at architecture.rules.no-thread-sleep: ...` |
| Invalid severity | `... 'error' is not a severity, use one of fail, warn, off` |
| Duplicate key | `Invalid keystoneqa-guards.yml (line N): Duplicate field '...'` |
| YAML syntax error | `Invalid keystoneqa-guards.yml (line N): ...` |
| Unquoted tag | `... - YAML reserves @, quote tags: "@api"` |
| Root is not a mapping | `Invalid keystoneqa-guards.yml: the root must be a mapping of guard sections` |

One leniency: where a list is expected (`tags`, `required-if`, `allowed-if`, `persona-keys`, `orphan-dirs`, ...), a
single value is read as a one-element list, so `required-if: "@api"` means `required-if: ["@api"]`. The JSON Schema
types these settings as arrays, so the editor still flags the single value; write lists to keep both quiet.

### Editor support (JSON Schema)

The jar contains `META-INF/keystoneqa/keystoneqa-guards.schema.json` (JSON Schema draft-07, `$id`
`https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json`). It documents every key and value and enables
autocomplete and validation in VS Code (Red Hat YAML extension) and IntelliJ. Reference it in the first line:

```yaml
# yaml-language-server: $schema=https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
```

See [installation, IDE setup](installation.md#8-ide-setup) for local alternatives.

### Severity values

Used by every check below.

| Value | Behaviour |
|---|---|
| `fail` (default) | New violations, stale baseline entries, expired and unused suppressions fail the check, and so the build. |
| `warn` | The check runs and writes everything to the log (`WARN`) and the report. It never fails. |
| `off` | The check does not run. It is reported as a skipped test with the message `<check> is off in keystoneqa-guards.yml`, and as `OFF` in the report. |

YAML 1.1 reads an unquoted `off` as the boolean `false`. Both mean off; `true` is rejected.

### `tags`

The tag taxonomy for `features.tag-taxonomy`. Required in projects with feature files. A guide to designing one is in
the [user guide](user-guide.md#designing-a-tag-taxonomy).

| Key | Type | Default | Meaning |
|---|---|---|---|
| `tags.unknown-tags` | `fail` \| `ignore` | `fail` | What to do with a tag that belongs to no group. Use `ignore` only during a migration. |
| `tags.groups` | mapping of group name → group | none | The groups, in the order they are reported. At least one group. |

A group:

| Key | Type | Default | Meaning |
|---|---|---|---|
| `description` | string | the group name | Purpose, shown in violation messages. |
| `tags` | list of tags | `[]` | Literal tags of the group. Each must match `@\S+` and be quoted. |
| `pattern` | Java regex | none | Tags of the group by pattern; the whole tag must match. Use single quotes. |
| `applies-to` | `feature` \| `scenario` \| `any` | `any` | Where the tags may be placed and how they are counted, see below. |
| `min` | integer ≥ 0 | `0` | Minimum number of tags of the group. |
| `max` | integer ≥ 0 | unbounded | Maximum number of tags of the group. |
| `required-if` | list of tags | `[]` | `min` applies only when the effective tags contain one of these tags. `max` always applies. |
| `allowed-if` | list of tags | `[]` | Tags of the group are allowed only when the tags in context contain one of these tags; otherwise each one is reported as `tag @x (g) is only allowed together with one of [@ui]`. For `applies-to: feature` the context is the feature tags, otherwise the effective tags. |

`applies-to`:

| Value | Allowed placement | Counted |
|---|---|---|
| `feature` | `Feature:` line only. Elsewhere: `tag X (group) must be placed on the Feature line` | Once per feature, on the feature tags. |
| `scenario` | Below the `Feature:` line (`Rule`, `Scenario`, `Scenario Outline`, `Examples`). On the feature line: `... must be placed on scenarios, not on the Feature line` | Per executable scenario, on its own tags. |
| `any` | Anywhere | Per executable scenario, on its effective tags. |

*Executable scenario:* a `Scenario`, or one `Examples` block of a `Scenario Outline`. *Effective tags:* feature tags
plus `Rule`, `Scenario`/`Scenario Outline` and `Examples` tags.

Validation of the taxonomy (message prefix `Invalid tags section of keystoneqa-guards.yml:`):

| Rule | Message |
|---|---|
| At least one group | `'tags.groups' must declare at least one group` |
| A group has `tags` and/or `pattern` | `group 'g' is empty; it needs 'tags' and/or 'pattern'` |
| Tags are `@` followed by non-blank characters | `group 'g': 'x' is not a valid tag (must start with @, no spaces)` |
| Patterns compile | `group 'g': invalid pattern '...': ...` |
| `0 <= min <= max` | `group 'g': requires 0 <= min <= max (min=2, max=1)` |
| `required-if` needs `min > 0` | `group 'g': required-if has no effect without min > 0` |
| `required-if` tags belong to a group | `group 'g': required-if tag @x belongs to no group` |
| `allowed-if` tags belong to another group | `group 'g': allowed-if tag @x belongs to no group` / `... belongs to the group itself` |
| With both, `required-if` ⊆ `allowed-if` | `group 'g': required-if tag @x is not in allowed-if, so the group could never be satisfied` |
| A tag belongs to one group only | `tag @x is declared in both 'a' and 'b'` / `tag @x of 'a' also matches the pattern of 'b'` |
| `unknown-tags` value | `'tags.unknown-tags' must be 'fail' or 'ignore' but was '...'` |

No tag is built in: the taxonomy is yours. The [user guide](user-guide.md#example-taxonomies) shows example
taxonomies for API, UI and mixed suites.

Example:

```yaml
tags:
  unknown-tags: fail
  groups:
    layer:    { description: test layer, tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
    suite:    { tags: ["@smoke", "@regression"], min: 1, max: 1 }
    endpoint: { pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*', applies-to: scenario, min: 1,
                required-if: ["@api"], allowed-if: ["@api"] }
    page:     { pattern: '@page_[a-z0-9]+(-[a-z0-9]+)*', min: 1, required-if: ["@ui"], allowed-if: ["@ui"] }
    issue:    { pattern: '@issue=ORDERS-\d+', applies-to: scenario }
    status:   { tags: ["@wip", "@flaky"], max: 1 }
```

### `features`

| Key | Default | Check |
|---|---|---|
| `features.tag-taxonomy` | `fail` | [`features.tag-taxonomy`](checks.md#featurestag-taxonomy) |
| `features.kebab-case-paths` | `fail` | [`features.kebab-case-paths`](checks.md#featureskebab-case-paths) |

### `steps`

| Key | Default | Meaning |
|---|---|---|
| `coverage` | `fail` | [`steps.coverage`](checks.md#stepscoverage) |
| `no-unused` | `fail` | [`steps.no-unused`](checks.md#stepsno-unused) |
| `no-near-duplicates` | `fail` | [`steps.no-near-duplicates`](checks.md#stepsno-near-duplicates) |
| `cucumber-expressions-only` | `fail` | [`steps.cucumber-expressions-only`](checks.md#stepscucumber-expressions-only) |
| `parameter-types-registered` | `fail` | [`steps.parameter-types-registered`](checks.md#stepsparameter-types-registered) |
| `max-length` | `fail` | [`steps.max-length`](checks.md#stepsmax-length) |
| `near-duplicate-threshold` | `0.1` | Normalised Levenshtein distance (`0` ≤ value < `1`) up to which two step expressions are near duplicates. |
| `parameter-types-package` | `architecture.packages.steps` | ArchUnit package pattern where `@ParameterType` methods live, for example `..steps.parameters..`. |
| `max-statements` | `10` | Maximum number of statements of a step definition method. |

### `gherkin`

| Key | Default | Meaning |
|---|---|---|
| `banned-phrases` | `fail` | [`gherkin.banned-phrases`](checks.md#gherkinbanned-phrases) |
| `banned-phrase-list` | click, button, xpath/css, status code, json path, URLs, sleep, wait for | List of `{ pattern: <Java regex>, reason: <text> }`. Replaces the default list. |
| `single-when` | `fail` | [`gherkin.single-when`](checks.md#gherkinsingle-when) |
| `max-steps` | `fail` | [`gherkin.max-steps`](checks.md#gherkinmax-steps) |
| `max-steps-limit` | `10` | Maximum number of steps of a scenario, background included. |
| `unique-scenario-names` | `fail` | [`gherkin.unique-scenario-names`](checks.md#gherkinunique-scenario-names) |
| `unique-scenario-names-scope` | `feature` | `feature`: unique within each feature. `project`: unique across all features. |
| `scenario-outline-rows` | `fail` | [`gherkin.scenario-outline-rows`](checks.md#gherkinscenario-outline-rows) |
| `scenario-outline-min-rows` | `2` | Minimum number of example rows of a scenario outline. |
| `no-empty-feature` | `fail` | [`gherkin.no-empty-feature`](checks.md#gherkinno-empty-feature) |
| `title-case` | `fail` | [`gherkin.title-case`](checks.md#gherkintitle-case) |
| `title-case-style` | `sentence` | `sentence`, `title` or `any`. |
| `title-case-exceptions` | `[]` | Capitalised words allowed anywhere in a sentence-case name (proper nouns). Acronyms are always allowed. |
| `background-size` | `fail` | [`gherkin.background-size`](checks.md#gherkinbackground-size) |
| `background-size-limit` | `5` | Maximum number of steps of a background. |
| `persona-pattern` | `the "([^"]+)" (?:is logged in\|logs in)` | Java regex finding persona names in steps (group 1); used by `references.personas-are-defined`. |

```yaml
gherkin:
  banned-phrase-list:
    - { pattern: '(?i)\bclick(s|ed|ing)?\b', reason: "describe intent, not UI mechanics" }
    - { pattern: '(?i)\bendpoint\b', reason: "name the business capability, not the API" }
  title-case-exceptions: [GitHub, Kafka]
  max-steps-limit: 8
```

### `references`

| Key | Default | Meaning |
|---|---|---|
| `path-matches-service` | `fail` | [`references.path-matches-service`](checks.md#referencespath-matches-service) |
| `service-is-configured` | `fail` | [`references.service-is-configured`](checks.md#referencesservice-is-configured) |
| `personas-are-defined` | `fail` | [`references.personas-are-defined`](checks.md#referencespersonas-are-defined) |
| `resources-exist` | `fail` | [`references.resources-exist`](checks.md#referencesresources-exist) |
| `no-orphan-resources` | `fail` | [`references.no-orphan-resources`](checks.md#referencesno-orphan-resources) |
| `environment-parity` | `fail` | [`references.environment-parity`](checks.md#referencesenvironment-parity) |
| `perf-sla-matches-simulation` | `fail` | [`references.perf-sla-matches-simulation`](checks.md#referencesperf-sla-matches-simulation) |
| `tag-targets` | `fail` | [`references.tag-targets`](checks.md#referencestag-targets) |
| `service-tag-prefix` | `@service_` | Prefix of service tags; the rest of the tag is the service name. |
| `service-path-pattern` | none | Java regex matched against the whole feature path below the features directory, group 1 capturing the service folder, for example `'([^/]+)/.+'`. Not set: `path-matches-service` is inactive. |
| `service-registry` | none | Fully qualified name of an enum listing the services. Not set: the registry is not checked. |
| `service-url-key` | `service.{service}.base-url` | Environment key of a service's base URL. |
| `persona-keys` | `[persona.{persona}.username]` | Environment keys every persona needs; `{persona}` is the kebab-case persona name. |
| `reference-patterns` | `payloads/`, `schemas/`, `data/` paths with a file extension | Java regexes finding resource references (group 1 if present, else the whole match). |
| `orphan-dirs` | `[payloads, schemas, data]` | Folders below `keystoneqa.guard.test-resources` whose files must be referenced. |
| `local-environments` | `[local]` | Environments (file names without extension) allowed to point to `localhost`. |
| `perf-sla-prefix` | `perf.{simulation}.sla.` | Prefix of a simulation's SLA keys; `{simulation}` is the kebab-case class name without the simulation suffix. |
| `perf-simulation-suffix` | `Simulation` | Class name suffix of a performance simulation in `architecture.packages.perf`. |
| `perf-simulation-base-classes` | `[io.gatling.javaapi.core.Simulation]` | Fully qualified base classes or interfaces that make a class a simulation, whatever its name. |
| `tag-target-list` | `[]` | Tag families and what each tag points to, see below. |

A `tag-target-list` entry:

| Key | Required | Meaning |
|---|---|---|
| `tag` | yes | Java regex matching the whole tag; group 1 captures the name, for example `'@page_([a-z0-9-]+)'`. |
| `class-name` | one of `class-name` / `resource` | Simple name of the class each tag needs, for example `'{Name}Page'`. |
| `in-package` | no | ArchUnit package pattern the class must be in, for example `'..pages..'`. Only with `class-name`. |
| `resource` | one of `class-name` / `resource` | Path below the test resources (or the features directory) each tag needs, for example `'data/{name}.csv'`. |

In `class-name` and `resource`, `{name}` is the captured name and `{Name}` the same name in PascalCase (split on
non-alphanumerics, each part capitalised: `onboarding-request` → `OnboardingRequest`, `userRoles` → `UserRoles`).

```yaml
references:
  service-path-pattern: 'api/([^/]+)/.+'      # features/api/<service>/... carries @service_<service>
  persona-keys: ["persona.{persona}.username", "persona.{persona}.tenant"]
  tag-target-list:
    - { tag: '@page_([a-z0-9-]+)', class-name: '{Name}Page', in-package: '..pages..' }
    - { tag: '@dataset_([a-z0-9-]+)', resource: 'data/{name}.csv' }
```

### `code`

| Key | Default | Meaning |
|---|---|---|
| `forbidden-apis` | `fail` | [`code.forbidden-apis`](checks.md#codeforbidden-apis) |
| `forbidden-api-list` | `System#getenv` (allowed in `..config..`), `Date#new` | List of `{ api, use, reason, allowed-in }`, see below. Replaces the default list. |
| `naming` | `fail` | [`code.naming`](checks.md#codenaming) |
| `naming-rules` | `{Steps: steps, Simulation: perf, Client: domain, Service: domain}` | Class name suffix → `steps`, `domain`, `perf` (a layer of `architecture.packages`) or an ArchUnit package pattern. Merged key by key; `null` removes a rule. |
| `todo-has-issue` | `fail` | [`code.todo-has-issue`](checks.md#codetodo-has-issue) |
| `issue-pattern` | `[A-Z][A-Z0-9]+-\d+` | Java regex of an issue key, searched on the `TODO`/`FIXME` comment line. |
| `no-hardcoded-urls` | `fail` | [`code.no-hardcoded-urls`](checks.md#codeno-hardcoded-urls) |
| `allowed-urls` | W3C and JSON Schema URLs | Java regexes (full match) of URL literals that are not environment specific. |
| `urls-allowed-in` | `[..config..]` | ArchUnit package patterns where URL literals are allowed. |
| `no-hardcoded-credentials` | `fail` | [`code.no-hardcoded-credentials`](checks.md#codeno-hardcoded-credentials) |
| `credential-name-pattern` | names containing `password`, `passwd`, `secret`, `token`, not ending in `key`, `name`, `header`, `path`, `url`, ... | Java regex (full match) of names that hold credentials. |
| `no-test-order-dependency` | `fail` | [`code.no-test-order-dependency`](checks.md#codeno-test-order-dependency) |
| `assertions-library` | `fail` | [`code.assertions-library`](checks.md#codeassertions-library) |
| `assertion-library` | `AssertJ (Assertions.assertThat)` | The project's assertion library, shown in violations as the replacement. |
| `banned-assertions` | `org.junit.Assert`, `junit.framework.Assert`, `org.testng.Assert`, `org.hamcrest.MatcherAssert` | Assertion classes (`pkg.Class`) or packages (`pkg..`) banned everywhere. Replaces the default list. |
| `banned-assertions-in-steps` | `[org.junit.jupiter.api.Assertions]` | Assertion classes or packages banned in `architecture.packages.steps` only. |

A forbidden API:

| Key | Required | Meaning |
|---|---|---|
| `api` | yes | `com.example.Type` (the class), `com.example.Type#method` (all overloads), `com.example.Type#new` (constructors) or `com.example..` (a package). |
| `use` | yes | The replacement, shown in the message. |
| `reason` | no | Why, shown in the message. |
| `allowed-in` | no | ArchUnit package patterns where the API stays allowed. |

```yaml
code:
  forbidden-api-list:
    - { api: "java.lang.System#getenv", use: "the project configuration", allowed-in: ["..config.."] }
    - { api: "java.util.Date#new", use: "java.time with an injectable Clock" }
    - { api: "org.junit.Assert", use: "AssertJ", reason: "JUnit 4 is not on the platform" }
  naming-rules:
    Page: "..domain.pages.."
    Service: null
```

### `architecture`

`architecture.packages`: [ArchUnit package patterns](https://www.archunit.org/userguide/html/000_Index.html#_package_identifiers)
of the project's layers (`..` matches any number of packages).

| Key | Default | Meaning |
|---|---|---|
| `architecture.packages.steps` | `..steps..` | Step definitions. |
| `architecture.packages.domain` | `..domain..` | API clients, page objects, models. |
| `architecture.packages.perf` | `..perf..` | Performance tests (for example Gatling simulations). |

`architecture.rules`: one severity per rule. The check id is `architecture.<rule>`.

| Key | Default | Check |
|---|---|---|
| `static-fields-are-final` | `fail` | [`architecture.static-fields-are-final`](checks.md#architecturestatic-fields-are-final) |
| `no-standard-streams` | `fail` | [`architecture.no-standard-streams`](checks.md#architectureno-standard-streams) |
| `no-java-util-logging` | `fail` | [`architecture.no-java-util-logging`](checks.md#architectureno-java-util-logging) |
| `no-thread-sleep` | `fail` | [`architecture.no-thread-sleep`](checks.md#architectureno-thread-sleep) |
| `steps-do-not-call-http` | `fail` | [`architecture.steps-do-not-call-http`](checks.md#architecturesteps-do-not-call-http) |
| `steps-do-not-use-ui-driver` | `fail` | [`architecture.steps-do-not-use-ui-driver`](checks.md#architecturesteps-do-not-use-ui-driver) |
| `domain-does-not-depend-on-steps` | `fail` | [`architecture.domain-does-not-depend-on-steps`](checks.md#architecturedomain-does-not-depend-on-steps) |
| `perf-does-not-depend-on-cucumber` | `fail` | [`architecture.perf-does-not-depend-on-cucumber`](checks.md#architectureperf-does-not-depend-on-cucumber) |

### `suppressions`

A list of reviewed, expiring exceptions. All fields are required.

| Key | Type | Meaning |
|---|---|---|
| `check` | check id | One of the 39 [check ids](#check-ids). |
| `match` | Java regex | Searched (`find`, not a full match) in the violation key: the violation text without line numbers, whitespace collapsed. |
| `reason` | string | Why the violation is accepted. |
| `issue` | string | Ticket that removes the suppression. |
| `until` | date `yyyy-mm-dd` | Last day the suppression applies. |

```yaml
suppressions:
  - check: architecture.no-thread-sleep
    match: 'LegacyPollingSteps'
    reason: legacy polling, replaced by the Waiter
    issue: ORDERS-1234
    until: 2026-06-30
  - check: features.tag-taxonomy
    match: 'features/legacy/.*unknown tag @manual'
    reason: manual test cases are migrated to the test management tool
    issue: ORDERS-1300
    until: 2026-03-31
```

Validation messages (prefix `Invalid keystoneqa-guards.yml at suppressions[N]`): `: empty entry`,
`: '<field>' is required`, `.check: unknown check '...' (known: [...])`, `.match: invalid regex: ...`,
`.until: '...' is not a date (yyyy-mm-dd)`.

Behaviour (expired, unused, precedence) is described in the [user guide](user-guide.md#10-suppressions).

## Check ids

39 checks in 5 guards. Details in the [checks reference](checks.md).

| Guard | Check ids |
|---|---|
| `KeystoneFeatureGuard` | `features.tag-taxonomy`, `features.kebab-case-paths`, `steps.coverage`, `steps.no-unused`, `steps.no-near-duplicates`, `steps.cucumber-expressions-only`, `steps.parameter-types-registered`, `steps.max-length` |
| `KeystoneGherkinGuard` | `gherkin.banned-phrases`, `gherkin.single-when`, `gherkin.max-steps`, `gherkin.unique-scenario-names`, `gherkin.scenario-outline-rows`, `gherkin.no-empty-feature`, `gherkin.title-case`, `gherkin.background-size` |
| `KeystoneReferenceGuard` | `references.path-matches-service`, `references.service-is-configured`, `references.personas-are-defined`, `references.resources-exist`, `references.no-orphan-resources`, `references.environment-parity`, `references.perf-sla-matches-simulation`, `references.tag-targets` |
| `KeystoneArchitectureGuard` | `architecture.static-fields-are-final`, `architecture.no-standard-streams`, `architecture.no-java-util-logging`, `architecture.no-thread-sleep`, `architecture.steps-do-not-call-http`, `architecture.steps-do-not-use-ui-driver`, `architecture.domain-does-not-depend-on-steps`, `architecture.perf-does-not-depend-on-cucumber` |
| `KeystoneCodeGuard` | `code.forbidden-apis`, `code.naming`, `code.todo-has-issue`, `code.no-hardcoded-urls`, `code.no-hardcoded-credentials`, `code.no-test-order-dependency`, `code.assertions-library` |

Check ids are used in suppressions, in the baseline, in the report and as test names in the Surefire reports.

## Files at a glance

| File | Written by | Commit it? |
|---|---|---|
| `src/test/resources/junit-platform.properties` | you | yes |
| `src/test/resources/keystoneqa-guards.yml` | you | yes |
| `src/test/resources/keystoneqa-guards-baseline.yml` | `-Dkeystoneqa.guard.baseline.update=true` | yes |
| `target/keystoneqa-guards/report.html`, `report.md`, `report.sarif`, `checks/*.json` | every run | no (build output) |
