---
title: Tagging UI tests
type: question
summary: How to design tags for UI (and mixed API and UI) suites, and which checks keep them honest.
sources:
  - docs/user-guide.md
  - docs/checks.md
updated: 2026-12-11
---

# Tagging UI tests

Asked when the tagging examples looked API-centric: how do the guards support UI tests?

## Answer

The library has no built-in tags ([generic tagging](../decisions/generic-tagging.md)), so UI suites are not a special
case: a project describes the questions its tags answer as groups in the
[tag taxonomy](../concepts/tag-taxonomy.md), and `features.tag-taxonomy` on the
[Feature guard](../entities/feature-guard.md) enforces them. The user guide ships a UI example
([user guide 5.6](../../docs/user-guide.md#56-example-taxonomies)):

| Group | Answers | Rule in the example |
|---|---|---|
| `journey` | Which user journey? | `@journey_*`, exactly one per feature |
| `page` | Which pages does it touch? | `@page_*`, at least one |
| `browser` | Which browsers? | `@chromium`, `@firefox`, `@webkit` |
| `viewport` | Desktop or mobile? | at most one |
| `level` | Which CI job? | `@smoke` or `@regression`, exactly one |
| `a11y` | Accessibility test? | `@accessibility` |
| `status` | Work in progress or flaky? | at most one |

Three things make UI tags more than labels:

1. **Tags linked to code.** `references.tag-targets` on the [Reference guard](../entities/reference-guard.md) checks
   that each tag still points at something real, for example that `@page_order-history` has a class
   `OrderHistoryPage` in a `..pages..` package, or that `@dataset_users` has `data/users.csv`
   ([user guide 5.8](../../docs/user-guide.md#58-linking-tags-to-code), [tag targets](../concepts/tag-targets.md)).
2. **Mixed suites.** A `layer` group (`@api`, `@ui`, `@e2e`) on every feature decides which other groups apply:
   `required-if` makes `page` mandatory for `@ui`, `allowed-if` keeps `endpoint` out of UI features and `browser` out
   of API features.
3. **Layering of UI code.** The [Architecture guard](../entities/architecture-guard.md) keeps Playwright, Selenium
   WebDriver and Selenide out of step definitions (`architecture.steps-do-not-use-ui-driver`), so page objects stay in
   the domain layer.

## Pages used

[Tag taxonomy](../concepts/tag-taxonomy.md), [tag targets](../concepts/tag-targets.md),
[generic tagging](../decisions/generic-tagging.md), [Feature guard](../entities/feature-guard.md),
[Reference guard](../entities/reference-guard.md), [Architecture guard](../entities/architecture-guard.md).

## See also

- [Run the guards before the tests](run-guards-before-tests.md)
- [Adoption](../concepts/adoption.md)
