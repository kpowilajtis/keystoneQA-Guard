---
title: Guard config
type: entity
summary: The eu.keystoneqa.guard.config package - GuardConfig and its records, which load keystoneqa-guards.yml over the shipped defaults, validate it strictly and derive the check ids and severities.
sources:
  - src/main/java/eu/keystoneqa/guard/config
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
  - docs/configuration.md
updated: 2026-12-11
---

# Guard config

The package `eu.keystoneqa.guard.config` turns a project's [rules file](rules-file.md) into a typed, validated Java
object. Its main type is the record `GuardConfig`, with one component per section of `keystoneqa-guards.yml`. It
reads the project file from the test classpath, merges it over the defaults shipped in the jar, rejects anything it
does not understand, and lists every [check](../concepts/check.md) with its [severity](../concepts/severity.md). The
[guard engine](guard-engine.md) and projects that write [their own checks](../concepts/custom-checks.md) use it.

## What it is

| Type | Section / role |
|---|---|
| [`GuardConfig`](../../src/main/java/eu/keystoneqa/guard/config/GuardConfig.java) | Root record: `tags`, `features`, `steps`, `gherkin`, `references`, `architecture`, `code`, `suppressions`. Loading, merging, validation, `checks()`, `severity(id)`. |
| [`TagsConfig`](../../src/main/java/eu/keystoneqa/guard/config/TagsConfig.java), [`TagGroupConfig`](../../src/main/java/eu/keystoneqa/guard/config/TagGroupConfig.java) | `tags`: `unknown-tags` and the groups of the [tag taxonomy](../concepts/tag-taxonomy.md) (validated later by `TagTaxonomy`, see [tags package](tags-package.md)). |
| [`FeaturesConfig`](../../src/main/java/eu/keystoneqa/guard/config/FeaturesConfig.java) | `features`: two severities. |
| [`StepsConfig`](../../src/main/java/eu/keystoneqa/guard/config/StepsConfig.java) | `steps`: six severities, `near-duplicate-threshold`, `parameter-types-package`, `max-statements`. |
| [`GherkinConfig`](../../src/main/java/eu/keystoneqa/guard/config/GherkinConfig.java) | `gherkin`: eight severities, limits, `banned-phrase-list` (`BannedPhrase`), title case, `persona-pattern`. |
| [`ReferencesConfig`](../../src/main/java/eu/keystoneqa/guard/config/ReferencesConfig.java) | `references`: eight severities, service, persona, resource, environment and SLA settings, `tag-target-list` (`TagTarget`, see [tag targets](../concepts/tag-targets.md)). |
| [`ArchitectureConfig`](../../src/main/java/eu/keystoneqa/guard/config/ArchitectureConfig.java) | `architecture`: `Packages` (steps, domain, perf) and `Rules` (eight severities). |
| [`CodeConfig`](../../src/main/java/eu/keystoneqa/guard/config/CodeConfig.java) | `code`: seven severities, `forbidden-api-list` (`ForbiddenApi`), naming rules, issue, URL and credential patterns, assertion settings. |
| [`SuppressionConfig`](../../src/main/java/eu/keystoneqa/guard/config/SuppressionConfig.java) | One entry of `suppressions`, with `untilDate()`, `matchPattern()` and `describe()` (see [suppressions](../concepts/suppressions.md)). |
| [`Severity`](../../src/main/java/eu/keystoneqa/guard/config/Severity.java) | `FAIL`, `WARN`, `OFF`, read from lower-case YAML. |

## Behaviour

### Loading

- `GuardConfig.load(resource)` reads a classpath resource (usually `PROJECT_RESOURCE` = `keystoneqa-guards.yml`)
  with the thread context class loader. A missing resource means defaults only.
