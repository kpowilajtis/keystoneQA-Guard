# keystoneQA Guard roadmap

Guards planned for `keystoneqa-guard` after the current set. The current set covers the tag taxonomy, kebab-case
feature paths, step coverage and the architecture rules, plus severity, baseline, suppressions and the report.

**Status.** §1 (cross-reference consistency), §2 (Gherkin quality), §4 (step-definition hygiene) and §5 (code
conventions) are implemented: 28 checks in the `references`, `gherkin`, `steps` and `code` sections, documented in
the [checks reference](docs/checks.md). Their sections below are kept as the design record. The other items are
proposals and not implemented. The aim is the same as for the existing guards: stop the drift that slowly
builds up in long-lived test projects (naming, structure, configuration and test quality) before it reaches `main`.

## Rules for every new guard

- **Configured in `keystoneqa-guards.yml`.** Each check gets a severity (`fail | warn | off`) in a section of
  `guards-defaults.yml`, and the check id is derived from it (for example `gherkin.single-when`). Add the setting to the
  config record, the defaults, and `keystoneqa-guards.schema.json`; `GuardConfigSchemaTest` keeps them in sync.
- **Ship enabled where possible.** New checks default to `fail`. A project adopts them with a baseline
  (`-Dkeystoneqa.guard.baseline.update=true`) or with suppressions, not by switching them off.
- **Line-independent violations.** Messages go through `Enforcement.enforce` and must identify the problem without
  relying on line numbers (`path: what is wrong`), so baselines and suppressions survive unrelated edits.
- **No environment needed.** Guards run under `mvn test` with no network access, no secrets and no running system.
- **Fast.** Parse each feature file and scan the classpath once per run and share the result. A guard costs
  milliseconds, not seconds.
- **Tested in keystoneqa-guard.** Every check has unit tests with passing and failing fixtures, and a negative run against a
  sample test project.

## 1. Cross-reference consistency (implemented)

These checks catch artefacts that individually look fine but no longer fit together. This kind of drift is the
hardest to notice in review.

| Check id | Rule | Drift it prevents |
|---|---|---|
| `references.path-matches-service` | A feature in a service folder (opt-in: `references.service-path-pattern`) carries `@service_<service>`, and a `@service_` tag matches its folder. | Features moved or copied without retagging, so tag-based runs miss or include the wrong tests. |
| `references.service-is-configured` | Every `@service_x` value exists in the `Service` enum or registry and has `service.x.base-url` in **every** committed environment. | A new service that runs on one environment and fails on the others. |
| `references.personas-are-defined` | Every persona named in Gherkin (for example `Given the "data provider admin" is logged in`) has the configured `references.persona-keys` (default `persona.<name>.username`) in config. | Typos in personas and personas deleted from config while still in use; today these only show up at runtime. |
| `references.resources-exist` | Every payload, schema or test-data file referenced from features or steps exists. | Broken references after renames, discovered only in the nightly run. |
| `references.no-orphan-resources` | Every file under `src/test/resources/{payloads,schemas,data}` is referenced somewhere. | Dead test data that nobody dares to delete. |
| `references.environment-parity` | All `environments/*.properties` define the same key set. Values must not point to `localhost` or `127.0.0.1` except in `local`. | Environments drift apart; local URLs leak into shared configs. |
| `references.perf-sla-matches-simulation` | Every `perf.<simulation>.*` key belongs to an existing simulation class, and every simulation has SLA keys. | Load tests without assertions; SLAs left behind for deleted simulations. |
| `references.tag-targets` | Every tag of a configured family (`references.tag-target-list`) points to an existing class or resource, for example `@page_x` to `XPage`. | Tags that keep promising coverage of a page object or data set that was renamed or deleted. |

Implementation notes:

- Persona extraction needs a configurable pattern: `gherkin.persona-pattern: 'the "([^"]+)" (is logged in|logs in)'`.
- The service registry should be read through the same API the runtime uses (`Service` / `HttpSettings`), not by a
  second parser.
- Resource references can be found with a list of configurable regexes over features and Java sources, for example
  `resources.reference-patterns`.

## 2. Gherkin quality (implemented)

These checks keep features declarative and readable as business documentation, which is the first thing to rot.

