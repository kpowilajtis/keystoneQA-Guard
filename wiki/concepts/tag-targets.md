---
title: Tag targets
type: concept
summary: Linking tag families to the code or resources they name - references.tag-targets checks that every tag of a configured family points to an existing class or test resource.
sources:
  - docs/user-guide.md
  - docs/configuration.md
  - src/main/java/eu/keystoneqa/guard/config/ReferencesConfig.java
  - src/main/java/eu/keystoneqa/guard/config/GuardConfig.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - CHANGELOG.md
updated: 2026-12-09
---

# Tag targets

The [tag taxonomy](tag-taxonomy.md) checks that a tag is well-formed, but "it does not know whether `@page_checkout`
still has a page object" ([user guide §5.8](../../docs/user-guide.md#58-linking-tags-to-code)). *Tag targets* close
that gap: for each tag family the project declares what every tag points to - a class of the test code or a test
resource - and the check `references.tag-targets` of the [reference guard](../entities/reference-guard.md) reports
tags whose target is missing.

## Definition

`references.tag-target-list` is a list of entries ([configuration reference](../../docs/configuration.md#references)):

| Key | Required | Meaning |
|---|---|---|
| `tag` | yes | Java regex matching the whole tag; group 1 captures the name, for example `'@page_([a-z0-9-]+)'`. |
| `class-name` | one of `class-name` / `resource` | Simple name of the class each tag needs, for example `'{Name}Page'`. |
| `in-package` | no | ArchUnit package pattern the class must be in, for example `'..pages..'`. Only with `class-name`. |
| `resource` | one of `class-name` / `resource` | Path below the test resources (or the features directory) each tag needs, for example `'data/{name}.csv'`. |

In `class-name` and `resource`, `{name}` inserts the captured name as written and `{Name}` the same name in PascalCase
(split on non-alphanumerics, each part capitalised: `onboarding-request` → `OnboardingRequest`, `userRoles` →
`UserRoles`).

Validation when the rules are loaded ([guard config](../entities/guard-config.md#semantic-validation)): `tag` is
required, compiles and has a capturing group (`needs a group capturing the name`); exactly one of `class-name` and
`resource` (`needs exactly one of 'class-name' and 'resource'`); `in-package` only with `class-name`
(`only applies to 'class-name'`).

## How the project uses it

- **Opt-in.** The default list is empty, so the check is inactive until a project declares a family
  ([`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml),
  [CHANGELOG](../../CHANGELOG.md)). Like every check it defaults to `fail`.
- **Generic.** The families are the project's own, like the taxonomy itself; `@page_` and `@dataset_` are examples
  ([generic tagging](../decisions/generic-tagging.md)).
- **Where implemented.** The check lives in the reference guard; see the [references package](../entities/references-package.md)
  for how classes and resources are looked up.

A related, folder-based link: when features live in one folder per service, `references.service-path-pattern` (for
example `'api/([^/]+)/.+'`) makes `references.path-matches-service` check that each feature carries the tag of its
folder; without the setting that check is inactive
([environments, services and personas](environments-services-personas.md)).

## Examples

```yaml
references:
  tag-target-list:
    - { tag: '@page_([a-z0-9-]+)', class-name: '{Name}Page', in-package: '..pages..' }
    - { tag: '@dataset_([a-z0-9-]+)', resource: 'data/{name}.csv' }
```

`@page_order-history` then needs a class `OrderHistoryPage` in a `..pages..` package, and `@dataset_users` a file
`data/users.csv` ([user guide §5.8](../../docs/user-guide.md#58-linking-tags-to-code)). In a UI suite this pairs with a
`page` group of the taxonomy (see the UI example on [tag taxonomy](tag-taxonomy.md#examples)).

## See also

- [Tag taxonomy](tag-taxonomy.md)
- [Reference guard](../entities/reference-guard.md)
- [Drift](drift.md)
