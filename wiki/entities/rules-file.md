---
title: Rules file
type: entity
summary: keystoneqa-guards.yml - the project's YAML file on the test classpath that says what the guards check and how strictly, merged over the shipped defaults and read strictly.
sources:
  - docs/configuration.md
  - docs/user-guide.md
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
updated: 2026-12-09
---

# Rules file

`keystoneqa-guards.yml` is the file in which a project writes its rules: the [tag taxonomy](../concepts/tag-taxonomy.md),
the [severity](../concepts/severity.md) of each [check](../concepts/check.md), the settings of the checks and the
[suppressions](../concepts/suppressions.md). It lives on the test classpath, normally in
`src/test/resources/keystoneqa-guards.yml`, is written by the team and committed. The library merges it over its own
defaults, so the file holds only what the project decides. It is the "what and how strictly" half of the
configuration; the "where" half is the base properties ([guard settings](guard-settings.md)).

## Behaviour

- **Optional for API-only projects.** A missing or empty file means defaults only
  ([configuration reference](../../docs/configuration.md#merging-with-the-defaults)). An API-only project runs the
  architecture and code guards without it ([user guide §2](../../docs/user-guide.md#2-quick-start-api-only-project)).
- **Required content for Cucumber projects.** Projects with feature files need at least `tags.groups`, because no tag
  is built in ([user guide §3](../../docs/user-guide.md#3-quick-start-cucumber-project),
  [generic tagging](../decisions/generic-tagging.md)).
- **Merged over the defaults.** Mappings merge key by key; lists and scalars replace. To extend a default list, copy
  it. Details on [guard config](guard-config.md#merging).
- **Read strictly.** "The file is itself a guard against drift": unknown or misspelt keys, wrong types, invalid
  severities, duplicate keys, YAML syntax errors, unquoted tags and a root that is not a mapping fail **every** check,
  with the file and the YAML path or line ([strict validation](../../docs/configuration.md#strict-validation)).
- **Selectable.** The base property `keystoneqa.guard.config` names another classpath resource, for example
  `mvn test -Dkeystoneqa.guard.config=keystoneqa-guards-strict.yml` for a stricter nightly run
  ([examples](../../docs/configuration.md#examples)).

## Configuration

Top-level sections:

| Section | Holds | Page |
|---|---|---|
| `tags` | `unknown-tags` and `groups` | [tag taxonomy](../concepts/tag-taxonomy.md) |
| `features` | severities of `features.*` | [feature guard](feature-guard.md) |
| `steps` | severities and limits of `steps.*` | [feature guard](feature-guard.md) |
| `gherkin` | severities, limits and phrase list of `gherkin.*` | [Gherkin guard](gherkin-guard.md) |
| `references` | severities and conventions of `references.*`, including `tag-target-list` | [reference guard](reference-guard.md), [tag targets](../concepts/tag-targets.md) |
| `architecture` | `packages` (layer patterns) and `rules` (severities) | [architecture guard](architecture-guard.md) |
| `code` | severities and settings of `code.*` | [code guard](code-guard.md) |
| `suppressions` | reviewed, expiring exceptions | [suppressions](../concepts/suppressions.md) |

A minimal file for a Cucumber project ([user guide §3](../../docs/user-guide.md#3-quick-start-cucumber-project)):

```yaml
tags:
  groups:
    layer: { tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
```

Tags must be quoted because YAML reserves `@`; regexes are best written in single quotes so backslashes stay as
written ([user guide §5.5](../../docs/user-guide.md#55-open-ended-tags-pattern)).

**Editor support.** The jar ships `META-INF/keystoneqa/keystoneqa-guards.schema.json` (JSON Schema draft-07). A first
line `# yaml-language-server: $schema=https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json`
enables autocomplete and validation in VS Code (Red Hat YAML extension) and IntelliJ
([editor support](../../docs/configuration.md#editor-support-json-schema)).

**Custom check ids** are not known to the file: they cannot be configured or suppressed there
([custom checks](../concepts/custom-checks.md)).

## Files around it

| File | Written by | Committed |
|---|---|---|
| `src/test/resources/junit-platform.properties` | the team | yes |
| `src/test/resources/keystoneqa-guards.yml` | the team | yes |
| `src/test/resources/keystoneqa-guards-baseline.yml` | `-Dkeystoneqa.guard.baseline.update=true` | yes ([baseline file](baseline-file.md)) |
| `target/keystoneqa-guards/...` | every run | no ([guard report](guard-report.md)) |

Source: [files at a glance](../../docs/configuration.md#files-at-a-glance).

**Review.** The user guide asks teams to treat the file like code: severities, taxonomy and suppressions change
through review, made explicit with a CODEOWNERS entry ([team practices](../concepts/team-practices.md)).

## Where in the code

Loaded by [`GuardConfig`](guard-config.md) from the classpath; defaults in
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml).

## See also

- [Guard config](guard-config.md)
- [Configuration reference (source)](../sources/docs-configuration.md)
- [Baseline file](baseline-file.md)
- [Team practices](../concepts/team-practices.md)
