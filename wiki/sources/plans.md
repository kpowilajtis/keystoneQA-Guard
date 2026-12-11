---
title: Plans
type: source
summary: PLANS.md, the roadmap; rules for every new guard, the design record of the four implemented sections and the proposals for quarantine, API contract coverage, report trends, build-level rules and configurable HTTP clients for steps.
sources:
  - PLANS.md
updated: 2026-12-11
---

# Plans

[`PLANS.md`](../../PLANS.md) is the roadmap of guards for `keystoneqa-guard` beyond the first set. Sections 1, 2, 4
and 5 are implemented and kept as the design record; sections 3, 6, 7, 8 and 9 are proposals. The wiki's synthesis of
it is the [roadmap](../concepts/roadmap.md).

## Summary

- **Status:** cross-reference consistency (§1), Gherkin quality (§2), step-definition hygiene (§4) and code
  conventions (§5) are implemented as 28 checks in the `references`, `gherkin`, `steps` and `code` sections. The
  rest is proposed and not implemented.
- **[Rules for every new guard](../../PLANS.md#rules-for-every-new-guard):** configured in `keystoneqa-guards.yml`
  with a severity and a derived id; ship enabled (`fail`) and adopt with a baseline or suppressions rather than
  switching off ([ratchet, not switch-off](../decisions/ratchet-not-switch-off.md)); line-independent violations
  ([violation identity](../concepts/violation-identity.md)); no network access, no secrets, no running system
  ([no network access](../decisions/no-network-access.md)); fast, parsing and scanning once per run; tested with
  passing and failing fixtures.
- **§1 Cross-reference consistency (implemented):** the eight `references.*` checks
  ([reference guard](../entities/reference-guard.md)).
- **§2 Gherkin quality (implemented):** the eight `gherkin.*` checks ([Gherkin guard](../entities/gherkin-guard.md)).
- **§3 Quarantine and work-in-progress governance (proposed):** `lifecycle.*` checks requiring an issue and an expiry
  on `@quarantine`, a quarantine budget, no `@wip` on the default branch, reasons on `@Disabled`.
- **§4 Step-definition hygiene (implemented):** five `steps.*` checks ([feature guard](../entities/feature-guard.md)).
- **§5 Code conventions (implemented):** seven `code.*` checks ([code guard](../entities/code-guard.md)).
- **§6 API contract coverage (proposed):** `contract.*` checks mapping `@endpoint_` tags to OpenAPI operations from
  local specs, with no network.
- **§7 Report and feedback (partly done):** SARIF is implemented; trend, fix hints, baseline burn-down and a Maven goal
  or CLI are proposals.
- **§8 Outside keystoneqa-guard:** enforcer rules and version alignment in consumer POMs, secret scanning,
  CODEOWNERS for the rules file and baseline, a guard-config change policy, flaky-test tracking, dependency updates,
  and a project archetype.
- **§9 Configurable HTTP clients for steps (proposed):** `architecture.steps-do-not-call-http` covers RestAssured
  only (`io.restassured.RestAssured`, `io.restassured.specification..`, `io.restassured.builder..`), so projects using
  other clients are not protected. The plan: an `architecture.http-client-packages` list of ArchUnit package patterns
  or class names, defaulting to the RestAssured entries so the default behaviour does not change; documented entries
  for OkHttp, the JDK client, Apache HttpClient, Spring `WebClient`/`RestTemplate`/`RestClient` and Feign; response
  types stay allowed in steps; the same shape could later make `UI_DRIVER_PACKAGES` configurable (for example for
  Appium) ([architecture guard](../entities/architecture-guard.md)).
- **Suggested order** of the remaining work: quarantine (§3), configurable HTTP clients (§9), enforcer and version
  alignment (§8), OpenAPI coverage (§6), report trend and Maven goal (§7), then the archetype (§8).
- **Open questions** in the file: where OpenAPI specs come from, whether project-wide scenario-name uniqueness should
  be the default (implemented as opt-in), the shape of the quarantine budget, whether `@wip` on the default branch
  should fail in CI by default, and whether a separate Maven plugin is worth it.

## Key points

- The implemented sections describe the design, not always the shipped configuration. Examples: §1 speaks of
  `environments/*.properties` only, while the [changelog](changelog.md) adds YAML environment files; §1 sketches
  `resources.reference-patterns`, while troubleshooting names the shipped key `references.reference-patterns`; §5
  describes `code.assertions-library` as "AssertJ, plus Hamcrest inside RestAssured", while the changelog says it
  works with any assertion library and the defaults keep AssertJ. The checks and configuration references are the
  sources for the current behaviour ([checks reference](docs-checks.md),
  [configuration reference](docs-configuration.md)).
- The opening sentence ("the current set covers the tag taxonomy, kebab-case feature paths, step coverage and the
  architecture rules") describes the set before the four implemented sections; the status paragraph right after it
  is current.
- Adding a check means removing it from `PLANS.md` ([development guide](docs-development.md)).

## Pages fed

[Roadmap](../concepts/roadmap.md), [no network access](../decisions/no-network-access.md),
[ratchet, not switch-off](../decisions/ratchet-not-switch-off.md), [check](../concepts/check.md),
[architecture guard](../entities/architecture-guard.md).

## See also

- [Roadmap](../concepts/roadmap.md)
- [Changelog](changelog.md)
- [Community files](community-files.md)
