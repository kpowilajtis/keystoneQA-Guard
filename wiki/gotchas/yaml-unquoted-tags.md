---
title: Unquoted tags in YAML
type: gotcha
summary: YAML reserves @, so tags written unquoted in keystoneqa-guards.yml make the file invalid and every check fails with the same message; quote every tag.
sources:
  - docs/troubleshooting.md
  - docs/installation.md
updated: 2026-12-09
---

# Unquoted tags in YAML

Gherkin tags start with `@`, and `@` is a reserved character in YAML. A tag written without quotes in
`keystoneqa-guards.yml` makes the file unreadable for the guards.

## Symptom

Every check fails with the same message, which names the line
([troubleshooting](../../docs/troubleshooting.md#the-configuration-is-rejected)):

```
Invalid keystoneqa-guards.yml (line N): ... - YAML reserves @, quote tags: "@api"
```

## Cause

As the message says, YAML reserves `@`, so an unquoted tag is not valid YAML. When the rules file cannot be read, the
guards report it through every check rather than failing the engine ([guard config](../entities/guard-config.md),
[rules file](../entities/rules-file.md)).

## Fix

Quote every tag, in lists and in conditions alike:

```yaml
tags:
  groups:
    layer: { tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
```

and `required-if: ["@api"]`. The documented examples always quote tags
([installation 6](../../docs/installation.md#6-rules-file)). The JSON Schema can validate the file while typing in
the IDE ([installation 8](../../docs/installation.md#8-ide-setup)).

## How it was found

Documented in troubleshooting, with the message the guards print.

## See also

- [Tag taxonomy](../concepts/tag-taxonomy.md)
- [Rules file](../entities/rules-file.md)
- [Troubleshooting](../sources/docs-troubleshooting.md)
