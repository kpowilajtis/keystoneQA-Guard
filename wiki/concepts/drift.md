---
title: Drift
type: concept
summary: The slow decay of a test suite's conventions - tags, names, steps, layering, references - that reviews miss and the guards turn into failing checks.
sources:
  - docs/user-guide.md
  - PLANS.md
  - README.md
  - src/main/java/eu/keystoneqa/guard/config/GuardConfig.java
updated: 2026-12-11
---

# Drift

*Drift* is the word keystoneqa-guard uses for the way a long-lived test suite slowly departs from its own conventions.
The user guide opens with it: "Test suites drift. Tags multiply and stop meaning anything, feature files are renamed
in five different styles, steps are copied, `Thread.sleep` creeps in, step definitions start building HTTP requests.
Reviews do not catch this reliably." The library turns the conventions into [checks](check.md) that run with every
`mvn test` and fail the build when the suite drifts ([user guide §1](../../docs/user-guide.md#1-concepts)).

## Definition

Drift is any change that individually looks harmless but makes the suite less consistent: a new tag nobody else uses,
a file named in another style, a step definition that duplicates another, a class in the wrong package. The roadmap
states the aim of every guard the same way: "stop the drift that slowly builds up in long-lived test projects
(naming, structure, configuration and test quality) before it reaches `main`"
([PLANS.md](../../PLANS.md)).

## How the project uses it

Each guard catches one family of drift:

| Kind of drift | Examples | Caught by |
|---|---|---|
| Tags | unknown tags, missing or conflicting group tags, tags in the wrong place | `features.tag-taxonomy` ([tag taxonomy](tag-taxonomy.md), [feature guard](../entities/feature-guard.md)) |
| Names and paths | feature paths not in kebab-case, scenario names in mixed styles | `features.kebab-case-paths`, `gherkin.title-case` |
| Steps | undefined, ambiguous, unused or near-duplicate steps, regex expressions, long step methods | `steps.*` ([feature guard](../entities/feature-guard.md)) |
| Gherkin style | UI mechanics or HTTP details in steps, several `When` blocks, long scenarios | `gherkin.*` ([Gherkin guard](../entities/gherkin-guard.md)) |
| Cross-references | artefacts "that individually look fine but no longer fit together": service tags vs folders and environments, personas, payload files, environment keys, SLAs, tags vs page objects | `references.*` ([reference guard](../entities/reference-guard.md), [tag targets](tag-targets.md)) |
| Layering and design | `Thread.sleep`, `System.out`, mutable statics, step definitions that call HTTP or a UI driver (Playwright, Selenium, Selenide) | `architecture.*` ([architecture guard](../entities/architecture-guard.md)) |
| Code conventions | banned APIs, misplaced classes, TODOs without ticket, hard-coded URLs and credentials, ordered tests, mixed assertion libraries | `code.*` ([code guard](../entities/code-guard.md)) |

The cross-reference family is, in the roadmap's words, "the hardest to notice in review"
([PLANS.md §1](../../PLANS.md#1-cross-reference-consistency-implemented)).

Two further places apply the idea to the guards themselves:

- **The rules file.** `GuardConfig` reads `keystoneqa-guards.yml` strictly "because the file is itself a guard against
  drift": a misspelt key would otherwise silently weaken a check ([guard config](../entities/guard-config.md)).
- **The baseline.** Existing drift can be accepted, but only as a [ratchet](baseline.md): new drift fails, fixed
  drift must leave the baseline ([ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)).

## Examples

A tag nobody declared, as reported by `features.tag-taxonomy`
([user guide §7](../../docs/user-guide.md#7-reading-a-failure)):

```
features/Checkout/PayOrder.feature:2 Feature: unknown tag @smoke - use a tag of tags.groups in keystoneqa-guards.yml or add it there
```

The same feature path also drifts from the kebab-case convention (`Checkout/PayOrder.feature`).

## See also

- [Check](check.md)
- [Tag taxonomy](tag-taxonomy.md)
- [Adoption](adoption.md)
- [Roadmap](roadmap.md)
