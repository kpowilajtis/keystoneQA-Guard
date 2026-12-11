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

