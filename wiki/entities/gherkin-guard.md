---
title: Gherkin guard
type: entity
summary: KeystoneGherkinGuard runs the eight gherkin.* checks that keep feature files declarative, readable business documentation; contributed exactly when the feature guard is.
sources:
  - docs/checks.md
  - docs/configuration.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGherkinGuard.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
updated: 2026-12-09
---

# Gherkin guard

`KeystoneGherkinGuard` is the guard group that keeps the Gherkin of the feature files readable and declarative:
features describe behaviour for the business, not UI mechanics, HTTP details or scripts. It runs eight `gherkin.*`
[checks](../concepts/check.md) on the parsed feature files: banned phrases, one `When` per scenario, scenario size,
unique scenario names, outline examples, empty features, title case and background size. In the
[guard engine](guard-engine.md) it is the group `gherkin`, shown as `keystoneQA Guard: gherkin`.

## When it runs

The guard is contributed exactly when the [feature guard](feature-guard.md) is: when `keystoneqa.guard.features-dir`
is set explicitly, or the features directory (default `src/test/resources/features`) contains at least one
`.feature` file ([code](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneGherkinGuard.java)). Each check first
calls `ProjectScan.requireFeatures()`, so an explicitly configured directory without feature files fails every check
with `No feature files in <dir>, ...`.

> [!WARNING]
> Contradiction: [docs/checks.md](../../docs/checks.md#checks-reference) says the Gherkin checks run when
> `keystoneqa.guard.features-dir` exists. `KeystoneGherkinGuard.applies()` requires the default directory to contain
> at least one `.feature` file, or the property to be set explicitly.

The checks read the parsed features below the features directory, backgrounds, `Rule`s, outlines, tables and doc
strings included. Features with a `# language:` other than English are skipped, because the checks rely on English
keywords and phrases ([docs/checks.md](../../docs/checks.md#gherkin-checks)). They need no Cucumber, glue or compiled
classes.

## Checks

Default severities and limits come from
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) and match the
[`gherkin` section of the configuration reference](../../docs/configuration.md#gherkin). All severities default to
`fail`.

| Id | Test description | Catches | Default | Key settings (default) |
|---|---|---|---|---|
| [`gherkin.banned-phrases`](../../docs/checks.md#gherkinbanned-phrases) | steps do not use banned phrases | Implementation details in feature, scenario and step texts | `fail` | `banned-phrase-list`: click, button, xpath/css, status code NNN, json path, URLs, sleep, wait for |
| [`gherkin.single-when`](../../docs/checks.md#gherkinsingle-when) | at most one When block per scenario | Scenarios with more than one `When` block (`And`/`But` after `When` belong to it) | `fail` | none |
| [`gherkin.max-steps`](../../docs/checks.md#gherkinmax-steps) | scenarios are short | Scenarios with more steps than the limit, background included | `fail` | `max-steps-limit` (`10`) |
| [`gherkin.unique-scenario-names`](../../docs/checks.md#gherkinunique-scenario-names) | scenario names are unique | Scenarios with the same name, case and whitespace ignored | `fail` | `unique-scenario-names-scope` (`feature`; or `project`) |
| [`gherkin.scenario-outline-rows`](../../docs/checks.md#gherkinscenario-outline-rows) | scenario outlines have enough examples | Outlines with too few example rows, unused `Examples` columns, `<placeholders>` without a column | `fail` | `scenario-outline-min-rows` (`2`) |
| [`gherkin.no-empty-feature`](../../docs/checks.md#gherkinno-empty-feature) | every feature has a description and scenarios | Files without `Feature:`, features without description or scenarios, scenarios without steps | `fail` | none |
| [`gherkin.title-case`](../../docs/checks.md#gherkintitle-case) | feature and scenario names follow the title style | Names not in the configured style, and names ending with a period | `fail` | `title-case-style` (`sentence`; or `title`, `any`), `title-case-exceptions` (`[]`) |
| [`gherkin.background-size`](../../docs/checks.md#gherkinbackground-size) | backgrounds are short | Backgrounds with more steps than the limit, and background steps that are not `Given` | `fail` | `background-size-limit` (`5`) |

Notes on the settings:

- `banned-phrase-list` is a list of `{ pattern, reason }`; lists replace the defaults when merged, so a project that
  adds a phrase copies the defaults it wants to keep ([merging](../../docs/configuration.md#merging-with-the-defaults)).
  The `reason` of the matching entry ends the violation message.
- `gherkin.persona-pattern` (default `the "([^"]+)" (?:is logged in|logs in)`) lives in this section but is used by
  `references.personas-are-defined` of the [reference guard](reference-guard.md), not by a Gherkin check.

## Violations

Each violation starts with the feature path and line, then the element and the reason. Examples from
[docs/checks.md](../../docs/checks.md#gherkin-checks):

```
features/checkout/pay-order.feature:6 step "When the customer clicks the pay button": 'clicks' - describe intent, not UI mechanics
features/checkout/pay-order.feature:8 Scenario 'Customer pays and cancels': more than one When block - one behaviour per scenario, split it
features/checkout/pay-order.feature:20 Scenario 'Customer pays': same name as the scenario at features/checkout/pay-order.feature:8
features/checkout/pay-order.feature:12 Scenario Outline 'Customer pays by <method>': <currency> has no Examples column
features/checkout/pay-order.feature:7 Background step "When the customer logs in": not a Given - a background only sets up context
```

The line numbers are removed from the [violation key](../concepts/violation-identity.md) used by the
[baseline](../concepts/baseline.md) and [suppressions](../concepts/suppressions.md).

## Where in the code

| What | Where |
|---|---|
| Guard group, rule table, dispatch | [`engine/KeystoneGherkinGuard.java`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneGherkinGuard.java) |
| Check logic (`GherkinChecks`) and parsed features (`GherkinFeature`) | [gherkin package](gherkin-package.md) |
| Feature parsing and `requireFeatures()` | [project scan](project-scan.md) |
| Defaults | [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) |

## See also

- [Feature guard](feature-guard.md), the other guard on feature files.
- [Drift](../concepts/drift.md), the kind of decay the guards catch.
- [Checks reference](../sources/docs-checks.md) and [configuration reference](../sources/docs-configuration.md).
- [Severity](../concepts/severity.md) and [enforcement](enforcement.md).
