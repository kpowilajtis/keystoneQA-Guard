---
title: Tag taxonomy
type: concept
summary: The project-defined set of allowed Gherkin tags, in groups with placement, cardinality, conditions and patterns, that features.tag-taxonomy enforces - no tag is built in; API, UI and mixed taxonomies are examples only.
sources:
  - docs/user-guide.md
  - docs/configuration.md
  - src/main/java/eu/keystoneqa/guard/config/TagsConfig.java
  - src/main/java/eu/keystoneqa/guard/config/TagGroupConfig.java
  - src/main/java/eu/keystoneqa/guard/tags/TagTaxonomy.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
updated: 2026-12-09
---

# Tag taxonomy

A *tag taxonomy* is the list of Gherkin tags a project allows, organised in **groups**, with rules for where each
group's tags may be placed and how many a feature or scenario must carry. It lives in the `tags` section of the
[rules file](../entities/rules-file.md) and is enforced by the check `features.tag-taxonomy` of the
[feature guard](../entities/feature-guard.md). Tags "select what runs, link scenarios to tickets and feed reports.
They are only useful if everyone uses the same ones in the same way"
([user guide §5](../../docs/user-guide.md#5-designing-a-tag-taxonomy)).

**No tag is built in.** The library ships no taxonomy: the defaults contain only `tags.unknown-tags: fail`, and every
tag in the documentation (`@api`, `@smoke`, `@page_*`, ...) is an example. Each team designs its own groups, names and
prefixes; the guard enforces only what is declared ([generic tagging](../decisions/generic-tagging.md)).

## Definition

### Groups

A group is a set of tags with one meaning. Each tag belongs to exactly one group; a tag of no group is an *unknown
tag* and fails the check (`unknown tag @x - use a tag of tags.groups in keystoneqa-guards.yml or add it there`) unless `tags.unknown-tags: ignore` (meant only for a migration). A group declares its tags
as a literal list, a `pattern`, or both ([user guide §5.1](../../docs/user-guide.md#51-groups)).

| Key | Default | Meaning |
|---|---|---|
| `description` | the group name | Purpose, shown in violation messages. |
| `tags` | `[]` | Literal tags; each matches `@\S+` and must be quoted, because YAML reserves `@`. |
| `pattern` | none | Java regex; the whole tag must match. Write it in single quotes. |
| `applies-to` | `any` | `feature`, `scenario` or `any`: placement and counting. |
| `min` | `0` | Minimum number of tags of the group. |
| `max` | unbounded | Maximum number of tags of the group. |
| `required-if` | `[]` | `min` applies only when the effective tags contain one of these tags; `max` always applies. |
| `allowed-if` | `[]` | Tags of the group are allowed only when the context contains one of these tags. |

Groups are reported in the order they are declared. Source: [configuration reference](../../docs/configuration.md#tags),
[`TagGroupConfig.java`](../../src/main/java/eu/keystoneqa/guard/config/TagGroupConfig.java).

### Executable scenarios and effective tags

- *Executable scenario:* a `Scenario`, or one `Examples` block of a `Scenario Outline` (as in Cucumber).
- *Effective tags:* the feature tags plus the `Rule`, `Scenario`/`Scenario Outline` and `Examples` tags.

### Placement: `applies-to`

| Value | Tags may be placed | Counted against `min`/`max` | Misplaced message |
|---|---|---|---|
| `feature` | only on the `Feature:` line | once per feature, on the feature tags | `tag X (group) must be placed on the Feature line` |
| `scenario` | below the `Feature:` line (`Rule`, `Scenario`, `Scenario Outline`, `Examples`) | per executable scenario, on its own tags | `... must be placed on scenarios, not on the Feature line` |
| `any` | anywhere | per executable scenario, on its effective tags | - |

### Cardinality: `min` and `max`

`min: 1, max: 1` is exactly one; `min: 1` at least one; `max: 1` at most one; neither, any number
([user guide §5.3](../../docs/user-guide.md#53-how-many-min-and-max)).

### Conditions: `required-if` and `allowed-if`

`required-if` makes a group mandatory only in a context, for example every `@api` scenario must name its endpoint. It
is evaluated on the effective tags, so a feature-level `@api` makes the group required in every scenario of the
feature. It does not forbid the group elsewhere; `allowed-if` does. For `applies-to: feature` groups the context of
`allowed-if` is the feature tags, otherwise the effective tags. A tag outside its context fails with
`tag @endpoint_orders (endpoint) is only allowed together with one of [@api]`
([user guide §5.4](../../docs/user-guide.md#54-conditional-groups-required-if-and-allowed-if)).

| You want | Use |
|---|---|
| Group X is mandatory with tag T, optional elsewhere | `min: 1, required-if: [T]` |
| Group X may be used only with tag T | `allowed-if: [T]` |
| Group X is mandatory with T and forbidden elsewhere | `min: 1, required-if: [T], allowed-if: [T]` |

### Open-ended tags: `pattern`

Ticket ids, endpoints or owners cannot be listed one by one; a pattern such as `'@issue=ORDERS-\d+'` accepts every
tag that matches it as a whole ([user guide §5.5](../../docs/user-guide.md#55-open-ended-tags-pattern)).

## Validation

A broken taxonomy fails every guard with `Invalid tags section of keystoneqa-guards.yml: ...`. The rules, checked
when `TagTaxonomy.from` builds the taxonomy ([configuration reference](../../docs/configuration.md#tags),
[`TagTaxonomy.java`](../../src/main/java/eu/keystoneqa/guard/tags/TagTaxonomy.java)):

| Rule | Message |
|---|---|
| At least one group | `'tags.groups' must declare at least one group` |
| A group has `tags` and/or `pattern` | `group 'g' is empty; it needs 'tags' and/or 'pattern'` |
| Tags are `@` plus non-blank characters | `group 'g': 'x' is not a valid tag (must start with @, no spaces)` |
| Patterns compile | `group 'g': invalid pattern '...': ...` |
| `applies-to` is a known value | `group 'g': applies-to must be feature, scenario or any but was '...'` |
| `0 <= min <= max` | `group 'g': requires 0 <= min <= max (min=2, max=1)` |
| `required-if` needs `min > 0` | `group 'g': required-if has no effect without min > 0` |
| `required-if` tags belong to a group | `group 'g': required-if tag @x belongs to no group` |
| `allowed-if` tags belong to another group | `... allowed-if tag @x belongs to no group` / `... belongs to the group itself` |
| With both, `required-if` ⊆ `allowed-if` | `... required-if tag @x is not in allowed-if, so the group could never be satisfied` |
| A tag belongs to one group only | `tag @x is declared in both 'a' and 'b'` / `tag @x of 'a' also matches the pattern of 'b'` |
| `unknown-tags` is `fail` or `ignore` | `'tags.unknown-tags' must be 'fail' or 'ignore' but was '...'` |

Because there are no default groups, a project with feature files needs a `tags.groups` section. Key names and types
are checked earlier, by the strict reading of the rules file ([guard config](../entities/guard-config.md#strict-reading)).

## How the project uses it

- `features.tag-taxonomy` validates every feature file in `keystoneqa.guard.features-dir` against the taxonomy; see the
  [feature guard](../entities/feature-guard.md) and the [tags package](../entities/tags-package.md) for the
  implementation.
- The same taxonomy can be used in a project's own tests:
  `TagTaxonomy.from(GuardConfig.load(GuardConfig.PROJECT_RESOURCE).tags())` with
  `FeatureChecks.tagTaxonomyTests(dir, taxonomy)` ([custom checks](custom-checks.md)).
- Tag *families* can additionally be linked to the code or resources they name with `references.tag-targets`
  ([tag targets](tag-targets.md)). A service tag prefix (`references.service-tag-prefix`, default `@service_`) is used
  by the reference checks ([environments, services and personas](environments-services-personas.md)); it does not add
  a group to the taxonomy.

## Examples

The following are the documented example taxonomies. They are starting points, not defaults: "Rename, drop or add
groups to match how your team selects, reports and owns tests"
([user guide §5.6](../../docs/user-guide.md#56-example-taxonomies)).

**API-only suite** - selected by service and level; every scenario names its endpoint and ticket:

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

**UI suite** - selected by user journey and page, some runs per browser; page tags can be linked to page objects with
[tag targets](tag-targets.md):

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

**Mixed suite** - a layer tag on every feature decides which family applies; `required-if` makes a family mandatory in
its layer, `allowed-if` keeps it out of the other:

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

Other dimensions teams tag by, per the guide: owner team (`@team_payments`), risk (`@critical`), data needs
(`@dataset_*`), test type (`@contract`, `@visual`), release (`@since_2_4`). Its design advice: "Prefer one group per
question a tag answers ('which CI job?', 'which page?', 'who owns it?'); a tag answering two questions is a sign of two
groups."

**A conflict the taxonomy catches** ([user guide §5.7](../../docs/user-guide.md#57-a-worked-example)): with a `suite`
group `{ tags: ["@smoke", "@regression"], min: 1, max: 1 }`, a feature tagged `@regression` and an `Examples` block
tagged `@smoke` give that executable scenario two `suite` tags and fail with
`group 'suite' (pipeline the scenario runs in) requires exactly 1 tag(s) of [@smoke, @regression], found 2 [...]`.

## See also

- [Generic tagging](../decisions/generic-tagging.md)
- [Tag targets](tag-targets.md)
- [Feature guard](../entities/feature-guard.md)
- [Tags package](../entities/tags-package.md)
- [Tagging UI tests (question)](../questions/tagging-ui-tests.md)
