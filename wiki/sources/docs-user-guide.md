---
title: User guide (docs/user-guide.md)
type: source
summary: The user guide - concepts, quick starts, when the guards run, tag taxonomy design, layout, failures, baseline, suppressions, adoption, report, own checks and team practices.
sources:
  - docs/user-guide.md
  - CHANGELOG.md
  - src/main/resources/META-INF/keystoneqa/report/report.js
updated: 2026-12-11
---

# User guide (docs/user-guide.md)

[`docs/user-guide.md`](../../docs/user-guide.md) is the main how-to of keystoneqa-guard. It explains what the guards
check, how to set them up for an API-only or a Cucumber project, and how a team lives with them every day: reading a
failure, choosing between fixing, suppressing and baselining, adopting the guards on an existing suite, reading the
report and writing project-specific checks. It assumes the library is installed (see the
[installation manual](docs-installation.md)).

## Summary

| Section | What it says | Main wiki pages |
|---|---|---|
| [1. Concepts](../../docs/user-guide.md#1-concepts) | Test suites [drift](../concepts/drift.md); guards turn conventions into checks. Glossary: guard, [check](../concepts/check.md), violation, [severity](../concepts/severity.md), [baseline](../concepts/baseline.md), [suppression](../concepts/suppressions.md), report, base properties, rules. Which guards run depends on what the project has. | [drift](../concepts/drift.md), [check](../concepts/check.md), [guard engine](../entities/guard-engine.md) |
| [2. Quick start: API-only project](../../docs/user-guide.md#2-quick-start-api-only-project) | Add the dependency and run `mvn test`; the architecture and code guards run with no configuration (8 and 7 checks), plus the reference guard when `src/test/resources/environments` exists. | [architecture guard](../entities/architecture-guard.md), [code guard](../entities/code-guard.md) |
| [3. Quick start: Cucumber project](../../docs/user-guide.md#3-quick-start-cucumber-project) | `cucumber.glue`, a tag taxonomy in `keystoneqa-guards.yml`, kebab-case feature paths; the `steps.*` checks use a Cucumber dry-run, so no environment is needed. The sample output shows 8 checks each for the feature, Gherkin, reference and architecture guards and 7 for the code guard. | [rules file](../entities/rules-file.md), [feature guard](../entities/feature-guard.md) |
| [4. When the guards run](../../docs/user-guide.md#4-when-the-guards-run) | Effect of `-Dtest`, `keystoneqa.guard.enabled`, IDE runs, `@Suite`, Failsafe; engine order is not guaranteed; tag filters do not narrow `steps.*`. | [guard ordering](../concepts/guard-ordering.md), [Surefire test filter](../entities/surefire-test-filter.md) |
| [5. Designing a tag taxonomy](../../docs/user-guide.md#5-designing-a-tag-taxonomy) | No tag is built in. Groups, `applies-to`, `min`/`max`, `required-if`/`allowed-if`, `pattern`, example taxonomies for API, UI and mixed suites, a worked example, linking tags to code, validation of the taxonomy. | [tag taxonomy](../concepts/tag-taxonomy.md), [tag targets](../concepts/tag-targets.md), [generic tagging](../decisions/generic-tagging.md) |
| [6. Project layout and architecture rules](../../docs/user-guide.md#6-project-layout-and-architecture-rules) | `..steps..`, `..domain..`, `..perf..` layers, a suggested layout, code conventions, environment files, services and personas. Without environment files the environment checks pass without verifying anything, including `references.perf-sla-matches-simulation`. | [architecture guard](../entities/architecture-guard.md), [environments, services and personas](../concepts/environments-services-personas.md) |
| [7. Reading a failure](../../docs/user-guide.md#7-reading-a-failure) | The assertion message: first line with check id, severity and report path; up to four sections of problems; one summary log line per check. | [check status](../concepts/check-status.md), [housekeeping problems](../concepts/housekeeping-problems.md) |
| [8. Dealing with violations](../../docs/user-guide.md#8-dealing-with-violations) | Fix, change the rules, suppress, baseline, warn, switch off - in that order. Precedence: suppressed > baselined > new. | [ratchet, not switch-off](../decisions/ratchet-not-switch-off.md) |
| [9. The baseline](../../docs/user-guide.md#9-the-baseline) | The ratchet: file, line-independent keys, regeneration with `-Dkeystoneqa.guard.baseline.update=true`, stale entries fail, never generate in CI. A baseline with an unknown check id fails every check; regenerating drops the unknown sections with a warning. A baseline that is not valid YAML is deleted, then regenerated. | [baseline](../concepts/baseline.md), [baseline file](../entities/baseline-file.md), [violation identity](../concepts/violation-identity.md) |
| [10. Suppressions](../../docs/user-guide.md#10-suppressions) | Hand-written, reviewed, expiring exceptions with `check`, `match`, `reason`, `issue`, `until`; expired and unused ones fail. | [suppressions](../concepts/suppressions.md) |
| [11. Adopting the guards](../../docs/user-guide.md#11-adopting-the-guards-on-an-existing-suite) | Measure (all `warn`), fix the rules, freeze (baseline), burn down, done when the baseline file is gone. | [adoption](../concepts/adoption.md) |
| [12. The guard report](../../docs/user-guide.md#12-the-guard-report) | `report.html` (self-contained: verdict, ring chart, *Checks per guard*, one section per guard with a side menu, filters and search, status never by colour alone, opens dark whatever the system setting, with a light/dark toggle remembered in `localStorage`, printed light), `report.md` (headed `# keystoneQA Guard report`), `report.sarif`, `checks/<id>.json`; status values; a check not run keeps its previous result. | [guard report](../entities/guard-report.md), [HTML report](../entities/html-report.md), [SARIF report](../entities/sarif-report.md) |
| [13. Writing your own checks](../../docs/user-guide.md#13-writing-your-own-checks) | The public building blocks and three examples; own check ids need their own baseline file. | [custom checks](../concepts/custom-checks.md) |
| [14. Team practices](../../docs/user-guide.md#14-team-practices) | Review the rules file like code, `off` is a team decision, short `until`, remove stale entries in the same merge request. | [team practices](../concepts/team-practices.md) |

## Key points

- **Two kinds of configuration.** *Base properties* say where things are (JUnit configuration parameters in
  `junit-platform.properties`); *rules* say what is checked (`src/test/resources/keystoneqa-guards.yml`). See
  [guard settings](../entities/guard-settings.md) and the [rules file](../entities/rules-file.md).
- **Guards are a test engine.** They run as the JUnit Platform engine `keystoneqa-guards`, next to Jupiter and
  Cucumber, so a project needs no test class or plugin configuration
  ([JUnit Platform engine decision](../decisions/junit-platform-engine.md)).
- **What runs depends on the project.** Compiled test classes bring the architecture and code guards; feature files
  bring the feature, Gherkin and reference guards; environment files alone bring the reference guard.
- **Violation handling order.** Fix, change the rules, suppress, baseline, warn, switch off. When several apply to one
  violation, a suppression wins over the baseline, and the baseline over "new".
- **No tag is built in.** Every tag in the guide (`@api`, `@smoke`, `@page_*`) is an example.
- **Product name.** Generated files carry the name *keystoneQA Guard*: the baseline header
  (`# keystoneQA Guard baseline: ...`) and the `report.md` title (`# keystoneQA Guard report`).

## Unknown check ids in the baseline

The guide says in [§9](../../docs/user-guide.md#9-the-baseline) that a baseline with an unknown check id fails every
check with a hint to regenerate it, and that regenerating drops the sections of unknown checks (with a warning in the
log) and records the current violations. Only a baseline that is not valid YAML cannot be regenerated: delete it, then
regenerate it ([baseline file](../entities/baseline-file.md)). Until 2026-12-11 the guide recorded this as a known
limitation, because the regeneration run failed with the same error.

## Pages fed

[drift](../concepts/drift.md), [check](../concepts/check.md), [severity](../concepts/severity.md),
[check status](../concepts/check-status.md), [violation identity](../concepts/violation-identity.md),
[baseline](../concepts/baseline.md), [baseline file](../entities/baseline-file.md),
[suppressions](../concepts/suppressions.md), [housekeeping problems](../concepts/housekeeping-problems.md),
[tag taxonomy](../concepts/tag-taxonomy.md), [tag targets](../concepts/tag-targets.md),
[adoption](../concepts/adoption.md), [custom checks](../concepts/custom-checks.md),
[team practices](../concepts/team-practices.md), [rules file](../entities/rules-file.md),
[generic tagging](../decisions/generic-tagging.md), [ratchet, not switch-off](../decisions/ratchet-not-switch-off.md).

## See also

- [Configuration reference (source)](docs-configuration.md)
- [Checks reference (source)](docs-checks.md)
- [Troubleshooting (source)](docs-troubleshooting.md)
