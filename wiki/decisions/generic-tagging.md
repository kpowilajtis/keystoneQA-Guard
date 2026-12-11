---
title: Generic tagging
type: decision
summary: The library ships no tag taxonomy and no built-in tag; every tag group, tag family and tag target is declared by the project, and the documented taxonomies are examples only.
sources:
  - docs/user-guide.md
  - docs/configuration.md
  - README.md
  - CHANGELOG.md
  - PLANS.md
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - src/main/java/eu/keystoneqa/guard/config/GuardConfig.java
updated: 2026-12-09
---

# Generic tagging

## Context

Tags "select what runs, link scenarios to tickets and feed reports. They are only useful if everyone uses the same
ones in the same way" ([user guide §5](../../docs/user-guide.md#5-designing-a-tag-taxonomy)). Which tags make sense
depends on the suite: the guide shows different taxonomies for API-only, UI and mixed suites, and names further
dimensions teams tag by (owner team, risk, data needs, test type, release)
([§5.6](../../docs/user-guide.md#56-example-taxonomies)).

## Decision

keystoneqa-guard enforces a taxonomy but does not define one.

- The defaults contain no tag group; the only tag setting is `tags.unknown-tags: fail`
  ([`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml)). `GuardConfig` documents
  the `tags` section as "project-specific, no defaults besides unknown-tags".
- The [CHANGELOG](../../CHANGELOG.md) records: "Documentation: example taxonomies for API, UI and mixed suites; no tag
  is built in", and "Project-specific conventions are opt-in" - `references.path-matches-service` is inactive until
  `references.service-path-pattern` is set, and `references.tag-target-list` is empty by default.
- The guide presents its taxonomies as starting points: "Rename, drop or add groups to match how your team selects,
  reports and owns tests." The [README](../../README.md) says of all conventions: "The defaults are a starting point,
  not a requirement."

The mechanism is generic instead: groups with placement (`applies-to`), cardinality (`min`/`max`), conditions
(`required-if`/`allowed-if`) and patterns ([tag taxonomy](../concepts/tag-taxonomy.md)), and tag families linked to
code or resources ([tag targets](../concepts/tag-targets.md)).

## Consequences

- A project with feature files must declare `tags.groups`; an empty taxonomy is a configuration error
  (`'tags.groups' must declare at least one group`), and every tag of no group fails `features.tag-taxonomy` unless
  `tags.unknown-tags: ignore`.
- API-only projects without feature files can run without a rules file; it is optional there
  ([user guide §2](../../docs/user-guide.md#2-quick-start-api-only-project), [README](../../README.md)).
- Tag-based conventions beyond the taxonomy (service folders, page objects, data files) do nothing until the project
  describes them, so a new project gets no false failures from conventions it does not use.
- The service tag prefix used by the reference checks is a setting (`references.service-tag-prefix`, default
  `@service_`), not a fixed tag ([environments, services and personas](../concepts/environments-services-personas.md)).

> [!NOTE]
> Open question: several planned checks name fixed tags - `@quarantine`, `@wip`, `@issue=<KEY-123>`, `@until=...`
> ([PLANS §3](../../PLANS.md#3-quarantine-and-work-in-progress-governance)) and `@endpoint_x`, `@controller_x`
> ([PLANS §6](../../PLANS.md#6-api-contract-coverage)). PLANS notes the tracker regex comes "from `tags`" and that the
> endpoint mapping must be configurable, but does not say whether the tag names themselves will be settings. PLANS
> also asks "Should `@wip` on the default branch be `fail` in CI by default, or left to each project?"
> ([open questions](../../PLANS.md#open-questions)). None of these checks is implemented.

## Alternatives

> [!NOTE]
> Open question: the sources do not describe alternatives that were considered (for example a built-in default
> taxonomy). Only the outcome - no tag built in, examples in the documentation - is recorded.

## See also

- [Tag taxonomy](../concepts/tag-taxonomy.md)
- [Tag targets](../concepts/tag-targets.md)
- [Tagging UI tests (question)](../questions/tagging-ui-tests.md)
- [Roadmap](../concepts/roadmap.md)
