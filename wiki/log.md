# Log

Append-only timeline of the wiki, newest last. Format in the [schema](AGENTS.md#log-format).

## [2026-12-09] schema | Wiki created

Created the schema ([AGENTS.md](AGENTS.md)), the maintenance tool (`tools/wiki.py`: status, stamp, lint, search) and
the page map: sources, entities, concepts, decisions, gotchas, questions. Root `AGENTS.md` and `CLAUDE.md` point
agents to the wiki.

## [2026-12-09] ingest | Initial ingest of the whole repository

Ingested every raw source in scope: `README.md`, `CHANGELOG.md`, `PLANS.md`, the community files, all of `docs/`,
`pom.xml`, `src/main/`, `src/it/` and `.github/`. Created 77 pages plus [overview](overview.md) and [index](index.md).
Extra gotchas found in the docs: Failsafe runs the guards twice, Gradle ignores `-D` options, JUnit Platform version
mismatch, `-Dtest` with guard names only, Cucumber suite leaves out the guards, guards-first `-Dtest` with no
matching tests, unquoted tags in YAML, stale results in the report.

Contradictions recorded (documentation against code or against other documentation):

- "Has feature files": checks reference says the directory exists; the code also needs a `.feature` file in it
  ([Feature guard](entities/feature-guard.md)).
- Default test classes directory: checks reference gives only the Maven path; code and configuration reference
  switch to Gradle's ([Architecture guard](entities/architecture-guard.md), [GuardSettings](entities/guard-settings.md)).
- Guards of an API-only project: engine Javadoc says architecture only; the code adds the code guard, and the
  reference guard when environment files exist ([guard engine](entities/guard-engine.md)).
- No environment files: docs say every reference check passes; `perf-sla-matches-simulation` reports every
  simulation ([references package](entities/references-package.md)).
- Near-duplicate steps also strip punctuation; `code.todo-has-issue` messages have no `//`
  ([steps package](entities/steps-package.md), [code package](entities/code-package.md)).
- Reference guard shown with 7 tests in the user guide quick start and installation §7; it has 8.
- JSON schema: `warn` described as "report.md only"; arrays accept single values; `local-environments` described as
  properties files only ([GuardConfig](entities/guard-config.md)).
- Config `package-info` lists only four sections.
- Baseline with an unknown check id suggests regenerating, which validates first and so fails too (from reading the
  code, not verified by a run) ([baseline file](entities/baseline-file.md)).
- CHANGELOG counts 29 new checks; its list and PLANS count 28 ([changelog](sources/changelog.md)).
- Development guide says a missing `@param` fails the build; `pom.xml` sets doclint `-missing`.
- SBOM file name differs between the `pom.xml` comment and the development guide and release workflow.
- Reason for `junit-jupiter-api` differs between installation manual and `pom.xml` comment.
- Checks needing Cucumber: `pom.xml` comment says one, the docs and an integration test say two.
- CI matrix: CHANGELOG says JDK 17, 21 and 25 on Linux and Windows; `ci.yml` runs only JDK 21 on Windows.
- Troubleshooting refers to 401/403 entries in installation §12 that do not exist.

Open questions raised: whether 0.1.0 is published; why Java 21 was lowered to 17; why the guard test classes were
dropped for an engine and whether a Maven plugin will follow; alternatives to a self-contained report and to generic
tagging; whether violation keys from environment files carry line numbers; tag handling in non-English feature
files; whether tags named by planned checks will be settings.

## [2026-12-09] query | Tagging UI tests; running the guards before the tests

Filed two answers from earlier conversations: [Tagging UI tests](questions/tagging-ui-tests.md) and
[Run the guards before the tests](questions/run-guards-before-tests.md).

## [2026-12-09] ingest | Wiki integrated into the repository

The development guide gained a *Project wiki* section and lists `wiki/`, `AGENTS.md` and `CLAUDE.md` in its layout;
`CONTRIBUTING.md` points to the wiki; `ci.yml` has a *Wiki lint* job; `.gitignore` ignores `.obsidian/`. Updated
[development guide](sources/docs-development.md), [CI workflows](sources/ci-workflows.md) and
[community files](sources/community-files.md). Stamped all 106 raw sources.


## [2026-12-11] ingest | Pre-release pass: continue-on-failure, brand release 1.0, docs, CI and code

Ingested the 41 raw sources changed since 2026-12-09 (docs, CHANGELOG, PLANS, README, community files, CI
workflows, `pom.xml`, `src/main/`, `src/it/guards-first`, report assets including the new `logo.svg` and
`favicon.svg`).

Updated: [overview](overview.md); sources [changelog](sources/changelog.md), [CI workflows](sources/ci-workflows.md),
[community files](sources/community-files.md), [README](sources/readme.md), and the five `docs-*` pages
([configuration](sources/docs-configuration.md), [installation](sources/docs-installation.md),
[troubleshooting](sources/docs-troubleshooting.md), [user guide](sources/docs-user-guide.md),
[development](sources/docs-development.md)); entities [HTML report](entities/html-report.md),
[guard engine](entities/guard-engine.md); decisions [self-contained HTML report](decisions/self-contained-html-report.md),
[ratchet, not switch-off](decisions/ratchet-not-switch-off.md); concepts [roadmap](concepts/roadmap.md),
[check run pipeline](concepts/check-run-pipeline.md), [check status](concepts/check-status.md),
[severity](concepts/severity.md), [guard ordering](concepts/guard-ordering.md), [CI integration](concepts/ci-integration.md);
question [run the guards before the tests](questions/run-guards-before-tests.md). No pages created.

Contradictions removed: CHANGELOG "29 new checks" (now 28, matching PLANS).

Contradictions added:
- Report theme: the user guide says `report.html` follows the system setting; the code and CHANGELOG open it dark with a toggle.
- IDE test names: installation §8 shows class names; troubleshooting and the code show `keystoneQA Guard: features` etc.
- Surefire output names: troubleshooting expects display names; installation §7 and `guards-first/verify.groovy` show class names.
- Formatting on JDK 25: the development guide says CI checks it on every JDK; `ci.yml` skips Spotless on JDK 25.

Open questions raised: licence of the brand SVGs that `NOTICE` excludes from Apache-2.0 but the jar ships and
`report.html` inlines; why CodeQL results are kept as an artifact instead of uploaded to code scanning.

## [2026-12-11] ingest | Contradictions resolved in the sources

Ingested the 15 raw sources edited to resolve the recorded doc-versus-code contradictions: `CHANGELOG.md`, `NOTICE`,
`README.md`, `pom.xml`, `docs/checks.md`, `docs/configuration.md`, `docs/development.md`, `docs/installation.md`,
`docs/troubleshooting.md`, `docs/user-guide.md`, the `config` and `engine` package documentation, `GuardSettings.java`,
`KeystoneGuardEngine.java` and the JSON Schema. `NOTICE` now allows unmodified redistribution of the brand assets as
part of the product (jar) and of the generated reports; the README licence section mentions it; `pom.xml` packages
`LICENSE` and `NOTICE` into `META-INF` of the jar.

Updated: [overview](overview.md); sources [changelog](sources/changelog.md), [CI workflows](sources/ci-workflows.md),
[community files](sources/community-files.md), [pom](sources/pom.md), [README](sources/readme.md),
[checks](sources/docs-checks.md), [configuration](sources/docs-configuration.md),
[development](sources/docs-development.md), [installation](sources/docs-installation.md),
[troubleshooting](sources/docs-troubleshooting.md), [user guide](sources/docs-user-guide.md); entities
[architecture guard](entities/architecture-guard.md), [baseline file](entities/baseline-file.md),
[code guard](entities/code-guard.md), [code package](entities/code-package.md), [feature guard](entities/feature-guard.md),
[Gherkin guard](entities/gherkin-guard.md), [guard config](entities/guard-config.md),
[guard engine](entities/guard-engine.md), [guard settings](entities/guard-settings.md),
[HTML report](entities/html-report.md), [reference guard](entities/reference-guard.md),
[references package](entities/references-package.md), [steps package](entities/steps-package.md); concepts
[baseline](concepts/baseline.md), [CI integration](concepts/ci-integration.md),
[environments, services and personas](concepts/environments-services-personas.md), [severity](concepts/severity.md);
decisions [Cucumber optional](decisions/cucumber-optional.md),
[self-contained HTML report](decisions/self-contained-html-report.md). No pages created.

Contradictions removed (all resolved in the sources; none remain):
- Changelog CI matrix "Linux and Windows" vs `ci.yml` (Windows only JDK 21).
- Development guide formatting on JDK 25, doclint and missing `@param`, SBOM file name vs `pom.xml` / `ci.yml`.
- `pom.xml` comments on Cucumber (`steps.no-unused`), `junit-jupiter-api` and the SBOM vs the docs.
- Installation: `Tests run: 7` for the reference guard, `TestAbortedException` origin, IDE test names; troubleshooting
  "401/403" and the first "guards do not run" row; user guide §3 `Tests run: 7` and §12 report theme.
- Checks reference: "has feature files" (feature, Gherkin, reference guards), Gradle `test-classes` default,
  `perf-sla-matches-simulation` without environment files, near-duplicate normalisation, `code.todo-has-issue` sample.
- `KeystoneGuardEngine` Javadoc and README on what an API-only project gets; `GuardSettings` / engine package Javadoc
  defaults; config package section list; JSON Schema `warn` description; schema arrays vs single-value leniency.

Known limitation recorded (not a contradiction): unknown check ids make `baseline.update=true` fail with the same
error; user guide §9 and troubleshooting document the manual workaround ([baseline file](entities/baseline-file.md)).

Open questions resolved: brand-asset licensing (overview, HTML report, community files, changelog); "three reports"
vs four outputs (installation §9 now says four forms). Open questions kept: roadmap, violation-identity extensions,
generic tagging (2), Java 17 rationale, engine rationale, self-contained report alternatives, tag taxonomy on
non-English features, Invoker filtering, Surefire checksum detail, CodeQL artifact, README `0.1.0` publication.

## [2026-12-11] ingest | UI driver rule covers Selenium and Selenide

`architecture.steps-do-not-use-playwright` was renamed to `architecture.steps-do-not-use-ui-driver` and extended to
Selenium WebDriver and Selenide (`KeystoneRules.stepsDoNotUseUiDriver`, `UI_DRIVER_PACKAGES`); the
`no-thread-sleep` hint is driver-neutral. Updated [architecture guard](entities/architecture-guard.md),
[architecture package](entities/architecture-package.md), [drift](concepts/drift.md),
[tagging UI tests](questions/tagging-ui-tests.md) and [changelog](sources/changelog.md). No contradictions found.

## [2026-12-11] ingest | perf SLA without environment files, baseline regeneration drops unknown checks, HTTP client plan

Sources: `ReferenceChecks.java`, `Enforcement.java`, `docs/checks.md`, `docs/user-guide.md` (§6, §9),
`docs/troubleshooting.md`, `CHANGELOG.md`, `PLANS.md`.

- `references.perf-sla-matches-simulation` passes without environment files (nothing to compare; SLAs kept in Maven
  profiles or system properties are not verified) instead of reporting every simulation; it is no longer the exception
  to "a check whose input does not exist passes".
- `-Dkeystoneqa.guard.baseline.update=true` drops the baseline sections of unknown check ids with a warning; the
  normal run still fails with `Invalid <file>: unknown check(s) ...`. An invalid-YAML baseline still has to be deleted
  before it is regenerated. The known limitation recorded in the earlier entry today is resolved. Custom checks still
  must not use the guards' baseline file, since regeneration would drop their sections.
- PLANS.md §9 "Configurable HTTP clients for steps" (proposed; next after quarantine in the suggested order); the
  checks reference links it from `architecture.steps-do-not-call-http`.

Updated: [overview](overview.md), [baseline](concepts/baseline.md), [baseline file](entities/baseline-file.md),
[enforcement](entities/enforcement.md), [custom checks](concepts/custom-checks.md),
[environments, services and personas](concepts/environments-services-personas.md),
[references package](entities/references-package.md), [reference guard](entities/reference-guard.md),
[architecture guard](entities/architecture-guard.md), [architecture package](entities/architecture-package.md),
[roadmap](concepts/roadmap.md), [docs-checks](sources/docs-checks.md), [docs-user-guide](sources/docs-user-guide.md),
[docs-troubleshooting](sources/docs-troubleshooting.md), [changelog](sources/changelog.md), [plans](sources/plans.md),
[index](index.md). No contradictions found; no new open questions.