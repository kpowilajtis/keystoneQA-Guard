---
title: Environments, services and personas
type: concept
summary: How the reference guard sees a project's environment files, service tags and personas, and the key conventions that link them.
sources:
  - docs/user-guide.md
  - docs/configuration.md
  - docs/checks.md
  - src/main/java/eu/keystoneqa/guard/references
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
  - CHANGELOG.md
updated: 2026-12-11
---

# Environments, services and personas

The [reference guard](../entities/reference-guard.md) assumes a test project that runs against several environments
(for example `local`, `qa`, `uat`), tests one or more services, and logs in as named personas. Environments are
committed files with one key/value set each; services appear in features as tags such as `@service_checkout`; personas
appear in step texts such as `Given the "buyer" is logged in`. The guard checks that these three stay consistent: each
tagged service and each persona has its keys in every environment, and the environments define the same keys. All
names and key templates are configurable in the `references` section of the [rules file](../entities/rules-file.md).

## Definition

| Term | What the guard reads | Default convention |
|---|---|---|
| Environment | One file per environment in `keystoneqa.guard.environments-dir` (default `src/test/resources/environments`): `<environment>.properties`, `.yml` or `.yaml`. The environment name is the file name without the extension. | `local` is the only environment allowed to point to `localhost` (`references.local-environments`). |
| Service | The part of a tag after `references.service-tag-prefix`, on a feature, scenario or examples block. | Prefix `@service_`; base URL key `service.{service}.base-url` (`references.service-url-key`). |
| Persona | Group 1 of `gherkin.persona-pattern` in a step, turned into kebab case. | Pattern `the "([^"]+)" (?:is logged in\|logs in)`; keys `[persona.{persona}.username]` (`references.persona-keys`). |
| Performance SLA | Keys starting with `references.perf-sla-prefix` for each simulation class. | `perf.{simulation}.sla.`, `{simulation}` being the kebab-case class name without `Simulation`. |

The [user guide](../../docs/user-guide.md#environments-services-and-personas) shows the same environment written both
ways:

```properties
service.checkout.base-url=https://checkout.qa.example.eu
persona.buyer.username=buyer@example.eu
perf.checkout-load.sla.p95-ms=800
```

```yaml
service:
  checkout:
    base-url: https://checkout.qa.example.eu
persona:
  buyer:
    username: buyer@example.eu
perf:
  checkout-load:
    sla:
      p95-ms: 800
```

YAML is flattened to dot-separated keys (list items as `key[0]`), so both files have the same three keys and a
project may mix formats. The guard only compares keys; values matter only for the localhost test. Secrets themselves
are not expected in these files: the checks reference says persona keys come from the files while "secrets themselves
come from the secret store".

## How the project uses it

| Check | Link it verifies |
|---|---|
| `references.service-is-configured` | Every service tag has its base URL key in every environment file; with `references.service-registry`, the service is also a constant of the named enum (lower case, `_` as `-`). |
| `references.path-matches-service` | Opt-in via `references.service-path-pattern`: a feature in a service folder carries that folder's service tag, and no other. Folder and tag are compared ignoring case and separators. |
| `references.personas-are-defined` | Every persona named in a step (outlines expanded per example row) has every `references.persona-keys` key in every environment file. |
| `references.environment-parity` | All environment files have the same keys; only local environments contain `localhost` or `127.0.0.1`. |
| `references.perf-sla-matches-simulation` | Every simulation has SLA keys in every environment file, and every SLA key belongs to a simulation. |

The implementation, including the matching rules and edge cases, is on the
[references package](../entities/references-package.md) page; the user-facing messages and fixes are in the
[checks reference](../../docs/checks.md#reference-checks).

### Conventions not used

The documentation states that each check passes while its convention is not used (no service tags, no environment
files, no simulations). This includes `references.perf-sla-matches-simulation`: without environment files it has
nothing to compare and passes, so SLAs kept elsewhere (Maven profiles, system properties) are not verified
([user guide](../../docs/user-guide.md#environments-services-and-personas),
[checks reference](../../docs/checks.md#reference-checks)); `ReferenceChecks.perfSlaMatchesSimulation` does the same.
Until 2026-12-11 that check reported every simulation when there were no environment files
([changelog](../../CHANGELOG.md#unreleased)). `path-matches-service` stays inactive until `service-path-pattern` is set. A missing default
environments directory gives no environment files; a directory configured explicitly with
`keystoneqa.guard.environments-dir` that does not exist fails the checks, so that a typo cannot disable them
([configuration reference](../../docs/configuration.md#base-properties)).

## Examples

- `@service_user_roles` on a feature in `features/user-roles/` satisfies `path-matches-service` with
  `service-path-pattern: '([^/]+)/.+'`, but `service-is-configured` looks for the key `service.user_roles.base-url`:
  the raw tag suffix is substituted into `{service}`.
- `Given the "data provider admin" is logged in` needs `persona.data-provider-admin.username` in every environment
  file.
- A class `CheckoutLoadSimulation` in `..perf..` needs at least one `perf.checkout-load.sla.*` key per environment
  file; `perf.search-load.sla.p95` without a `SearchLoadSimulation` is reported.

## See also

- [References package](../entities/references-package.md)
- [Reference guard](../entities/reference-guard.md)
- [Tag targets](tag-targets.md)
- [Tag taxonomy](tag-taxonomy.md)
- [Configuration reference summary](../sources/docs-configuration.md)
- [User guide summary](../sources/docs-user-guide.md)