| Check id | Rule |
|---|---|
| `gherkin.banned-phrases` | Configurable list of implementation-leak phrases (`click`, `button`, `xpath`, `css`, `status code 200`, `json path`, `http://`, `sleep`, `wait for`). Each entry is a regex with a reason. |
| `gherkin.single-when` | At most one `When` block per scenario (`And` after `When` counts as part of it). |
| `gherkin.max-steps` | Steps per scenario ≤ `gherkin.max-steps` (default 10); the background counts toward the total. |
| `gherkin.unique-scenario-names` | Scenario names are unique within a feature, and across the project when `scope: project` is configured. |
| `gherkin.scenario-outline-rows` | A Scenario Outline has at least 2 example rows, and every column is used as `<placeholder>` in its steps. |
| `gherkin.no-empty-feature` | A feature has a description and at least one scenario; no scenario is without steps. |
| `gherkin.title-case` | Feature and scenario names follow one configured style (sentence case by default) and do not end with a period. |
| `gherkin.background-size` | A background has ≤ N steps and contains only `Given` steps. |

Configuration sketch:

```yaml
gherkin:
  single-when: fail
  max-steps: fail
  max-steps-limit: 10
  banned-phrases: fail
  banned-phrase-list:
    - pattern: '(?i)\bclick(s|ed)?\b'
      reason: "describe intent, not UI mechanics"
    - pattern: '(?i)status code \d{3}'
      reason: "assert business outcome; keep HTTP details in steps"
```

## 3. Quarantine and work-in-progress governance

`@wip` and `@quarantine` work as escape hatches. Without an expiry they become permanent and hide coverage loss.

| Check id | Rule |
|---|---|
| `lifecycle.quarantine-has-issue` | `@quarantine` requires `@issue=<KEY-123>` (tracker regex from `tags`). |
| `lifecycle.quarantine-has-expiry` | `@quarantine` requires `"@until=YYYY-MM-DD"`; the check fails after the date, the same way expired suppressions do. |
| `lifecycle.quarantine-budget` | Quarantined scenarios ≤ `lifecycle.max-quarantined` (absolute or percentage). The report shows the trend. |
| `lifecycle.wip-not-on-main` | `@wip` is rejected when `CI_COMMIT_BRANCH` equals the default branch (`warn` locally). |
| `lifecycle.ignored-tests-have-reason` | `@Disabled` and `@Ignore` in Java tests require a reason and an issue key. |

Report extension: a "Quarantine" section in `report.md` listing every quarantined scenario with its issue and expiry.

## 4. Step-definition hygiene (implemented)

| Check id | Rule |
|---|---|
| `steps.no-unused` | Every step definition is matched by at least one Gherkin step. Uses the same dry-run as `steps.coverage` with a usage plugin. |
| `steps.no-near-duplicates` | Step expressions that differ only by a word or by punctuation are reported (normalized Levenshtein ≤ threshold). |
| `steps.cucumber-expressions-only` | Step annotations use Cucumber expressions instead of regex unless suppressed. This keeps parameter types consistent. |
| `steps.parameter-types-registered` | Custom `{persona}`, `{service}` and similar parameter types are registered once, in the configured glue package. |
| `steps.max-length` | A step-definition method has ≤ N statements; logic belongs in the domain or service layer. |

## 5. Code conventions (implemented)

These extend the existing ArchUnit rules and are configured, not hard-coded.

| Check id | Rule |
|---|---|
| `code.forbidden-apis` | YAML list of banned classes or methods with a reason and a replacement, for example `java.lang.Thread#sleep → Await`, `org.junit.Assert → AssertJ`, `java.util.Random → TestData`, `System.getenv → Secrets/Config`, `new Date() → Clock`. Evaluated with ArchUnit. |
| `code.naming` | `*Steps` classes only in the steps package, `*Simulation` classes only in perf, `*Client`/`*Service` classes only in domain. Suffix-to-package map in YAML. |
| `code.todo-has-issue` | `TODO` and `FIXME` comments must carry a tracker key (`TODO(PROJ-123): ...`). |
| `code.no-hardcoded-urls` | No `http(s)://` literals in Java sources outside config; URLs come from environment config. |
| `code.no-hardcoded-credentials` | No string literals assigned to fields or variables named `*password*`, `*secret*` or `*token*`; complements secret scanning. |
| `code.no-test-order-dependency` | No `@Order` or `@TestMethodOrder`, and no static state shared between scenarios (extends `static-fields-are-final`). |
| `code.assertions-library` | One assertion style only (AssertJ, plus Hamcrest inside RestAssured); no `assert` keyword, no JUnit assertions in steps. |

Configuration sketch:

```yaml
code:
  forbidden-apis: fail
  forbidden-api-list:
    - api: "java.lang.Thread#sleep"
      use: "eu.keystoneqa.core.wait.Await"
    - api: "java.lang.System#getenv"
      use: "eu.keystoneqa.core.secrets.Secrets / Config"
```

## 6. API contract coverage

