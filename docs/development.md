# Development guide

For maintainers of `keystoneqa-guard`. Users of the library start with the [installation manual](installation.md).

## Requirements

- JDK 17+ (the library targets Java 17; CI also builds on 21 and 25)
- Maven 3.9+ (`maven-enforcer-plugin` checks both)
- Publishing is done by GitHub Actions; see [Releasing](#releasing)

## Build

```
mvn spotless:apply              # format (palantir-java-format; `mvn verify` fails on unformatted code, except on JDK 25, see CI)
mvn verify                      # unit, engine and architecture tests, Javadoc, consumer integration tests
mvn verify -Dinvoker.skip       # the same without the integration tests (faster)
mvn verify "-Dinvoker.test=api-only"   # one integration test
mvn install -DskipTests         # install a snapshot locally to try it in another project
```

The build produces:

| Artifact | Notes |
|---|---|
| `keystoneqa-guard-<version>.jar` | Reproducible (`project.build.outputTimestamp`). Manifest: `Automatic-Module-Name: eu.keystoneqa.guard`, `Implementation-Version` (reported by the engine to the JUnit Platform) |
| `-sources.jar` | `maven-source-plugin` |
| `-javadoc.jar` | `maven-javadoc-plugin` with doclint `all,-missing`: broken Javadoc (a bad `{@link}`, malformed HTML) fails the build; missing Javadoc, such as a missing `@param`, does not |
| `-cyclonedx.json` | CycloneDX software bill of materials of the runtime dependencies. The build writes `target/bom.json` (the plugin's default name); it is attached with the classifier `cyclonedx` and published as `keystoneqa-guard-<version>-cyclonedx.json` |

## Project layout

```
pom.xml
src/main/java/eu/keystoneqa/guard/
  config/        keystoneqa-guards.yml model: GuardConfig (load, merge, validate), section records, Severity
  enforcement/   GuardEnforcer (severity, baseline, suppressions), Baseline, GuardReport (Markdown, JSON),
                 HtmlReport, SarifReport, CheckResult
  engine/        KeystoneGuardEngine (JUnit TestEngine), GuardGroup implementations, GuardSettings, ProjectScan
                 (shared, cached features, classes, sources, environments, dry-run), SurefireTestFilter,
                 ViolationLocator (file and line of a violation, for SARIF)
  tags/          GherkinTags (parser), TagTaxonomy, FeatureChecks
  gherkin/       GherkinFeature (parser: backgrounds, rules, outlines, tables, doc strings), GherkinChecks
  steps/         StepDefinitionCoverage, StepDryRun, StepIssueCollector, StepUsageCollector - the only package that
                 may use Cucumber; StepHygiene (checks on compiled step definitions)
  references/    Environments (.properties and flattened .yml/.yaml files), ReferenceChecks
  code/          JavaSource (lexer), SourceChecks (source checks), CodeRules (ArchUnit-based checks)
  architecture/  KeystoneRules (ArchUnit rules)
src/main/resources/
  META-INF/services/org.junit.platform.engine.TestEngine   engine registration
  META-INF/keystoneqa/guards-defaults.yml                  defaults merged under every project file
  META-INF/keystoneqa/keystoneqa-guards.schema.json        JSON Schema of keystoneqa-guards.yml
src/test/java/                 unit and engine tests
src/test/resources/fixtures/   small consumer projects run by KeystoneGuardEngineTest
src/it/                        consumer projects built by maven-invoker-plugin
docs/                          user documentation
wiki/                          LLM-maintained project wiki, see "Project wiki" below
AGENTS.md, CLAUDE.md           instructions for coding agents
.github/                       CI, release, CodeQL and Dependabot workflows; issue and pull request templates
PLANS.md                       proposed guards
CHANGELOG.md                   Keep a Changelog
CONTRIBUTING.md, SECURITY.md, CODE_OF_CONDUCT.md, LICENSE (Apache-2.0), NOTICE
```

### Dependency rules

- Cucumber is an `optional` dependency: it must never reach an API-only consumer. Only `eu.keystoneqa.guard.steps`
  may reference `io.cucumber`, and `ProjectScan.dryRun()` checks for Cucumber with `Class.forName` before calling it.
  `ModuleArchitectureTest` enforces the package rule.
- No logging backend, no AssertJ, no `archunit-junit5` in compile scope: consumers choose those. The `api-only`
  integration test asserts the resulting classpath.
- The engine must not fail discovery. Problems (invalid configuration, missing Cucumber) are reported as failing
  checks, never as an engine error that would hide the project's own tests.

## Tests

| Test | Covers |
|---|---|
| `GuardConfigTest` | Loading, merging with the defaults, strict validation and its messages |
| `GuardConfigSchemaTest` | The JSON Schema and the config records describe the same keys |
| `TagTaxonomyRulesTest` | Taxonomy validation, counting, placement, `required-if`, `allowed-if`, patterns |
| `GuardEnforcerTest` | Severity, baseline, suppressions, precedence, keys without line numbers |
| `BaselineAndReportTest` | Baseline file format, update, Markdown and SARIF report rendering |
| `SurefireTestFilterTest` | Interpretation of `-Dtest` patterns |
| `KeystoneGuardEngineTest` | The engine end to end on `src/test/resources/fixtures` (compliant and drifting projects) |
| `GherkinChecksTest`, `StepHygieneTest`, `ReferenceChecksTest`, `SourceChecksTest`, `CodeRulesTest` | The checks of each package on small inputs |
| `ModuleArchitectureTest` | The library's own architecture (Cucumber only in `steps`) |

### Integration tests (`src/it`)

`maven-invoker-plugin` installs the packaged jar into a local repository under `target/` and builds real consumer
projects against it, each in `target/it/<project>` with its `build.log`. A `verify.groovy` (or `invoker.properties`)
per project states the expected outcome.

| Project | Proves |
|---|---|
| `api-only` | JUnit only, no configuration: only the architecture and code guards run; no Cucumber, AssertJ or logging backend on the classpath |
| `cucumber-compliant` | A compliant Cucumber project passes all 39 checks next to its own Cucumber suite |
| `cucumber-drifting` | Drift fails the build with the documented messages; the SARIF report points at the right files; `-Dtest=OrderTest` and `-Dkeystoneqa.guard.enabled=false` run without the guards |
| `guards-first` | A separate Surefire execution runs the guards before `default-test`: a failing guard stops the build before the project's tests start; with passing guards or `-Dtest=OrderTest`, `default-test` still runs |
| `features-without-cucumber` | Feature files without Cucumber fail `steps.coverage` and `steps.no-unused` with a clear message; the other checks run |

When a change affects what a consumer sees (messages, which checks run, classpath), extend or add an integration
test. When an integration test fails, read `target/it/<project>/build.log`.

## Adding a check

A check is one severity in `keystoneqa-guards.yml`, one test in the engine, and one entry in the report. To add a
check to an existing section, or a new section:

1. **Configuration record.** Add a `Severity` component to the section record in `eu.keystoneqa.guard.config`
   (for example `FeaturesConfig`), or create a new section record and add it to `GuardConfig` and to
   `GuardConfig.checks()` (`addSeverities(checks, "<section>", <record>)`). The check id is derived:
   `<section>.<kebab-case component name>`, for example `singleWhen` in section `gherkin` becomes
   `gherkin.single-when`.
2. **Defaults.** Add the severity to `META-INF/keystoneqa/guards-defaults.yml`. New checks default to `fail`
   (see `PLANS.md`); projects adopt them with a baseline.
3. **Schema.** Add the key, with a `description`, to `keystoneqa-guards.schema.json`. `GuardConfigSchemaTest` fails
   until schema and records match.
4. **Implementation.** Write the check as a function that returns violations, one `String` each. A violation names
   the location and the problem, and must stay stable when unrelated lines change: line numbers in
   `file.ext:N` are removed from the key, other changing details (counters, timestamps, hash codes) must not appear.
   Put reusable logic in a public class of the matching package, with Javadoc, so projects can use it too.
5. **Engine.** Add the check to a `GuardGroup` in `eu.keystoneqa.guard.engine` (`checks()` and `run()`), or create a
   group and register it in `KeystoneGuardEngine.groups()`. `run` passes the violations to
   `Enforcement.enforce(settings, checkId, () -> violations)`, which applies severity, baseline and suppressions,
   writes the report and fails or aborts the test. Implement `applies()` so the group contributes nothing to projects
   it does not concern.
6. **Tests.** Unit-test the check with passing and failing input. Extend the fixtures of `KeystoneGuardEngineTest`.
   Add or extend an `src/it` project when consumers see something new.
7. **Documentation.** Add the check to [checks.md](checks.md) (what, why, example message, fix), to the check tables
   in [configuration.md](configuration.md#check-ids) and the root `README.md`, and to `CHANGELOG.md`. Remove it from
   `PLANS.md`.

Adding a check is a minor release: existing projects get a new failing check if they have violations. Say so in the
changelog, with the baseline command.

## Versioning and compatibility

[Semantic Versioning](https://semver.org). The public contract is:

- the Maven coordinates and the engine id `keystoneqa-guards`;
- the base property names (`keystoneqa.guard.*`) and their defaults;
- the keys and values of `keystoneqa-guards.yml`, and the check ids;
- the baseline file format and the violation keys stored in it (changing a message changes its key, so existing
  baselines become stale);
- the report formats: the `checks/<check>.json` fields and the SARIF rule ids and fingerprints (`report.html` and
  `report.md` are for humans and may change in any release);
- the public Java API (`eu.keystoneqa.guard.config`, `enforcement`, `tags`, `gherkin`, `steps`, `references`, `code`,
  `architecture`). The `engine` package is internal.

| Change | Version |
|---|---|
| Bug fix, better message without changing its key, documentation | patch |
| New check, new optional key, new API | minor |
| Renamed or removed key, property or check id; changed default severity to stricter; changed violation keys of an existing check; Java or JUnit baseline raised | major |

**Before 1.0.** The `0.x` releases are for early adopters: minor versions may contain breaking changes, and they are
always listed under *Changed* or *Removed* in the changelog. From `1.0.0` on, the table above applies strictly, and a
key or check that will be removed is deprecated (it still works and logs a warning) for at least one minor release
first.

**Supported platforms.** Java 17+, JUnit Platform 1.11+ (JUnit 5.11+), Cucumber 7.x, Maven Surefire 3.x, Gradle with
`useJUnitPlatform()`. Raising one of these minimums is a major release.

## Releasing

Releases are published to Maven Central by [`.github/workflows/release.yml`](../.github/workflows/release.yml) when
a version tag is pushed.

**One-time setup** (repository owner):

1. Register the namespace `io.github.kpowilajtis` on the [Central Portal](https://central.sonatype.com) and verify it (GitHub
   `TXT` record on `keystoneqa.eu`). Alternatively use the namespace `io.github.<user or org>`, which GitHub
   verifies, and change the `groupId` in `pom.xml` and the docs.
2. Generate a user token on the Central Portal (*Account > Generate User Token*).
3. Create a GPG key for signing and publish its public key:
   ```
   gpg --quick-generate-key "keystoneQA Guard Releases <releases@example.org>" rsa4096 sign 2y
   gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
   gpg --armor --export-secret-keys <KEY_ID>        # value of GPG_PRIVATE_KEY
   ```
4. In the GitHub repository, create the environment `maven-central` (optionally with required reviewers) and add the
   secrets `CENTRAL_USERNAME`, `CENTRAL_TOKEN` (the user token), `GPG_PRIVATE_KEY` and `GPG_PASSPHRASE`.

**Each release:**

1. Make sure `main` is green.
2. Set the version:
   ```
   mvn versions:set -DnewVersion=0.2.0 -DgenerateBackupPoms=false
   ```
   Check that `project.build.outputTimestamp` in `pom.xml` was updated too (recent versions of
   `versions-maven-plugin` do it); otherwise set it to the current UTC time.
3. In `CHANGELOG.md`, move the `[Unreleased]` entries under `## [0.2.0] - <date>`.
4. Commit and tag:
   ```
   git commit -am "Release 0.2.0"
   git tag v0.2.0
   git push --follow-tags
   ```
5. The release workflow checks that the tag equals the POM version, runs `mvn -P release deploy` (build, tests,
   GPG signatures, upload to the Central Portal, wait until published) and creates a GitHub release with the jar,
   sources and SBOM. Artifacts appear on Maven Central within about 30 minutes.
6. Set the next development version:
   ```
   mvn versions:set -DnewVersion=0.3.0-SNAPSHOT -DgenerateBackupPoms=false
   git commit -am "Prepare 0.3.0" && git push
   ```

The JSON Schema is served from the repository: projects reference
`https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json`,
or replace `main` with a release tag to pin it.

To try the release profile locally without publishing: `mvn -P release verify` (needs a local GPG key), or
`mvn -P release verify -Dgpg.skip`.

For a major release, add an upgrade section to the release notes and to
[installation, upgrading](installation.md#10-upgrading).

## CI (`.github/workflows`)

| Workflow | When | What |
|---|---|---|
| `ci.yml` | Pushes to `main`, pull requests | `mvn verify` on JDK 17, 21 and 25 (Ubuntu) and JDK 21 (Windows): tests, Javadoc, SBOM, integration tests, and formatting on every JDK except 25 (`-Dspotless.check.skip=true`, because the current Palantir formatter uses javac internals that changed in JDK 25). On failure it keeps the integration-test logs and reports as an artifact. A second job lints the wiki (`python wiki/tools/wiki.py lint`) |
| `release.yml` | Tags `v<major>.<minor>.<patch>` | Checks tag = POM version, publishes to Maven Central, creates the GitHub release |
| `codeql.yml` | Pushes to `main`, pull requests, weekly | CodeQL security analysis of the Java code |
| `dependabot.yml` | Weekly | Grouped updates for Maven dependencies, plugins and GitHub Actions; JUnit and Cucumber majors are ignored |

Recommended repository settings: protect `main` (pull requests, required `CI` checks), enable secret scanning with
push protection, private vulnerability reporting, and Discussions.

## Project wiki

[`wiki/`](../wiki/index.md) is a knowledge base about this repository that an LLM agent writes and maintains, after
the [LLM wiki pattern](https://gist.github.com/karpathy/442a6bf555914893e9891c11519de94f): an overview, one page per
guard, component, concept, design decision and known trap, and a record of places where the documentation and the
code disagree. This repository is its source; the wiki never changes it.

- Read [`wiki/index.md`](../wiki/index.md) to find your way around before changing code.
- [`wiki/AGENTS.md`](../wiki/AGENTS.md) is the schema: page format and the ingest, query and lint workflows. Ask your
  agent to follow it; edit pages by hand only to fix something small.
- `python wiki/tools/wiki.py status` lists sources changed since the wiki last ingested them; after a change that
  alters documented behaviour, ingest them in the same pull request.
- CI runs `python wiki/tools/wiki.py lint` (Python 3.9 or later): broken links or a page missing from the index fail
  the build; out-of-date pages are reported as warnings.

## Code conventions

- Formatting: palantir-java-format via Spotless; `.editorconfig` for other files (LF, 2-space YAML/JSON/feature).
- Every public type and method has Javadoc. Doclint (`all,-missing`) only fails the build on broken Javadoc, so
  missing Javadoc is caught in review, not by the build.
- Messages are user documentation: they say what is wrong, where, and what to do, and they are covered by tests.
  When a message changes, update [troubleshooting.md](troubleshooting.md) and [checks.md](checks.md).
- Records for configuration and values; no mutable static state (the library obeys its own rules).

