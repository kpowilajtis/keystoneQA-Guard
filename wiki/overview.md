---
title: Overview
type: overview
summary: What keystoneqa-guard is, how its parts fit together, and where to read next.
sources:
  - README.md
  - docs/user-guide.md
  - docs/checks.md
  - docs/development.md
  - src/main/java/eu/keystoneqa/guard
  - NOTICE
updated: 2026-12-11
---

# Overview

keystoneqa-guard is a Java 17 library that keeps JUnit 5 test projects, with or without Cucumber, from
[drifting](concepts/drift.md): tags that no longer follow the team's taxonomy, step definitions nobody uses,
scenarios that read like scripts, references to services or files that no longer exist, test code that breaks its
own layering. A project adds it as a test dependency and the guards run with its tests
([README](../README.md)).

## The shape of the system

```
keystoneqa-guards.yml ──► GuardConfig ─┐
base properties ────────► GuardSettings ┤
                                        ▼
JUnit Platform ──ServiceLoader──► KeystoneGuardEngine ──► guard groups ──► checks (one test each)
                                        │                                     │
                                  ProjectScan (features, classes,             ▼
                                  sources, environments, dry-run)       violations
                                                                              │
                         baseline file + suppressions ──► enforcement ◄───────┘
                                                              │
                                     PASS / WARN / FAIL / OFF ▼
                              target/keystoneqa-guards/ checks/*.json, report.md, report.html, report.sarif
```

1. **Delivery.** The guards are a [JUnit Platform engine](entities/guard-engine.md) with id `keystoneqa-guards`,
   registered through `ServiceLoader`, so Maven Surefire, Gradle and IDEs run them without any test class
   ([why](decisions/junit-platform-engine.md)).
2. **Configuration.** [Base properties](entities/guard-settings.md) say where the project's files are; the
   [rules file](entities/rules-file.md) `keystoneqa-guards.yml` holds the tag taxonomy, settings and
   [severities](concepts/severity.md), merged with defaults and strictly validated
   ([GuardConfig](entities/guard-config.md)).
3. **Guards and checks.** Five guards contribute 39 [checks](concepts/check.md), each a test of its own; a guard
   appears only when the project has what it inspects:

   | Guard | Checks | Looks at |
   |---|---|---|
   | [Feature guard](entities/feature-guard.md) | `features.*`, `steps.*` | Tags, feature paths, step definitions |
   | [Gherkin guard](entities/gherkin-guard.md) | `gherkin.*` | Style of scenarios |
   | [Reference guard](entities/reference-guard.md) | `references.*` | Services, personas, resources, environment keys, SLAs, tag targets |
   | [Architecture guard](entities/architecture-guard.md) | `architecture.*` | Compiled test code, with ArchUnit |
   | [Code guard](entities/code-guard.md) | `code.*` | Naming, hard-coded values, assertions in test sources |

   The implementations live in the [tags](entities/tags-package.md), [steps](entities/steps-package.md),
   [gherkin](entities/gherkin-package.md), [references](entities/references-package.md),
   [code](entities/code-package.md) and [architecture](entities/architecture-package.md) packages, which share one
   [project scan](entities/project-scan.md).
4. **Enforcement.** [Enforcement](entities/enforcement.md) turns violations into a
   [status](concepts/check-status.md): the [baseline](concepts/baseline.md) absorbs existing debt and only shrinks,
   [suppressions](concepts/suppressions.md) accept single violations with a reason and an expiry date, and
   [housekeeping problems](concepts/housekeeping-problems.md) keep both honest. This works because violation
   messages do not contain line numbers ([violation identity](concepts/violation-identity.md)).
5. **Reports.** After every check the [guard report](entities/guard-report.md) rewrites `report.md`, the
   self-contained [HTML report](entities/html-report.md) and a [SARIF report](entities/sarif-report.md) for code
   scanning. The whole flow is traced in [check run pipeline](concepts/check-run-pipeline.md).

## Principles that recur

- **Generic.** No tag, package name or convention is built in; each team describes its own in the rules file
  ([generic tagging](decisions/generic-tagging.md), [tag taxonomy](concepts/tag-taxonomy.md)).
- **Ratchet, don't switch off.** Debt is recorded, not ignored, so adoption on an existing suite is possible from day
  one ([decision](decisions/ratchet-not-switch-off.md), [adoption](concepts/adoption.md)).
- **Safe to add anywhere.** Cucumber is [optional](decisions/cucumber-optional.md), the library makes
  [no network calls](decisions/no-network-access.md), and Java 17 is the [minimum](decisions/java-17-baseline.md).
- **Deterministic and fast.** One scan per run, line-independent messages, stable reports.

## Running it in a build

By default the guards run in the same Surefire execution as the tests, in no guaranteed order; a separate
execution runs them first and stops the build before the tests ([guard ordering](concepts/guard-ordering.md),
[how-to](questions/run-guards-before-tests.md)). With `keystoneqa.guard.continue-on-failure=true` a failing check is
reported to JUnit as skipped, so the build and the tests go on while the reports keep it as `FAIL`
([guard settings](entities/guard-settings.md)). CI publishes the reports and uploads SARIF
([CI integration](concepts/ci-integration.md)). The [gotchas](index.md#gotchas) collect the traps found while
building this.

## Where the project is going

Plans 1, 2, 4 and 5 of [the roadmap](concepts/roadmap.md) are implemented; quarantine governance, API contract
coverage and report improvements are planned.

## Contradictions and open questions

The doc-versus-code contradictions that earlier ingests recorded were resolved in the sources; no contradiction is on
record at the moment. The known limitation recorded earlier is resolved: `-Dkeystoneqa.guard.baseline.update=true` now
drops the sections of unknown check ids with a warning instead of failing; only a baseline that is not valid YAML still
has to be deleted before it is regenerated ([baseline file](entities/baseline-file.md)). The keystoneQA brand assets are not under the Apache License, but
`NOTICE`, which ships in `META-INF` of the jar, allows their unmodified redistribution as part of the jar and of the
generated reports ([community files](sources/community-files.md), [HTML report](entities/html-report.md)). Gaps the
sources do not answer are recorded as open questions; `python wiki/tools/wiki.py search open question` lists them.

## See also

- [Index](index.md)
- [User guide source summary](sources/docs-user-guide.md)
- [Development guide source summary](sources/docs-development.md)
