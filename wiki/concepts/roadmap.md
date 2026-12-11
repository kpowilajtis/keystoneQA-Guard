---
title: Roadmap
type: concept
summary: What is implemented and what is planned for the guards; four roadmap sections shipped as 28 checks, quarantine governance, configurable HTTP clients, API contract coverage, report trends and build-level rules still proposed.
sources:
  - PLANS.md
  - CHANGELOG.md
  - docs/development.md
updated: 2026-12-11
---

# Roadmap

The roadmap is the plan for guards beyond the first set (tag taxonomy, kebab-case feature paths, step coverage and
the architecture rules). It lives in [`PLANS.md`](../../PLANS.md) ([plans](../sources/plans.md)). Everything below
marked *proposed* is a plan, not something the library does.

## Definition

| § | Theme | Status | Where it lives now |
|---|---|---|---|
| 1 | Cross-reference consistency, `references.*` (8) | Implemented | [Reference guard](../entities/reference-guard.md) |
| 2 | Gherkin quality, `gherkin.*` (8) | Implemented | [Gherkin guard](../entities/gherkin-guard.md) |
| 3 | Quarantine and work-in-progress governance, `lifecycle.*` | Proposed | — |
| 4 | Step-definition hygiene, `steps.*` (5) | Implemented | [Feature guard](../entities/feature-guard.md) |
| 5 | Code conventions, `code.*` (7) | Implemented | [Code guard](../entities/code-guard.md) |
| 6 | API contract coverage, `contract.*` | Proposed | — |
| 7 | Report and feedback | SARIF implemented; the rest proposed | [SARIF report](../entities/sarif-report.md) |
| 8 | Outside keystoneqa-guard (build and platform) | Proposed, not part of the library | — |
| 9 | Configurable HTTP clients for steps | Proposed | [Architecture guard](../entities/architecture-guard.md) (RestAssured only today) |

The implemented sections add up to 28 checks, the number [`CHANGELOG.md`](../../CHANGELOG.md) also announces
([changelog](../sources/changelog.md)); with the 11 earlier ones that makes the 39 checks of the
[checks reference](../sources/docs-checks.md).

## How the project uses it

### Rules every new guard follows

From [PLANS.md](../../PLANS.md#rules-for-every-new-guard), repeated in `CONTRIBUTING.md` and the pull request
template ([community files](../sources/community-files.md)):

- configured in `keystoneqa-guards.yml`, with a severity and an id derived from the section
  ([check](check.md), [severity](severity.md));
- shipped as `fail`, adopted with a baseline or suppressions, not switched off
  ([ratchet, not switch-off](../decisions/ratchet-not-switch-off.md));
- line-independent violation messages ([violation identity](violation-identity.md));
- no network access, no secrets, no running system ([no network access](../decisions/no-network-access.md));
- fast: parse and scan once per run and share the result ([project scan](../entities/project-scan.md));
- tested with passing and failing fixtures and a negative run against a sample project.

When a check is added it is removed from `PLANS.md`, and the release is a minor one
([development guide](../sources/docs-development.md)).

### Proposed work, in the suggested order

1. **Quarantine governance (§3):** `@quarantine` needs an issue key and an `@until` date, a budget of quarantined
   scenarios, `@wip` rejected on the default branch, reasons on `@Disabled` and `@Ignore`, and a quarantine section in
   `report.md`.
2. **Configurable HTTP clients (§9):** `architecture.steps-do-not-call-http` covers RestAssured only; a planned
   `architecture.http-client-packages` list, defaulting to the RestAssured entries, would let projects add OkHttp, the
   JDK client, Apache HttpClient, Spring clients or Feign, with response types still allowed in steps. The same shape
   could later make the UI driver packages configurable.
3. **maven-enforcer rules and version alignment (§8)** in consumer POMs.
4. **OpenAPI coverage (§6):** `@endpoint_` tags mapped to operations of local OpenAPI specs (no network), coverage per
   service, stale schema copies, `@controller_` tags matching OpenAPI tags.
5. **Report trend and a Maven goal or CLI (§7)**, then a **project archetype (§8)**.

Also in §7 and §8: fix hints, baseline burn-down, secret scanning, CODEOWNERS for the rules file and baseline, a
review policy for guard-config changes, flaky-test tracking and grouped dependency updates.

> [!NOTE]
> Open question: PLANS.md leaves open where OpenAPI specs would come from, the form of a quarantine budget (absolute
> or percentage, per service or global), whether `@wip` on the default branch should fail by default, and whether a
> separate `keystoneqa-guards-maven-plugin` is worth having next to the engine
> ([JUnit Platform engine decision](../decisions/junit-platform-engine.md)).

## Examples

`gherkin.unique-scenario-names` shows how open questions are settled: PLANS.md asked whether project-wide uniqueness
should be the default; it shipped as opt-in with `gherkin.unique-scenario-names-scope: project`.


## See also

- [Plans](../sources/plans.md)
- [Changelog](../sources/changelog.md)
- [Check](check.md)
- [Custom checks](custom-checks.md)