- `GuardConfig.parse(yaml)` does the same for YAML text (source name "inline YAML"); blank text means defaults only.
- `GuardConfig.exists(resource)` tells whether the resource is on the classpath.
- The defaults come from `DEFAULTS_RESOURCE` = [`META-INF/keystoneqa/guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml);
  if it is missing, loading fails with `... is missing from keystoneqa-guard`.

### Merging

The defaults are copied and the project tree is merged into them: when both sides hold a mapping, the mapping is merged
key by key; any other value (list, scalar, `null`) from the project replaces the default
([configuration reference](../../docs/configuration.md#merging-with-the-defaults)). So
`architecture: { rules: { no-thread-sleep: warn } }` changes one rule, while a project `suppressions` or
`code.forbidden-api-list` replaces the default list. A `null` under `code.naming-rules` is kept in the merged
mapping; the documentation says it removes that default rule. A project root that is not a mapping fails with
`Invalid <source>: the root must be a mapping of guard sections`.

The defaults set `tags.unknown-tags: fail` and no tag groups: there is no built-in taxonomy
([generic tagging](../decisions/generic-tagging.md)). `steps.parameter-types-package`,
`references.service-path-pattern` and `references.service-registry` have no default value in the file.

### Strict reading

The YAML mapper uses kebab-case names and fails on unknown properties, on `null` for primitive fields, on duplicate
keys, and on type mismatches. Errors become an `IllegalStateException` that starts with `Invalid <source>` and names:

- for an unknown key, the YAML path, the key and the allowed keys (`unknown key 'mni' (allowed: [...])`);
- for a type error, the YAML path and the Jackson message (for example the [severity](../concepts/severity.md)
  message `'error' is not a severity, use one of fail, warn, off`);
- for syntax errors and duplicate keys, the line; when the message mentions `'@'`, it adds
  `- YAML reserves @, quote tags: "@api"`.

The mapper also accepts a single value where a list is expected (`ACCEPT_SINGLE_VALUE_AS_ARRAY`).

### Semantic validation

After mapping, `validateSettings` checks values whose type is right but whose content may not be, each with its YAML
path:

| Setting | Rule |
|---|---|
| `steps.max-statements`, `gherkin.max-steps-limit`, `gherkin.scenario-outline-min-rows` | at least 1 |
| `gherkin.background-size-limit` | at least 0 |
| `steps.near-duplicate-threshold` | at least 0 and below 1 |
| `gherkin.banned-phrase-list[i]` | `pattern` and `reason` required, pattern compiles |
| `gherkin.unique-scenario-names-scope` | `feature` or `project` |
| `gherkin.title-case-style` | `sentence`, `title` or `any` |
| `gherkin.persona-pattern`, `references.service-path-pattern` (when set), `references.tag-target-list[i].tag` | compile and have a capturing group |
| `references.service-tag-prefix` | required, starts with `@` |
| `references.service-url-key`, `persona-keys[i]`, `perf-sla-prefix` | contain `{service}`, `{persona}`, `{simulation}` |
| `references.reference-patterns[i]`, `code.issue-pattern`, `code.credential-name-pattern`, `code.allowed-urls[i]` | compile |
| `references.tag-target-list[i]` | exactly one of `class-name` and `resource`; `in-package` only with `class-name` |
| `code.forbidden-api-list[i]` | `api` and `use` required; `api` is `pkg.Class`, `pkg.Class#method`, `pkg.Class#new` or `pkg..` (the code also accepts `#<init>`) |
| `code.banned-assertions`, `code.banned-assertions-in-steps` | `pkg.Class` or `pkg..` |
| `code.assertion-library`, `references.perf-simulation-suffix` | required |

`validateSuppressions` then checks every entry of `suppressions`: not empty, all five fields present, a known check
id, a compiling `match` regex and an ISO `until` date. Messages start with
`Invalid <source> at suppressions[N]` ([suppressions](../concepts/suppressions.md)).

The tag taxonomy is not validated here but when `TagTaxonomy.from(config.tags())` builds it, with the prefix
`Invalid tags section of keystoneqa-guards.yml:` ([tag taxonomy](../concepts/tag-taxonomy.md#validation)).

### Check ids and severities

`checks()` walks the section records `features`, `steps`, `gherkin`, `references`, `architecture.rules` and `code`
in this order. Every record component of type `Severity` is a check; its id is the section name plus the kebab-case
component name (`architecture.no-thread-sleep`, without the `rules` level). `severity(id)` returns one severity and
throws `Unknown check '<id>' (known: [...])` for any other id. So adding a check means adding a `Severity`
component, its default and its schema entry ([check](../concepts/check.md)).

## Configuration

The [JSON Schema](../../src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json) (draft-07) mirrors the
records for editors: `additionalProperties: false` everywhere, enums for severities and choices, defaults, and
`format: regex` for patterns. According to the [package documentation](../../src/main/java/eu/keystoneqa/guard/config/package-info.java)
and [PLANS.md](../../PLANS.md#rules-for-every-new-guard), a test (`GuardConfigSchemaTest`) keeps the schema and the
records in sync. The schema `$id` points to the file in the GitHub repository, so editors can fetch it.

The schema types list settings (`required-if`, `allowed-if`, `persona-keys`, `orphan-dirs`, ...) as `array`, while
`GuardConfig.java` enables `ACCEPT_SINGLE_VALUE_AS_ARRAY`. The
[configuration reference](../../docs/configuration.md#strict-validation) documents this as the one leniency of strict
validation: a single value is read as a one-element list, but the editor still flags it, so lists keep both quiet.

The [package documentation](../../src/main/java/eu/keystoneqa/guard/config/package-info.java) names the same
sections as `GuardConfig.java`: each guard owns its top-level sections (`tags`, `features`, `steps`, `gherkin`,
`references`, `architecture`, `code`), and `suppressions` is shared by all checks. A new guard adds a section, a
record, its defaults and its part of the schema.

## Where in the code

- [`src/main/java/eu/keystoneqa/guard/config/`](../../src/main/java/eu/keystoneqa/guard/config/GuardConfig.java)
- [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) - the defaults.
- [`keystoneqa-guards.schema.json`](../../src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json) - the schema.

## See also

- [Rules file](rules-file.md)
- [Guard settings](guard-settings.md)
- [Severity](../concepts/severity.md)
- [Configuration reference (source)](../sources/docs-configuration.md)
