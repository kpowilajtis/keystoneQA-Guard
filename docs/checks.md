# Checks reference

Every check of `keystoneqa-guard`: what it finds, why, what a violation looks like and how to fix it. Each check
has a severity in [`keystoneqa-guards.yml`](configuration.md#rules-keystoneqa-guardsyml) (default `fail`) and can be
baselined and suppressed by its id.

| Id | Guard | Runs when |
|---|---|---|
| [`features.tag-taxonomy`](#featurestag-taxonomy) | `KeystoneFeatureGuard` | the project has feature files |
| [`features.kebab-case-paths`](#featureskebab-case-paths) | `KeystoneFeatureGuard` | the project has feature files |
| [`steps.coverage`](#stepscoverage) | `KeystoneFeatureGuard` | the project has feature files |
| [`steps.no-unused`](#stepsno-unused) | `KeystoneFeatureGuard` | the project has feature files |
| [`steps.no-near-duplicates`](#stepsno-near-duplicates) | `KeystoneFeatureGuard` | the project has feature files |
| [`steps.cucumber-expressions-only`](#stepscucumber-expressions-only) | `KeystoneFeatureGuard` | the project has feature files |
| [`steps.parameter-types-registered`](#stepsparameter-types-registered) | `KeystoneFeatureGuard` | the project has feature files |
| [`steps.max-length`](#stepsmax-length) | `KeystoneFeatureGuard` | the project has feature files |
| [`gherkin.banned-phrases`](#gherkinbanned-phrases) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.single-when`](#gherkinsingle-when) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.max-steps`](#gherkinmax-steps) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.unique-scenario-names`](#gherkinunique-scenario-names) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.scenario-outline-rows`](#gherkinscenario-outline-rows) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.no-empty-feature`](#gherkinno-empty-feature) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.title-case`](#gherkintitle-case) | `KeystoneGherkinGuard` | the project has feature files |
| [`gherkin.background-size`](#gherkinbackground-size) | `KeystoneGherkinGuard` | the project has feature files |
| [`references.path-matches-service`](#referencespath-matches-service) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.service-is-configured`](#referencesservice-is-configured) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.personas-are-defined`](#referencespersonas-are-defined) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.resources-exist`](#referencesresources-exist) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.no-orphan-resources`](#referencesno-orphan-resources) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.environment-parity`](#referencesenvironment-parity) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.perf-sla-matches-simulation`](#referencesperf-sla-matches-simulation) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`references.tag-targets`](#referencestag-targets) | `KeystoneReferenceGuard` | the project has feature files or environment files |
| [`architecture.static-fields-are-final`](#architecturestatic-fields-are-final) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.no-standard-streams`](#architectureno-standard-streams) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.no-java-util-logging`](#architectureno-java-util-logging) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.no-thread-sleep`](#architectureno-thread-sleep) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.steps-do-not-call-http`](#architecturesteps-do-not-call-http) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.steps-do-not-use-ui-driver`](#architecturesteps-do-not-use-ui-driver) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.domain-does-not-depend-on-steps`](#architecturedomain-does-not-depend-on-steps) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`architecture.perf-does-not-depend-on-cucumber`](#architectureperf-does-not-depend-on-cucumber) | `KeystoneArchitectureGuard` | the project has compiled test classes |
| [`code.forbidden-apis`](#codeforbidden-apis) | `KeystoneCodeGuard` | the project has compiled test classes |
| [`code.naming`](#codenaming) | `KeystoneCodeGuard` | the project has compiled test classes |
| [`code.todo-has-issue`](#codetodo-has-issue) | `KeystoneCodeGuard` | the project has compiled test classes |
| [`code.no-hardcoded-urls`](#codeno-hardcoded-urls) | `KeystoneCodeGuard` | the project has compiled test classes |
| [`code.no-hardcoded-credentials`](#codeno-hardcoded-credentials) | `KeystoneCodeGuard` | the project has compiled test classes |
| [`code.no-test-order-dependency`](#codeno-test-order-dependency) | `KeystoneCodeGuard` | the project has compiled test classes |
| [`code.assertions-library`](#codeassertions-library) | `KeystoneCodeGuard` | the project has compiled test classes |

"Has feature files" means: `keystoneqa.guard.features-dir` is set, or the default `src/test/resources/features`
exists and contains at least one `.feature` file.
"Has environment files" means: `keystoneqa.guard.environments-dir` is set, or the default
`src/test/resources/environments` exists.
"Has compiled test classes" means: `keystoneqa.guard.test-classes` is set, or the default (Maven
`target/test-classes`, Gradle `build/classes/java/test`) exists.
A directory that is set explicitly but does not exist fails the checks that read it.

Every violation starts with its location (`file:line`, or the class and `(File.java:line)`). The line number is removed
from the key used by the baseline and suppressions, so editing a file above a baselined violation does not make it
new.

## Feature checks

The feature checks read the `.feature` files below `keystoneqa.guard.features-dir` as text. They need no
environment.

### `features.tag-taxonomy`

**Finds** tags that break the project's [tag taxonomy](configuration.md#tags): unknown tags, tags on the wrong line,
too few or too many tags of a group.

**Why.** Tags select what CI runs and link scenarios to tickets and reports. A misspelt `@smok`, a scenario without a
layer or with both `@smoke` and `@regression` silently changes what runs.

**Violations:**

```
features/checkout/pay-order.feature:2 Feature: unknown tag @smoke - use a tag of tags.groups in keystoneqa-guards.yml or add it there
features/checkout/pay-order.feature:2 Feature: group 'layer' (test layer) requires exactly 1 tag(s) of [@api, @ui], found 0 []
features/checkout/pay-order.feature:7 Scenario 'Customer pays': tag @api (layer) must be placed on the Feature line
features/checkout/pay-order.feature:2 Feature: tag @issue=ORDERS-1 (issue) must be placed on scenarios, not on the Feature line
features/checkout/pay-order.feature:9 Scenario 'Customer pays': group 'endpoint' (API endpoint under test) requires at least 1 (because of [@api]) tag(s) of [/@endpoint_[a-z0-9]+(-[a-z0-9]+)*/], found 0 []
```

Each violation starts with the file and line of the `Feature:` line or of the scenario / `Examples` block.
For a `Scenario Outline`, each `Examples` block is reported separately, named after the outline plus the
examples line, for example `Scenario 'Customer pays [Examples: cards]'`.

**Fix.** Correct the tags in the feature file. If the tag is legitimate, add it to a group in
`keystoneqa-guards.yml` (a reviewed change). `unknown-tags: ignore` accepts unknown tags temporarily during a
migration.

**Requires** a `keystoneqa-guards.yml` with `tags.groups`. Without the file the check fails with
`Projects with feature files must define their tag taxonomy in keystoneqa-guards.yml on the test classpath (src/test/resources)`.

### `features.kebab-case-paths`

**Finds** feature files and folders whose names are not kebab-case: lower-case letters and digits, separated by
single hyphens (`[a-z0-9]+(-[a-z0-9]+)*`, without the `.feature` extension).

**Why.** One naming style keeps feature paths predictable, sorts them consistently, and avoids problems with
case-insensitive file systems (Windows, macOS) and with tools that turn paths into URLs or report names.

**Violations:**

```
Checkout/PayOrder.feature (Checkout) is not kebab-case
Checkout/PayOrder.feature (PayOrder.feature) is not kebab-case
```

**Fix.** Rename: `Checkout/PayOrder.feature` → `checkout/pay-order.feature`. On Windows and macOS, rename in two steps
(`git mv PayOrder.feature tmp.feature && git mv tmp.feature pay-order.feature`) if only the case changes.
If the dry-run uses explicit feature paths elsewhere (runners, CI jobs), update them as well.

### `steps.coverage`

**Finds** Gherkin steps without a step definition (*undefined*) or with more than one (*ambiguous*), by running
Cucumber in dry-run mode: steps are matched, nothing is executed.

**Why.** An undefined step only fails when its scenario runs, which may be in a nightly job or never (`@wip`,
filtered tags). An ambiguous step fails in surprising places after an unrelated change. The dry-run finds both on
every build, in seconds, without an environment. A `-Dcucumber.filter.tags` of the current run is ignored for the
dry-run, so every feature is covered.

**Violations:**

```
features/checkout/pay-order.feature:6 Scenario 'Customer pays': undefined step "When the customer pays by card"
features/login/user-login.feature:5 Scenario 'Registered user logs in': ambiguous step "Given a registered user" - <Cucumber's explanation, one line>
```

If Cucumber fails for another reason (for example a Gherkin syntax error), the check reports
`Cucumber dry-run failed with exit status N (no undefined or ambiguous step reported) - see the console`.

**Fix.** Implement the missing step, fix the wording of the step, or make the two competing expressions
distinct. The console shows Cucumber's snippet for undefined steps.

**Requires:**

- `cucumber.glue` in `junit-platform.properties`, otherwise:
  `Declare the glue packages as cucumber.glue in src/test/resources/junit-platform.properties`.
- `io.cucumber:cucumber-java` 7.x on the test classpath, otherwise:
  `The step definition checks run Cucumber, which is not on the test classpath: add the test dependency io.cucumber:cucumber-java (7.x)`.
- Features reachable through `keystoneqa.guard.features` (default `classpath:features`).

### `steps.no-unused`

**Finds** step definitions of the project that no Gherkin step uses. It shares the dry-run of `steps.coverage`, so it
has the same requirements. Step definitions from libraries on the classpath (outside
`keystoneqa.guard.test-classes`) are not reported.

**Why.** Unused steps are dead code that still has to be maintained, and they invite near-duplicates when someone
writes a feature and picks the wrong one.

**Violation:**

```
com.example.steps.CheckoutSteps.theCustomerCancelsTheOrder() "the customer cancels the order" is not used by any feature - delete it or write the scenario that needs it
```

**Fix.** Delete the step, or write the scenario that needs it. A step kept for a feature in another repository is a
case for a [suppression](configuration.md#suppressions) with an issue.

### `steps.no-near-duplicates`

**Finds** pairs of step expressions that differ by only a few characters: the normalised Levenshtein distance
(lower case; punctuation and other characters that are neither letters, digits nor `{`/`}` replaced by spaces;
whitespace collapsed and trimmed, so a trailing period does not count) is at most
`steps.near-duplicate-threshold` (default `0.1`, i.e. one character in ten).

**Why.** `a registered user` and `a registered users` are one step written twice. Feature authors pick either, and
the two implementations drift apart.

**Violation:**

```
com.example.steps.LoginSteps.aRegisteredUser() (LoginSteps.java:12) "a registered user" and com.example.steps.UserSteps.registeredUsers() (UserSteps.java:20) "a registered users" are near duplicates - keep one, with a parameter if needed
```

**Fix.** Keep one expression; use a Cucumber expression with optional text or alternatives
(`a registered user(s)`, `a/the registered user`) or a parameter.

### `steps.cucumber-expressions-only`

**Finds** step annotations whose expression is a regular expression (starts with `^` or ends with `$`).

**Why.** Cucumber expressions are readable and use the shared [parameter types](#stepsparameter-types-registered);
regular expressions duplicate the conversions and capture groups in every step.

**Violation:**

```
com.example.steps.OrderSteps.theOrderIsPaid(int) (OrderSteps.java:31) @Then("^the order (\d+) is paid$") is a regular expression - use a Cucumber expression with parameter types
```

**Fix.** `@Then("the order {int} is paid")`. Custom formats become a `@ParameterType`.

### `steps.parameter-types-registered`

**Finds** `@ParameterType` methods outside the parameter types package, and parameter types registered more than
once (by name, or by method name when the annotation has none).

**Why.** One place for conversions: every step parses `{amount}` or `{date}` the same way, and a second registration
fails Cucumber at start-up anyway.

**Violation:**

```
com.example.steps.OrderSteps.amount(java.lang.String) (OrderSteps.java:40) registers {amount} outside the parameter types package '..parameters..'
com.example.parameters.Types.amount(java.lang.String) (Types.java:12) registers {amount} again - already registered by com.example.parameters.Money.amount(java.lang.String)
```

**Fix.** Move the method to the package of `steps.parameter-types-package` (default: `architecture.packages.steps`)
and keep one registration per name.

### `steps.max-length`

**Finds** step definition methods with more than `steps.max-statements` (default `10`) statements. Statements are
counted in the test sources (`keystoneqa.guard.test-sources`): every `;` plus every `if`, `for`, `while`, `do`,
`switch` and `try`.

**Why.** A step expresses intent and delegates. Logic in steps is duplicated between steps and cannot be reused by
JUnit or performance tests.

**Violation:**

```
com.example.steps.OrderSteps.theCustomerPays() (OrderSteps.java:52) has more than 10 statements - move the logic to the domain layer and keep the step a one-liner
```

**Fix.** Move the logic into an API client, page object or service of the domain package.

## Gherkin checks

The Gherkin checks keep features declarative business documentation. They read the parsed feature files below
`keystoneqa.guard.features-dir` (backgrounds, `Rule`s, outlines, tables and doc strings included). Features with a
`# language:` other than English are skipped, because the checks rely on the English keywords and phrases. Limits and
lists are configured in the [`gherkin`](configuration.md#gherkin) section.

### `gherkin.banned-phrases`

**Finds** implementation details in feature, scenario and step texts: the patterns of `gherkin.banned-phrase-list`.
The defaults ban `click`, `button`, `xpath`/`css`, `status code NNN`, `json path`, URLs, `sleep` and `wait for`.

**Why.** Features describe behaviour for the business. UI mechanics, locators and HTTP details make them brittle and
unreadable, and belong in step definitions and page objects.

**Violations:**

```
features/checkout/pay-order.feature:6 step "When the customer clicks the pay button": 'clicks' - describe intent, not UI mechanics
features/orders/order-status.feature:9 step "Then the response has status code 200": 'status code 200' - assert the business outcome; keep HTTP details in the steps
```

**Fix.** Describe intent: `When the customer pays the order`, `Then the order is accepted`. Project-specific
phrases are added by replacing the list (lists replace the defaults, so copy the defaults you want to keep).

### `gherkin.single-when`

**Finds** scenarios with more than one `When` block. `And`/`But` after `When` belong to the same block.

**Why.** One scenario, one behaviour. `Given … When … Then … When … Then` tests two behaviours, and the second is not
reported separately when the first fails.

**Violation:**

```
features/checkout/pay-order.feature:8 Scenario 'Customer pays and cancels': more than one When block - one behaviour per scenario, split it
```

**Fix.** Split into two scenarios; the outcome of the first becomes a `Given` of the second.

### `gherkin.max-steps`

**Finds** scenarios with more than `gherkin.max-steps-limit` (default `10`) steps, background steps included.

**Why.** Long scenarios are scripts, not specifications: hard to read, slow, and fragile.

**Violation:**

```
features/checkout/pay-order.feature:8 Scenario 'Customer pays': more than 10 steps (background included) - move set-up into fewer, higher-level steps
```

**Fix.** Merge set-up steps into one higher-level step (`Given a customer with a paid order`), or split the scenario.

### `gherkin.unique-scenario-names`

**Finds** scenarios with the same name (case and whitespace ignored), within a feature or, with
`gherkin.unique-scenario-names-scope: project`, across all features.

**Why.** Reports, history and test management tools identify scenarios by name; duplicates merge their results.

**Violation:**

```
features/checkout/pay-order.feature:20 Scenario 'Customer pays': same name as the scenario at features/checkout/pay-order.feature:8
```

**Fix.** Name what differs: `Customer pays by card`, `Customer pays by bank transfer`.

### `gherkin.scenario-outline-rows`

**Finds** scenario outlines with fewer than `gherkin.scenario-outline-min-rows` (default `2`) example rows,
`Examples` columns that no step uses, and `<placeholders>` without a column.

**Why.** An outline with one row is a scenario with extra syntax. Unused columns and missing placeholders are
mistakes that Cucumber does not report.

**Violations:**

```
features/checkout/pay-order.feature:12 Scenario Outline 'Customer pays by <method>': fewer than 2 example rows - write a plain Scenario or add the missing cases
features/checkout/pay-order.feature:16 Examples of 'Customer pays by <method>': column 'amount' is not used by the outline
features/checkout/pay-order.feature:12 Scenario Outline 'Customer pays by <method>': <currency> has no Examples column
```

**Fix.** Write a plain scenario, add the missing cases, or align the columns with the placeholders.

### `gherkin.no-empty-feature`

**Finds** feature files without a `Feature:` line, features without a description or without scenarios, and
scenarios without steps.

**Why.** The description says who needs the feature and why; it is what makes a feature file documentation. Empty
features and scenarios pass silently.

**Violations:**

```
features/checkout/pay-order.feature:2 Feature 'Pay order': no description - say who needs it and why (As a ..., I want ..., so that ...)
features/checkout/refund.feature:1 Feature 'Refund': no scenarios
```

**Fix.** Add a description below the `Feature:` line, write the scenarios, or delete the file.

### `gherkin.title-case`

**Finds** feature and scenario names that do not follow `gherkin.title-case-style`, and names ending with a period.

| Style | Rule |
|---|---|
| `sentence` (default) | First word capitalised; other words lower case, except acronyms, words after `:` or `-`, quoted text and `gherkin.title-case-exceptions`. |
| `title` | Every major word capitalised (`a`, `and`, `of`, `the`, ... may stay lower case). |
| `any` | Only the trailing period is checked. |

**Why.** Consistent names read well in reports and make duplicates easy to spot.

**Violations:**

```
features/checkout/pay-order.feature:2 Feature 'pay order': must start with a capital letter
features/checkout/pay-order.feature:8 Scenario 'Customer Pays By Card': 'Pays' is capitalised - use sentence case, or list the word in gherkin.title-case-exceptions
features/checkout/pay-order.feature:14 Scenario 'Customer pays.': ends with a period - names are titles, not sentences
```

**Fix.** Rename, or list proper nouns (`GitHub`, `OAuth`) in `gherkin.title-case-exceptions`.

### `gherkin.background-size`

**Finds** backgrounds with more than `gherkin.background-size-limit` (default `5`) steps, and background steps that
are not `Given` (after `And`/`But` resolution).

**Why.** Every scenario of the feature pays for the background. Actions and assertions in a background hide what a
scenario actually tests.

**Violations:**

```
features/checkout/pay-order.feature:4 Background: more than 5 steps - every scenario pays for them; move specifics into the scenarios
features/checkout/pay-order.feature:7 Background step "When the customer logs in": not a Given - a background only sets up context
```

**Fix.** Keep only shared context in the background (`Given a registered customer`); move the rest into the
scenarios or into a higher-level `Given`.
## Reference checks

The reference checks find references that point nowhere: service tags, personas, resources, environment keys and
performance SLAs. They read the parsed features, the test sources (`keystoneqa.guard.test-sources`), the test
resources (`keystoneqa.guard.test-resources`) and the environment files: every `<environment>.properties`,
`<environment>.yml` or `<environment>.yaml` in `keystoneqa.guard.environments-dir` (default
`src/test/resources/environments`). YAML files are flattened to dot-separated keys (`service: {checkout: {base-url:
x}}` is `service.checkout.base-url`), so both formats are checked the same way. Conventions (tag prefix, key
templates, folders) are configured in the [`references`](configuration.md#references) section. A check whose input
does not exist (no service tags, no environment files, no simulations) passes. Without environment files,
`perf-sla-matches-simulation` has nothing to compare and passes, so SLAs kept elsewhere (Maven profiles, system
properties) are not verified. The checks that depend on a naming
convention of your project, `path-matches-service` and `tag-targets`, are inactive until you configure it.

### `references.path-matches-service`

**Finds** features in a service folder without the service tag of that folder (on the feature or on every
scenario), and service tags that contradict the folder.

**Opt-in.** Inactive until `references.service-path-pattern` describes where the service folder is: a Java regex
matched against the whole feature path below the features directory, group 1 capturing the folder. Features whose
path does not match are skipped.

| Layout | `service-path-pattern` |
|---|---|
| `features/<service>/...` | `'([^/]+)/.+'` |
| `features/api/<service>/...` (UI features elsewhere) | `'api/([^/]+)/.+'` |
| `features/<team>/<service>/...` | `'[^/]+/([^/]+)/.+'` |

The folder and the name after `references.service-tag-prefix` (default `@service_`) are compared ignoring case and
separators, so `user-roles/` matches `@service_user-roles`, `@service_user_roles` and `@service_userRoles`.

**Why.** The folder and the tag both say which service a feature tests; CI selects by tag, people navigate by folder.
When they disagree, scenarios run in the wrong job or not at all.

**Violations:**

```
features/catalogue/browse.feature:2 Feature 'Browse': lives in catalogue/ but is not tagged @service_catalogue
features/catalogue/browse.feature:2 Feature 'Browse': tagged @service_checkout but lives in catalogue/ - move the file or fix the tag
```

**Fix.** Add or correct the tag, or move the feature to its service's folder. Remember to add service tags to the
[tag taxonomy](configuration.md#tags), for example `service: { pattern: '@service_[a-z0-9_]+', applies-to: feature }`.
If your project does not organise features by service, leave `service-path-pattern` unset.

### `references.service-is-configured`

**Finds** service tags whose service has no base URL (`references.service-url-key`, default
`service.{service}.base-url`) in an environment file, and, when `references.service-registry` names an enum, services
that are not a constant of it (compared lower case, `_` as `-`).

**Why.** A scenario tagged for a service that an environment does not configure fails only when it runs there.

**Violations:**

```
features/checkout/pay-order.feature:2 @service_checkout: service.checkout.base-url missing in environments/uat.properties
features/checkout/pay-order.feature:2 @service_checkout: not a service of com.example.config.Service
```

**Fix.** Add the key to every environment file, correct the tag, or add the service to the registry enum.

### `references.personas-are-defined`

**Finds** personas named in steps (`gherkin.persona-pattern`, default `the "<persona>" is logged in` /
`logs in`) that miss one of `references.persona-keys` (default `persona.{persona}.username`, `{persona}` in kebab
case) in an environment file. Add the other keys your login needs, for example `persona.{persona}.realm` or
`persona.{persona}.tenant`.

**Why.** A persona without credentials in an environment fails at login, after the set-up has already run.

**Violation:**

```
features/catalogue/publish.feature:7 persona "data provider admin": persona.data-provider-admin.username missing in environments/uat.properties
```

**Fix.** Add the keys to every environment file (secrets themselves come from the secret store), or fix the name.

### `references.resources-exist`

**Finds** references to payloads, schemas and data files that do not exist. References are found with
`references.reference-patterns` (default: `payloads/`, `schemas/` or `data/` paths ending in `.json`, `.xml`, `.csv`,
`.yaml`/`.yml`, `.txt` or `.graphql`) in steps, tables, doc strings, examples and Java string literals, and resolved
against the test resources and the features directory.

**Why.** A typo in a payload path fails only when the scenario runs, often in a nightly job.

**Violations:**

```
features/checkout/pay-order.feature:9 "payloads/checkout/order.jsn" does not exist
com/example/steps/RefundSteps.java:14 "schemas/refund.json" does not exist
```

**Fix.** Correct the path or add the file.

### `references.no-orphan-resources`

**Finds** files in `references.orphan-dirs` (default `payloads`, `schemas`, `data` below the test resources) that no
feature or Java source references, using the same patterns as `references.resources-exist`.

**Why.** Orphaned payloads are maintained for nothing and mislead people looking for an example.

**Violation:**

```
payloads/checkout/refund.json is not referenced by any feature or Java source - delete it
```

**Fix.** Delete the file. A file loaded with a computed path cannot be found by the patterns; reference it literally,
or suppress the violation.

### `references.environment-parity`

**Finds** keys that are defined in one environment file but missing in another, and values pointing to `localhost`
or `127.0.0.1` outside `references.local-environments` (default `local`).

**Why.** A key added for one environment breaks the suite in the others; a local URL in a shared environment makes
it test the wrong system.

**Violations:**

```
environments/uat.properties: service.checkout.timeout is missing (defined in another environment)
environments/qa.properties: service.checkout.base-url points to localhost - only [local] may
```

**Fix.** Add the key to every environment file (with the environment's value), or remove it everywhere. Files are
compared by their flattened keys, so a project may mix `.properties` and `.yml` files.

### `references.perf-sla-matches-simulation`

**Finds** performance simulations without SLA keys in an environment file, and SLA keys of simulations that do not
exist. A simulation is a top-level, non-abstract class in `architecture.packages.perf` whose name ends with
`references.perf-simulation-suffix` (default `Simulation`) or that extends one of
`references.perf-simulation-base-classes` (default Gatling's `io.gatling.javaapi.core.Simulation`; add the base class
of your JMeter DSL, k6 or other load tests). Its SLA keys start with `references.perf-sla-prefix` (default
`perf.{simulation}.sla.`, `{simulation}` being the kebab-case class name without the suffix).

**Why.** A load test without assertions always passes; SLA keys of a renamed simulation silently stop applying.

**Violations:**

```
Class <com.example.perf.CheckoutLoadSimulation> (CheckoutLoadSimulation.java:0): no perf.checkout-load.sla.* keys in environments/uat.properties - a load test needs assertions
environments/qa.properties: perf.search-load.sla.p95 belongs to no simulation in ..perf.. - rename or delete it
```

Without environment files the check passes: SLAs kept elsewhere (Maven profiles, system properties) are not verified.

**Fix.** Add the SLA keys (for example `perf.checkout-load.sla.p95-ms=800`) to every environment file, or rename or
delete the orphaned keys.

### `references.tag-targets`

**Finds** tags that name something that does not exist: a page tag without its page object, a dataset tag without its
data file. You declare the tag families in `references.tag-target-list`; each entry has a `tag` regex whose group 1
captures the name, and either a `class-name` (optionally `in-package`) or a `resource` template. In the templates,
`{name}` is the captured name and `{Name}` the same name in PascalCase (`onboarding-request` becomes
`OnboardingRequest`). Classes are matched by simple name in the compiled test classes; resources are resolved against
the test resources and the features directory. Each distinct tag is reported once, at its first occurrence. A tag is
checked against the first entry whose `tag` matches. Inactive while the list is empty (the default).

```yaml
references:
  tag-target-list:
    - { tag: '@page_([a-z0-9-]+)', class-name: '{Name}Page', in-package: '..pages..' }
    - { tag: '@component_([a-z0-9-]+)', class-name: '{Name}Component' }
    - { tag: '@dataset_([a-z0-9-]+)', resource: 'data/{name}.csv' }
```

**Why.** Tags are the index of the suite: people and CI select by `@page_checkout`. When the page object is renamed or
deleted, the tag keeps promising coverage that no longer exists.

**Violations:**

```
features/ui/welcome.feature:4 @page_welcome: no class WelcomePage in ..pages..
features/ui/import.feature:7 @dataset_orders: no resource data/orders.csv
```

**Fix.** Correct the tag, or add or rename the class or file. If the family follows another naming scheme, adjust its
template.

## Architecture checks

The architecture checks analyse the compiled test code in `keystoneqa.guard.test-classes` with
[ArchUnit](https://www.archunit.org). Each violation is one line of ArchUnit's report, ending with the source
location, for example `in (CheckoutSteps.java:9)`. The line number is removed from the key used by the baseline and
suppressions.

Package-based rules use the patterns of [`architecture.packages`](configuration.md#architecture). A pattern that
matches no class makes the rule pass.

### `architecture.static-fields-are-final`

**Finds** `static` fields that are not `final`.

**Why.** Static mutable state is shared by every scenario in the JVM. With parallel execution, scenarios overwrite
each other's data; even sequentially, state leaks from one scenario into the next and makes results depend on order.
*Because:* "static mutable state leaks between parallel scenarios - use scenario-scoped objects".

**Fix.** Keep scenario state in instance fields of step classes or in a scenario-scoped context object injected by
the DI container (for example `cucumber-picocontainer` or `cucumber-spring`). Constants become `static final`.
A `static final` field may still hold a mutable object; keep such objects immutable or thread-safe.

### `architecture.no-standard-streams`

**Finds** uses of `System.out` and `System.err` (including `printStackTrace()`).

**Why.** Parallel output interleaves and is lost in CI reports; it cannot be filtered by level.
*Because:* "use SLF4J".

**Fix.** Log through SLF4J: `private static final Logger LOG = LoggerFactory.getLogger(OrderSteps.class);`. Attach
evidence to the report with `scenario.attach(...)` or `scenario.log(...)` in Cucumber.

### `architecture.no-java-util-logging`

**Finds** uses of `java.util.logging`.

**Why.** All test output goes through SLF4J, so one logging configuration controls levels and formats for every
library.

**Fix.** Use the SLF4J API. To route third-party JUL output to SLF4J, use `jul-to-slf4j` in the logging setup.

### `architecture.no-thread-sleep`

**Finds** calls to `Thread.sleep(long)`.

**Why.** Fixed sleeps are either too short (flaky) or too long (slow), usually both, depending on the environment.
*Because:* "wait for a condition (Awaitility, the UI driver's auto-waiting or explicit waits) instead of fixed sleeps".

**Violation:**

```
Method <com.example.steps.CheckoutSteps.aRegisteredUser()> calls method <java.lang.Thread.sleep(long)> in (CheckoutSteps.java:9)
```

**Fix.** Wait for the condition instead of a time:

```java
await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofSeconds(1))
        .until(() -> ordersClient.status(orderId), is("PAID"));
```

For UI tests, rely on the driver's waiting: Playwright's auto-waiting assertions (`assertThat(locator).isVisible()`),
Selenide conditions (`$(".total").shouldBe(visible)`) or Selenium's `WebDriverWait`.

### `architecture.steps-do-not-call-http`

**Finds** classes in the steps package that use RestAssured directly: `io.restassured.RestAssured`, or any class in
`io.restassured.specification..` or `io.restassured.builder..`.

**Why.** Step definitions express intent ("the customer pays the order"). Building requests in steps duplicates
URLs, headers and authentication across step classes and makes API changes expensive.
*Because:* "HTTP calls belong to domain API clients - steps only express intent".

**Fix.** Move the request into an API client in the domain package and call it from the step:

```java
// domain/api/OrdersClient.java
public Response pay(String orderId, PaymentMethod method) {
    return given(spec).body(method).post("/orders/{id}/payment", orderId);
}

// steps/PaymentSteps.java
@When("the customer pays by card")
public void theCustomerPaysByCard() {
    context.response = ordersClient.pay(context.orderId, PaymentMethod.CARD);
}
```

Response assertions on `io.restassured.response.Response` remain allowed in steps. Other HTTP clients (OkHttp, the JDK
`HttpClient`, Spring `WebClient`) are not covered yet; a configurable client list is
[planned](../PLANS.md#9-configurable-http-clients-for-steps).

### `architecture.steps-do-not-use-ui-driver`

**Finds** classes in the steps package that depend on a UI driver: Playwright (`com.microsoft.playwright..`),
Selenium WebDriver (`org.openqa.selenium..`) or Selenide (`com.codeborne.selenide..`).

**Why.** Locators and UI interactions in steps are duplicated and break with every UI change.
*Because:* "locators, UI interactions and UI assertions belong to page objects".

**Violation:**

```
Method <com.example.steps.CheckoutSteps.thePaymentPageIsOpen()> calls method <com.codeborne.selenide.Selenide.open(java.lang.String)> in (CheckoutSteps.java:14)
```

**Fix.** Put locators, interactions and UI assertions (including Selenide `Condition`s and Playwright
`assertThat(locator)`) in page objects in the domain package; steps call page object methods. The rule only looks at
the steps package, so page objects may use any of the drivers.

### `architecture.domain-does-not-depend-on-steps`

**Finds** classes in the domain package that depend on the steps package or on Cucumber (`io.cucumber..`).

**Why.** The domain layer (API clients, page objects, models) should be reusable outside Cucumber, for example by
JUnit tests, data setup or performance tests.
*Because:* "the domain layer is reusable outside Cucumber".

**Fix.** Invert the dependency: pass the data the domain needs as parameters, and keep Cucumber types (`DataTable`,
`Scenario`) in the steps.

### `architecture.perf-does-not-depend-on-cucumber`

**Finds** classes in the perf package that depend on the steps package or on Cucumber (`io.cucumber..`).

**Why.** Performance tests reuse the domain layer, not the acceptance tests. Depending on steps pulls in Cucumber
state and hooks that do not exist in a load test.

**Fix.** Use API clients and models from the domain package.

## Code checks

The code checks enforce conventions of the test code. `code.forbidden-apis`, `code.naming`,
`code.no-test-order-dependency` and `code.assertions-library` analyse the compiled test classes, like the
architecture checks; `code.todo-has-issue`, `code.no-hardcoded-urls` and `code.no-hardcoded-credentials` read the test
sources in `keystoneqa.guard.test-sources` (default `src/test/java`), comments and string literals included.
Settings are in the [`code`](configuration.md#code) section.

### `code.forbidden-apis`

**Finds** uses of the APIs in `code.forbidden-api-list`: a class (`java.util.Date`), a method
(`java.lang.System#getenv`), a constructor (`java.util.Date#new`) or a package (`org.junit..`). Each entry names its
replacement (`use`), optionally a `reason`, and packages where it is allowed (`allowed-in`). Defaults:
`System#getenv` (allowed in `..config..`) and `new Date()`.

**Why.** Every project bans a few APIs for good reasons; this keeps the reasons next to the rule instead of in a wiki.

**Violation:**

```
Method <com.example.steps.OrderSteps.today()> calls constructor <java.util.Date.<init>()> in (OrderSteps.java:18) - use java.time (Instant, LocalDate) with an injectable Clock
```

**Fix.** Use the named replacement.

### `code.naming`

**Finds** classes whose name ends with a configured suffix but that live outside the configured package
(`code.naming-rules`: suffix → ArchUnit package pattern, or one of the layers `steps`, `domain`, `perf` of
`architecture.packages`). Defaults: `*Steps` in steps, `*Simulation` in perf, `*Client` and `*Service` in domain.

**Why.** The layer rules of the architecture checks only work when classes are in their layer.

**Violation:**

```
Class <com.example.api.OrderSteps> is named *Steps but does not reside in a package matching '..steps..' in (OrderSteps.java:0) - move or rename it (code.naming-rules)
```

**Fix.** Move or rename the class. Remove a default rule with `code.naming-rules: { Service: null }`.

### `code.todo-has-issue`

**Finds** `TODO` and `FIXME` comments without an issue key (`code.issue-pattern`, default `[A-Z][A-Z0-9]+-\d+`) on
the same comment line.

**Why.** A TODO without an issue is never done; with an issue it is planned and searchable.

**Violation:**

```
com/example/steps/CheckoutSteps.java:11 TODO without an issue key: "TODO poll the user service instead"
```

**Fix.** Create the issue and reference it: `// TODO ORDERS-123 poll the user service instead`, or do it now.

### `code.no-hardcoded-urls`

**Finds** string literals containing `http://` or `https://` URLs, except URLs matching `code.allowed-urls` (defaults:
W3C and JSON Schema identifiers) and sources in `code.urls-allowed-in` (default `..config..`).

**Why.** URLs come from the environment configuration, so the same test runs against every environment.

**Violation:**

```
com/example/domain/OrdersClient.java:14 URL literal "https://orders.qa.example.eu/api" - read it from the environment configuration
```

**Fix.** Read the base URL from the environment properties (`service.<service>.base-url`).

### `code.no-hardcoded-credentials`

**Finds** string literals assigned to fields, variables or annotation attributes whose name matches
`code.credential-name-pattern` (default: contains `password`, `passwd`, `secret` or `token`, but does not end with
`key`, `name`, `property`, `header`, `path`, `url`, ...). The value is never printed.

**Why.** Credentials in source code end up in the repository history and in build logs.

**Violation:**

```
com/example/steps/LoginSteps.java:12 'ADMIN_PASSWORD' is assigned a string literal - read credentials from the environment or a secret store
```

**Fix.** Read the credential from the environment or the secret store. Rotate a credential that was committed.

### `code.no-test-order-dependency`

**Finds** `@TestMethodOrder`, `@Order` and JUnit 4 `@FixMethodOrder`, and `static final` fields holding mutable state:
mutable collections, atomics, `StringBuilder`, arrays, or collection interfaces initialised with a mutable
implementation.

**Why.** Tests and scenarios run in any order and in parallel. Ordered tests and shared mutable state make results
depend on the order. This complements [`architecture.static-fields-are-final`](#architecturestatic-fields-are-final),
which a `static final` mutable collection passes.

**Violations:**

```
Class <com.example.OrderTest> is annotated with @TestMethodOrder in (OrderTest.java:0) - tests must not depend on their order
Field <com.example.steps.Cache.ORDERS> is static mutable state in (Cache.java:0) - it leaks between tests; use scenario-scoped or immutable values
```

**Fix.** Make each test set up its own data; keep shared constants immutable (`List.of(...)`).

### `code.assertions-library`

**Finds** the `assert` keyword, calls to `code.banned-assertions` anywhere, and calls to
`code.banned-assertions-in-steps` in the steps package. By default the project's library is AssertJ: JUnit 4 / JUnit
3 / TestNG asserts and Hamcrest's `MatcherAssert.assertThat` are banned everywhere, JUnit Jupiter `Assertions` in step
definitions. Hamcrest matchers inside RestAssured stay allowed; JUnit `Assertions` stay allowed in JUnit tests outside
the steps.

**Why.** One assertion library gives one style of failure message. The `assert` keyword is skipped unless the JVM
runs with `-ea`.

**Another library.** A project that standardises on, for example, Google Truth or plain JUnit Jupiter names it and
lists what is banned instead:

```yaml
code:
  assertion-library: "Truth (Truth.assertThat)"
  banned-assertions: [org.junit.Assert, org.assertj.., org.hamcrest.MatcherAssert]
  banned-assertions-in-steps: [org.junit.jupiter.api.Assertions]
```

**Violation:**

```
Method <com.example.steps.OrderSteps.theOrderIsPaid()> calls method <org.junit.jupiter.api.Assertions.assertEquals(java.lang.Object, java.lang.Object)> in (OrderSteps.java:44) - use AssertJ (Assertions.assertThat)
```

**Fix.** `assertThat(order.status()).isEqualTo(PAID);` with `org.assertj.core.api.Assertions` (or your
`assertion-library`).

## Problems that fail any check

Besides the violations of the check itself, every check with severity `fail` also fails on:

| Problem | Message section |
|---|---|
| Baseline entries of the check that no longer occur | `N baseline entr(ies) no longer occur - remove them from keystoneqa-guards-baseline.yml (or rerun with -Dkeystoneqa.guard.baseline.update=true)` |
| Expired suppressions of the check | `N suppression(s) expired - fix the violation, or renew the suppression with a new until date` |
| Suppressions of the check that match nothing | `N suppression(s) match nothing - remove them from keystoneqa-guards.yml` |

See the [user guide](user-guide.md#8-dealing-with-violations).
