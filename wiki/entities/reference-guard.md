---
title: Reference guard
type: entity
summary: KeystoneReferenceGuard runs the eight references.* checks that find service tags, personas, resources, environment keys, SLAs and tags pointing nowhere; contributed when the project has feature files or environment files.
sources:
  - docs/checks.md
  - docs/configuration.md
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneReferenceGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
updated: 2026-12-11
---

# Reference guard

`KeystoneReferenceGuard` is the guard group for cross-reference consistency between feature files, test resources,
environment files and test code. Its eight `references.*` [checks](../concepts/check.md) find references that point
nowhere: service tags without a matching folder or configuration, personas without credentials keys, payloads and
schemas that do not exist or that nothing uses, environment files with different keys, performance simulations
without SLAs, and tags whose page object or data file is missing. In the [guard engine](guard-engine.md) it is the
group `references`, shown as `keystoneQA Guard: references`.

## When it runs

`applies()` is true when any of these holds
([code](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneReferenceGuard.java)):

- `keystoneqa.guard.features-dir` is set explicitly, or the features directory (default
  `src/test/resources/features`) contains at least one `.feature` file;
- `keystoneqa.guard.environments-dir` is set explicitly, or the environments directory (default
  `src/test/resources/environments`) is a directory.

Unlike the [feature guard](feature-guard.md) and [Gherkin guard](gherkin-guard.md), its checks do not require
feature files: the project scan returns no features when the default features directory is missing, and no
environments when the default environments directory is missing. A directory set explicitly that does not exist
fails the checks that read it (`No directory <dir>, the directory configured as keystoneqa.guard.environments-dir; ...`).

The [checks reference](../../docs/checks.md#checks-reference) states the same condition: the project has feature
files (property set, or at least one `.feature` file in the default directory) or environment files (property set,
or the default directory exists).

Inputs: the parsed features, the test sources (`keystoneqa.guard.test-sources`), the test resources
(`keystoneqa.guard.test-resources`) and every `<environment>.properties`, `.yml` or `.yaml` file in the environments
directory, YAML flattened to dot-separated keys. `perf-sla-matches-simulation` reads the compiled test classes if they
exist (`classesIfPresent`); `tag-targets` imports them only when an entry has a `class-name`. A check whose input does
not exist (no service tags, no environment files, no simulations) passes; that includes `perf-sla-matches-simulation`
without environment files, which then does not verify SLAs kept elsewhere (Maven profiles, system properties). See
[environments, services and personas](../concepts/environments-services-personas.md).

## Checks

All severities default to `fail` in
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml), as in the
[`references` section](../../docs/configuration.md#references). Settings are under `references.` unless shown
otherwise.

| Id | Test description | Catches | Default | Key settings (default) |
|---|---|---|---|---|
| [`references.path-matches-service`](../../docs/checks.md#referencespath-matches-service) | service tags match the feature paths | Features in a service folder without its service tag, and service tags that contradict the folder | `fail` | `service-path-pattern` (none: check inactive), `service-tag-prefix` (`@service_`) |
| [`references.service-is-configured`](../../docs/checks.md#referencesservice-is-configured) | every tagged service is configured | Service tags without a base URL key in an environment file; services not in the registry enum | `fail` | `service-url-key` (`service.{service}.base-url`), `service-registry` (none) |
| [`references.personas-are-defined`](../../docs/checks.md#referencespersonas-are-defined) | every persona has credentials in every environment | Personas named in steps that miss a persona key in an environment file | `fail` | `persona-keys` (`[persona.{persona}.username]`), `gherkin.persona-pattern` |
| [`references.resources-exist`](../../docs/checks.md#referencesresources-exist) | every referenced resource exists | References to payloads, schemas and data files that do not exist | `fail` | `reference-patterns` (`payloads/`, `schemas/`, `data/` paths with an extension) |
| [`references.no-orphan-resources`](../../docs/checks.md#referencesno-orphan-resources) | every resource is referenced | Files in the orphan dirs that no feature or Java source references | `fail` | `orphan-dirs` (`[payloads, schemas, data]`), `reference-patterns` |
| [`references.environment-parity`](../../docs/checks.md#referencesenvironment-parity) | environment files have the same keys | Keys missing in some environment files; `localhost`/`127.0.0.1` values outside local environments | `fail` | `local-environments` (`[local]`) |
| [`references.perf-sla-matches-simulation`](../../docs/checks.md#referencesperf-sla-matches-simulation) | every performance simulation has its SLA | Simulations without SLA keys, and SLA keys of simulations that do not exist | `fail` | `perf-sla-prefix` (`perf.{simulation}.sla.`), `perf-simulation-suffix` (`Simulation`), `perf-simulation-base-classes` (Gatling `Simulation`), `architecture.packages.perf` |
| [`references.tag-targets`](../../docs/checks.md#referencestag-targets) | tags point to existing classes or resources | Tags of a declared family whose class or resource does not exist | `fail` | `tag-target-list` (`[]`: check inactive) |

Notes from the code:

- `service-registry` names an enum loaded from the test classpath. A class that cannot be loaded fails the check with
  `references.service-registry: class <name> is not on the test classpath; fix the class name or remove the setting`;
  a class that is not an enum with `references.service-registry: <name> is not an enum`. Constant names are
  normalised before the comparison.
- `path-matches-service` and `tag-targets` depend on a naming convention of the project and are inactive until it is
  configured; see [tag targets](../concepts/tag-targets.md).

## Violations

Feature violations start with the feature path and line; environment violations with the environments directory
name and file; Java source violations with the source path and line. Examples from
[docs/checks.md](../../docs/checks.md#reference-checks):

```
features/catalogue/browse.feature:2 Feature 'Browse': lives in catalogue/ but is not tagged @service_catalogue
features/checkout/pay-order.feature:2 @service_checkout: service.checkout.base-url missing in environments/uat.properties
features/catalogue/publish.feature:7 persona "data provider admin": persona.data-provider-admin.username missing in environments/uat.properties
com/example/steps/RefundSteps.java:14 "schemas/refund.json" does not exist
environments/qa.properties: service.checkout.base-url points to localhost - only [local] may
features/ui/welcome.feature:4 @page_welcome: no class WelcomePage in ..pages..
```

`tag-targets` reports each distinct tag once, at its first occurrence, against the first `tag-target-list` entry
whose `tag` matches.

## Where in the code

| What | Where |
|---|---|
| Guard group, rule table, service registry loading | [`engine/KeystoneReferenceGuard.java`](../../src/main/java/eu/keystoneqa/guard/engine/KeystoneReferenceGuard.java) |
| Features, sources, resources, environments, optional classes | [`engine/ProjectScan.java`](../../src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java), see [project scan](project-scan.md) |
| Check logic (`ReferenceChecks`) and environment reading | [references package](references-package.md) |
| Defaults | [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) |

## See also

- [Environments, services and personas](../concepts/environments-services-personas.md).
- [Tag targets](../concepts/tag-targets.md) and [tag taxonomy](../concepts/tag-taxonomy.md).
- [Architecture guard](architecture-guard.md), whose `perf` package pattern defines where simulations live.
- [Checks reference](../sources/docs-checks.md) and [configuration reference](../sources/docs-configuration.md).
