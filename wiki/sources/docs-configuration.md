---
title: Configuration reference (docs/configuration.md)
type: source
summary: The configuration reference - base properties in junit-platform.properties and every key of keystoneqa-guards.yml, with defaults, merge rules, strict validation, the JSON Schema, suppressions and the check ids.
sources:
  - docs/configuration.md
updated: 2026-12-11
---

# Configuration reference (docs/configuration.md)

[`docs/configuration.md`](../../docs/configuration.md) lists every setting of keystoneqa-guard. It separates two kinds
of configuration: *base properties* (JUnit Platform configuration parameters that say where glue, features, classes,
baseline and report are, and whether the guards are on) and *rules* (the YAML file
[`keystoneqa-guards.yml`](../entities/rules-file.md) that says what is checked and how strictly).

## Summary

| Section | Content | Wiki pages |
|---|---|---|
| [Base properties](../../docs/configuration.md#base-properties) | Three places to set them (properties file, `-D`, Surefire `configurationParameters`); `cucumber.glue` and the `keystoneqa.guard.*` properties with defaults, including `continue-on-failure`; Gradle detection (`test-classes` defaults to `build/classes/java/test` and the report to `build/keystoneqa-guards`); default vs explicit directories. | [guard settings](../entities/guard-settings.md), [enforcement](../entities/enforcement.md) |
| [Rules: keystoneqa-guards.yml](../../docs/configuration.md#rules-keystoneqa-guardsyml) | The project file on the test classpath, merged over the shipped defaults. | [rules file](../entities/rules-file.md), [guard config](../entities/guard-config.md) |
| [Merging with the defaults](../../docs/configuration.md#merging-with-the-defaults) | Mappings merge key by key; lists and scalars replace; a missing or empty file means defaults only. | [guard config](../entities/guard-config.md) |
| [Strict validation](../../docs/configuration.md#strict-validation) | Unknown keys, wrong types, invalid severities, duplicate keys, YAML errors, unquoted tags and a non-mapping root fail every check; a single value where a list is expected is read as a one-element list. | [guard config](../entities/guard-config.md) |
| [Editor support](../../docs/configuration.md#editor-support-json-schema) | `META-INF/keystoneqa/keystoneqa-guards.schema.json` (draft-07) and the `yaml-language-server` header line. | [rules file](../entities/rules-file.md) |
| [Severity values](../../docs/configuration.md#severity-values) | `fail`, `warn`, `off`; unquoted `off` (YAML boolean `false`) is accepted, `true` is rejected. | [severity](../concepts/severity.md) |
| [tags](../../docs/configuration.md#tags) | `unknown-tags`, groups and their keys, `applies-to`, executable scenarios and effective tags, eleven validation rules. | [tag taxonomy](../concepts/tag-taxonomy.md) |
| [features](../../docs/configuration.md#features), [steps](../../docs/configuration.md#steps), [gherkin](../../docs/configuration.md#gherkin), [references](../../docs/configuration.md#references), [code](../../docs/configuration.md#code), [architecture](../../docs/configuration.md#architecture) | One severity per check plus the settings of each section (limits, phrase and API lists, naming rules, key templates, package patterns). | guard pages, [tag targets](../concepts/tag-targets.md) |
| [suppressions](../../docs/configuration.md#suppressions) | Five required fields, validation messages. | [suppressions](../concepts/suppressions.md) |
| [Check ids](../../docs/configuration.md#check-ids) | 39 checks in 5 guards. | [check](../concepts/check.md) |
| [Files at a glance](../../docs/configuration.md#files-at-a-glance) | Who writes each file and whether it is committed. | [rules file](../entities/rules-file.md), [baseline file](../entities/baseline-file.md) |

## Key points

- **Base property priority**, lowest to highest: `junit-platform.properties`, JVM system properties (`-Dkey=value`),
  Surefire/Failsafe `configurationParameters`. Relative paths resolve against `keystoneqa.guard.project-dir`; empty
  values count as not set.
- **`keystoneqa.guard.config`** (default `keystoneqa-guards.yml`) selects the classpath resource with the rules, for
  example a stricter file in a nightly job.
- **`keystoneqa.guard.baseline`** (default `src/test/resources/keystoneqa-guards-baseline.yml`) and
  **`keystoneqa.guard.baseline.update`** (default `false`, command line only) control the [baseline](../concepts/baseline.md).
- **`keystoneqa.guard.continue-on-failure`** (default `false`): `true` lets the build go on when a check fails. The
  check's test is reported as skipped (aborted) with the failure message, logged at error level, and still shown as
  failed in the report; in the [guards-first setup](../concepts/guard-ordering.md) the project's tests then run.
  Configuration errors still fail ([check status](../concepts/check-status.md)).
- **A project writes only its taxonomy and its deliberate changes**, because the file is merged over the defaults.
  To extend a default list (`gherkin.banned-phrase-list`, `code.forbidden-api-list`, ...) the project copies it.
- **The file is itself a guard against drift** and is read strictly: any error fails every check with the file and
  the YAML path or line.
- **No tag is built in**; the taxonomy is the project's own ([generic tagging](../decisions/generic-tagging.md)).
- **Check ids** are used in suppressions, in the baseline, in the report and as test names in the Surefire reports.

- **One leniency:** where a list is expected (`tags`, `required-if`, `allowed-if`, `persona-keys`, `orphan-dirs`,
  ...), a single value is read as a one-element list. The JSON Schema still types these settings as arrays, so the
  editor flags the single value ([guard config](../entities/guard-config.md)).
- **`warn`** writes everything to the log (`WARN`) and the report and never fails, as the schema's description of
  `severity` also says ([severity](../concepts/severity.md)).

## Pages fed

[rules file](../entities/rules-file.md), [guard config](../entities/guard-config.md),
[guard settings](../entities/guard-settings.md), [severity](../concepts/severity.md), [check](../concepts/check.md),
[tag taxonomy](../concepts/tag-taxonomy.md), [tag targets](../concepts/tag-targets.md),
[suppressions](../concepts/suppressions.md), [baseline file](../entities/baseline-file.md),
[check status](../concepts/check-status.md), [guard ordering](../concepts/guard-ordering.md).

## See also

- [User guide (source)](docs-user-guide.md)
- [Checks reference (source)](docs-checks.md)
- [Installation manual (source)](docs-installation.md)