| Check id | Rule |
|---|---|
| `contract.endpoint-exists` | Every `@endpoint_x` tag maps to an operation in the configured OpenAPI specs (`contract.specs`, local files or a path in a resource jar; no network). |
| `contract.coverage` | Report coverage of OpenAPI operations by `@endpoint_` tags; optionally fail below `contract.min-coverage`. |
| `contract.schemas-current` | Response schemas used for validation are derived from or match the current spec version; flags stale copies. |
| `contract.controller-matches-spec` | `@controller_x` corresponds to an OpenAPI tag, so the tag taxonomy follows the services' own grouping. |

Notes:

- The endpoint-to-operation mapping must be configurable: either a convention (`@endpoint_cloud-environments` ↔
  `/cloud-environments`) or an explicit map in YAML.
- The report gains an "API coverage" table per service: operations, covered, uncovered.

## 7. Report and feedback improvements

- **Trend:** compare with the previous report (a CI artifact or a `--compare` file) and show new, fixed and baselined
  counts per check.
- **JUnit XML / SARIF output:** show violations inline in pull and merge requests. *SARIF is implemented*
  (`target/keystoneqa-guards/report.sarif`); JUnit XML comes from Surefire.
- **Fix hints:** each check has a short "how to fix" link into the README, printed with the failure.
- **Baseline burn-down:** the number of baselined violations per check over time, so ratchet progress is visible.
- **`keystoneqa:guards` Maven goal or CLI:** run the guards without the full test phase, for pre-commit hooks.

## 8. Outside keystoneqa-guard

These belong in the build or the platform rather than in unit-test guards, but they belong in the same standard.

| Item | Where | Purpose |
|---|---|---|
| maven-enforcer rules | Consumer project POM | Require Java and Maven versions, `banDuplicatePomDependencyVersions`, `dependencyConvergence`, ban direct versions of BOM-managed libraries, `requireReleaseDeps` on release, ban `junit:junit`, `log4j`, `testng`. |
| Version alignment | Consumer project POM | Fail when a project overrides RestAssured, Playwright, Gatling or Cucumber versions managed by the BOM. |
| Secret scanning | CI template | gitleaks, GitHub or GitLab secret detection on every pull request; history scan once at onboarding. |
| CODEOWNERS | Project template | `keystoneqa-guards.yml` and the baseline require QA-lead approval, so guards are not weakened silently. |
| Guard-config change policy | CI template | An MR that adds suppressions, raises the baseline or lowers a severity gets a label and a required reviewer. |
| Flaky-test tracking | CI and reporting | Collect rerun and failure history (Allure history) and propose `@quarantine` candidates automatically. |
| Dependency updates | Renovate or Dependabot | Grouped weekly updates for the BOM; the guards and unit tests act as the safety net. |
| Project archetype | `keystoneqa-archetype` | `mvn archetype:generate` creates a compliant project (parent, guards yml, folder layout, CI file, `.env.example`), so new projects start at zero drift. |

## 9. Configurable HTTP clients for steps

`architecture.steps-do-not-call-http` covers RestAssured only (`io.restassured.RestAssured`,
`io.restassured.specification..`, `io.restassured.builder..`). Projects using other clients are not protected.

- Add `architecture.http-client-packages` (list of ArchUnit package patterns or class names), defaulting to the
  RestAssured entries, so the default behaviour does not change.
- Document ready-made entries for OkHttp (`okhttp3..`), the JDK client (`java.net.http..`), Apache HttpClient
  (`org.apache.hc..`, `org.apache.http..`), Spring `WebClient`/`RestTemplate`/`RestClient` and Feign.
- Keep response types (`io.restassured.response..`) allowed in steps, as today; allow-list per client if needed.
- Same shape could later make `UI_DRIVER_PACKAGES` configurable (for example to add Appium).

## Suggested order

Done: §1, §2, §4 and §5. Remaining:

1. **Quarantine governance (§3)**. Small effort, high value; it reuses the Gherkin parser and config loading.
2. **Configurable HTTP clients (§9)**. Small; makes the architecture guard useful beyond RestAssured.
3. **maven-enforcer and version alignment (§8)**. Configuration only, protects every consumer.
4. **OpenAPI coverage (§6)**. Depends on spec availability per service.
5. **Report trend and the Maven goal (§7)**, then the **archetype (§8)**.

## Open questions

- Where do OpenAPI specs come from: committed copies, a resource jar per service release, or a build-time download?
- Should project-wide uniqueness of scenario names be the default? (Implemented as opt-in:
  `gherkin.unique-scenario-names-scope: project`.)
- Quarantine budget: an absolute number or a percentage, and is it per service or global?
- Should `@wip` on the default branch be `fail` in CI by default, or left to each project?
- Is a separate `keystoneqa-guards-maven-plugin` worth it, or is the guard test engine enough?
