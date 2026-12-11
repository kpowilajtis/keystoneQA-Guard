---
title: No network access
type: decision
summary: The guards make no network calls and need no secrets or running system; they read only the project's files, so they run anywhere mvn test runs.
sources:
  - SECURITY.md
  - PLANS.md
  - CONTRIBUTING.md
  - CHANGELOG.md
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java
updated: 2026-12-09
---

# No network access

`keystoneqa-guard` makes no network calls. Its guards read the project's test sources, resources, configuration and
compiled classes, and write reports to the build directory; they need no secrets and no running system. The rule
applies to every existing and future guard.

## Context

- The guards run inside the consumer's test JVM on every `mvn test`, on developer machines and in CI
  ([guard engine](../entities/guard-engine.md)).
- The roadmap's rules for every new guard say: "**No environment needed.** Guards run under `mvn test` with no
  network access, no secrets and no running system", next to the requirement that a guard costs milliseconds
  ([PLANS.md](../../PLANS.md#rules-for-every-new-guard)).

## Decision

- [`SECURITY.md`](../../SECURITY.md#scope): "It makes no network calls and needs no secrets." The security scope is
  therefore the files the library reads (crafted feature, YAML or environment files) and the reports it writes.
- [`CONTRIBUTING.md`](../../CONTRIBUTING.md) repeats "no network or secrets" among the rules every check follows.
- Planned checks keep to it: the proposed API contract checks read OpenAPI specs from "local files or a path in a
  resource jar; no network" ([roadmap](../concepts/roadmap.md)).
- The HTML report is self-contained and "works offline" ([changelog](../sources/changelog.md),
  [self-contained HTML report](self-contained-html-report.md)).
- In `src/main`, `java.net` is used only for `java.net.URI`, to build relative links in the report
  ([`GuardReport.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java)); there is no HTTP client
  or socket.

## Consequences

- The guards behave the same on air-gapped build machines and in CI without credentials.
- Checks that compare tags with configuration (`references.*`) work on committed files, such as environment
  `.properties` or YAML files, never on a deployed environment
  ([environments, services and personas](../concepts/environments-services-personas.md)).
- The JSON Schema URL in the `yaml-language-server` comment is fetched by the editor, not by the library
  ([rules file](../entities/rules-file.md)).

## Alternatives

PLANS.md asks where OpenAPI specs should come from: committed copies, a resource jar per service release, or a
build-time download. A build-time download would sit outside the guards; the plan for the guards themselves says
"no network".

## See also

- [Community files](../sources/community-files.md)
- [Plans](../sources/plans.md)
- [Self-contained HTML report](self-contained-html-report.md)
