---
title: References package
type: entity
summary: eu.keystoneqa.guard.references reads the environment files (Environments) and implements the eight references.* cross-reference checks between features, resources, environment files and classes (ReferenceChecks).
sources:
  - src/main/java/eu/keystoneqa/guard/references
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneReferenceGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - docs/checks.md
  - docs/user-guide.md
updated: 2026-12-09
---

# References package

`eu.keystoneqa.guard.references` implements the cross-reference checks of the [reference guard](reference-guard.md):
things that look fine one by one but no longer fit together, such as a service tag without a base URL, a persona
without credentials, a payload path that points nowhere, or an environment file that lacks a key the others have.
`Environments` loads the environment files; `ReferenceChecks` holds one static method per check plus the naming
helpers they share. The concepts behind the inputs are described in
[environments, services and personas](../concepts/environments-services-personas.md).

## Classes

| Class | Responsibility |
|---|---|
| [`Environments`](../../src/main/java/eu/keystoneqa/guard/references/Environments.java) | Reads `<environment>.properties`, `.yml` or `.yaml` files of one directory into sorted, flattened key/value maps. |
| [`ReferenceChecks`](../../src/main/java/eu/keystoneqa/guard/references/ReferenceChecks.java) | The `references.*` checks, resource reference extraction (`references`, record `Reference`) and the helpers `kebab`, `pascal`, `normalise`. |

## Reading environment files

`Environments.read(dir)` lists the directory (not recursively) and keeps regular files whose name ends,
case-insensitively, in `.properties`, `.yml` or `.yaml`. The map is keyed by file name (`qa.properties`), sorted.

- `.properties` files are loaded with `java.util.Properties` in UTF-8.
- YAML files are read with Jackson and flattened: object keys joined with `.`, list items as `key[0]`, `key[1]`, null
  values as empty strings. Invalid YAML fails with `Invalid environment file <path>: <message>`.
- A missing directory gives an empty map. The [project scan](project-scan.md) fails instead when
  `keystoneqa.guard.environments-dir` was set explicitly and does not exist.

`Environments.name("qa.yml")` returns the environment name without the extension; `references.environment-parity`
uses it to compare against `references.local-environments`. Messages show the file as
`<environments dir name>/<file>`, for example `environments/uat.properties`.

## Checks

All methods return one message per problem. Feature problems are located at the feature line (line 1 when there is
none), or at the scenario, examples or step line where the code knows it.

| Check id | Method | Algorithm |
|---|---|---|
| `references.path-matches-service` | `pathMatchesService` | Inactive when `references.service-path-pattern` is blank. The pattern must match the whole relative feature path and group 1 is the folder. Folder and tag suffix are compared after lower-casing and removing everything but letters and digits. Reports a feature with the matching tag neither on the feature nor on every scenario, and every service tag (feature, scenario or examples) that names another folder. |
| `references.service-is-configured` | `serviceIsConfigured` | Collects service tags (prefix `references.service-tag-prefix`) from features, scenarios and examples, first occurrence located at its feature line. For each service: optional registry check, then `references.service-url-key` with `{service}` replaced by the raw tag suffix must exist in every environment file. |
| `references.personas-are-defined` | `personasAreDefined` | Runs `gherkin.persona-pattern` (group 1) over the expanded steps of every scenario, outlines expanded per example row; names still containing `<` are skipped. Each persona becomes a kebab-case id; every `references.persona-keys` template with `{persona}` replaced must exist in every environment file. |
| `references.resources-exist` | `resourcesExist` | Every extracted reference must be a regular file below the test resources or the features directory. |
| `references.no-orphan-resources` | `noOrphanResources` | Walks each `references.orphan-dirs` folder below the test resources (missing folders are skipped) and reports files whose path relative to the test resources is not among the extracted references. |
| `references.environment-parity` | `environmentParity` | The union of all keys; every file missing one is reported. In environments not listed in `references.local-environments`, every value containing `localhost` or `127.0.0.1` (case-insensitive, word boundaries) is reported. |
| `references.perf-sla-matches-simulation` | `perfSlaMatchesSimulation` | See below. |
| `references.tag-targets` | `tagTargets` | See below. |

### Resource references

`references(features, sources, patterns)` applies every `references.reference-patterns` regex to:

- background and scenario steps of every feature (text, data table cells and doc string);
- every examples row, cells joined by spaces (headers are not searched);
- every string literal token of the test sources, tokenised by [`JavaSource`](code-package.md).

The reference is group 1 when the pattern has a group that matched, else the whole match, with a leading
`classpath:` and leading slashes removed. The default pattern in
[`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) matches
`payloads/`, `schemas/` or `data/` paths ending in `.json`, `.xml`, `.csv`, `.yml`/`.yaml`, `.txt` or `.graphql`.
`resources-exist` and `no-orphan-resources` share this extraction, so a path built at run time is invisible to both.

### Performance SLAs

`perfSlaMatchesSimulation` treats as a simulation every top-level, non-abstract, non-interface class in
`architecture.packages.perf` whose simple name ends with `references.perf-simulation-suffix` or that is assignable to
one of `references.perf-simulation-base-classes`. Its id is the kebab-case simple name without the suffix
(`CheckoutLoadSimulation` → `checkout-load`). Then:

1. With no environment files at all, each simulation is reported (`no perf.<id>.sla.* keys - there are no environment
   files in ...`).
2. Otherwise each environment file must contain at least one key starting with `references.perf-sla-prefix` (with
   `{simulation}` replaced by the id).
3. Each key in the SLA namespace (the prefix up to `{simulation}`, `perf.` by default) whose next segment is not a
   known simulation id is reported.

The classes come from `ProjectScan.classesIfPresent()`, so a project without compiled test classes has no
simulations.

> [!WARNING]
> Contradiction: the [checks reference](../../docs/checks.md#reference-checks) says "A check whose input does not
> exist (no service tags, no environment files, no simulations) passes", and the
> [user guide](../../docs/user-guide.md#environments-services-and-personas) says every check passes while the
> convention is not used. `ReferenceChecks.perfSlaMatchesSimulation` reports every simulation when there are no
> environment files.

### Tag targets

`tagTargets` is inactive while `references.tag-target-list` is empty. It records the first location of every distinct
tag (feature, scenario, examples), indexes the compiled classes by simple name, then for each tag takes the first
entry whose `tag` regex matches the whole tag with a non-null group 1:

- `class-name`: the template with `{name}` (captured text) and `{Name}` (`pascal(name)`) expanded must be the simple
  name of a class whose package matches `in-package` (any package when blank);
- otherwise `resource`: the expanded path must be a regular file below the test resources or the features directory.

`KeystoneReferenceGuard` imports the compiled classes only when an entry uses `class-name`. See
[tag targets](../concepts/tag-targets.md).

### Service registry

`references.service-registry` names an enum on the test classpath. `KeystoneReferenceGuard` loads it without
initialising it, normalises each constant (`normalise`: lower case, `_` → `-`) and fails when the class is missing or
not an enum. `serviceIsConfigured` compares the normalised tag suffix against that set.

## Naming helpers

| Helper | Converts | Example |
|---|---|---|
| `kebab` | persona and class names to keys: splits lower-to-upper case boundaries, lower-cases, replaces runs of non-alphanumerics by `-` | `data provider admin` → `data-provider-admin`, `CheckoutLoad` → `checkout-load` |
| `pascal` | tag-target names to class names: splits on non-alphanumerics, capitalises each part | `onboarding-request` → `OnboardingRequest`, `userRoles` → `UserRoles` |
| `normalise` | service names for the registry | `USER_ROLES` → `user-roles` |

## See also

- [Reference guard](reference-guard.md)
- [Environments, services and personas](../concepts/environments-services-personas.md)
- [Tag targets](../concepts/tag-targets.md)
- [Gherkin package](gherkin-package.md)
- [Code package](code-package.md)
