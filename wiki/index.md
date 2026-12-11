# Index

Every page of the wiki with its one-line summary. Agents read this first when answering a question; see the
[schema](AGENTS.md) for how pages are added. Counts: 23 entities, 18 concepts, 8 decisions, 11 gotchas, 2 questions, 14 sources.

## Start here

- [Overview](overview.md): What keystoneqa-guard is, how its parts fit together, and where to read next.

## Entities

### Guards

- [Feature guard](entities/feature-guard.md): KeystoneFeatureGuard runs the features.* and steps.* checks, keeping feature files and their step definitions consistent; contributed only when the project has feature files.
- [Gherkin guard](entities/gherkin-guard.md): KeystoneGherkinGuard runs the eight gherkin.* checks that keep feature files declarative, readable business documentation; contributed exactly when the feature guard is.
- [Reference guard](entities/reference-guard.md): KeystoneReferenceGuard runs the eight references.* checks that find service tags, personas, resources, environment keys, SLAs and tags pointing nowhere; contributed when the project has feature files or environment files.
- [Architecture guard](entities/architecture-guard.md): KeystoneArchitectureGuard applies eight ArchUnit design rules (architecture.*) to the compiled test classes; contributed when the project has compiled test classes.
- [Code guard](entities/code-guard.md): KeystoneCodeGuard runs the seven code.* checks on test-code conventions (forbidden APIs, naming per layer, TODO issue keys, hard-coded URLs and credentials, test order, assertion library); contributed exactly when the architecture guard is.

### Check implementations

- [Tags package](entities/tags-package.md): eu.keystoneqa.guard.tags validates the tag taxonomy (TagTaxonomy), reads tags per executable scenario with a line-based reader (GherkinTags) and offers ready-made feature checks (FeatureChecks).
- [Steps package](entities/steps-package.md): eu.keystoneqa.guard.steps implements the steps.* checks with one Cucumber dry-run (coverage, unused steps) and ArchUnit-based hygiene checks on the compiled step definitions.
- [Gherkin package](entities/gherkin-package.md): eu.keystoneqa.guard.gherkin parses feature files without Cucumber (GherkinFeature) and implements the eight gherkin.* quality checks (GherkinChecks).
- [References package](entities/references-package.md): eu.keystoneqa.guard.references reads the environment files (Environments) and implements the eight references.* cross-reference checks between features, resources, environment files and classes (ReferenceChecks).
- [Code package](entities/code-package.md): eu.keystoneqa.guard.code implements the code.* checks, with ArchUnit on compiled classes (CodeRules) and with a small Java tokenizer on the test sources (JavaSource, SourceChecks).
- [Architecture package](entities/architecture-package.md): eu.keystoneqa.guard.architecture holds KeystoneRules, the ArchUnit rules behind the architecture.* checks, also usable directly in a project's own ArchitectureTest.

### Engine and reports

- [Guard engine](entities/guard-engine.md): KeystoneGuardEngine, the JUnit Platform test engine with id keystoneqa-guards that the ServiceLoader finds and that turns guard groups and checks into test descriptors.
- [Guard settings](entities/guard-settings.md): GuardSettings, the base properties of the guards (on/off, rules resource, project directories, baseline, report directory) read from JUnit configuration parameters with Maven and Gradle conventions.
- [Project scan](entities/project-scan.md): ProjectScan reads the project's feature files, compiled test classes, test sources, environment files and the Cucumber dry-run at most once per run and shares them with all guards.
- [Surefire test filter](entities/surefire-test-filter.md): SurefireTestFilter applies the class part of Surefire's -Dtest pattern to the guard groups, so -Dtest=OrderTest leaves the guards out and -Dtest='OrderTest,Keystone*' keeps them.
- [Enforcement](entities/enforcement.md): Enforcement (engine) and GuardEnforcer (enforcement package) apply severity, suppressions and the baseline to a check's violations, write the report and pass, skip or fail the check's test.
- [Violation locator](entities/violation-locator.md): ViolationLocator finds the file and line a violation text is about, for the file links of the HTML report and the locations of the SARIF report.
- [Guard report](entities/guard-report.md): GuardReport writes the report directory (checks/*.json, report.md, report.html, report.sarif) and rebuilds the summaries from all JSON results after every check.
- [HTML report](entities/html-report.md): HtmlReport renders report.html, a self-contained page with the verdict, a ring chart, a bar per guard, one section per guard with its checks and violations, file links, status filters and search.
- [SARIF report](entities/sarif-report.md): SarifReport renders the new violations of every check that ran as a SARIF 2.1.0 log (report.sarif) with file, line and a line-independent fingerprint for code scanning tools.

### Configuration and files

- [Guard config](entities/guard-config.md): The eu.keystoneqa.guard.config package - GuardConfig and its records, which load keystoneqa-guards.yml over the shipped defaults, validate it strictly and derive the check ids and severities.
- [Rules file](entities/rules-file.md): keystoneqa-guards.yml - the project's YAML file on the test classpath that says what the guards check and how strictly, merged over the shipped defaults and read strictly.
- [Baseline file](entities/baseline-file.md): keystoneqa-guards-baseline.yml and the Baseline class - the generated, committed list of accepted violation keys per check, which may only shrink.

## Concepts

### Checks and results

- [Drift](concepts/drift.md): The slow decay of a test suite's conventions - tags, names, steps, layering, references - that reviews miss and the guards turn into failing checks.
- [Check](concepts/check.md): One rule of a guard, identified by an id such as features.tag-taxonomy; the id is derived from the YAML path of its severity and is used by suppressions, the baseline, the report and Surefire.
- [Severity](concepts/severity.md): Per-check setting fail (default), warn or off in keystoneqa-guards.yml that decides whether a check's problems fail the build, are only reported, or the check does not run.
- [Check status](concepts/check-status.md): The outcome of one check after enforcement - PASS, WARN, FAIL or OFF - and the CheckResult record that carries it with the classified violations and housekeeping problems.
- [Violation identity](concepts/violation-identity.md): The line-independent key of a violation - its text without line numbers and with whitespace collapsed - that the baseline stores, suppressions match and SARIF uses as fingerprint.
- [Check run pipeline](concepts/check-run-pipeline.md): End to end, how a guard check runs - engine discovery through ServiceLoader, test descriptors, project scan, the check, enforcement against severity, baseline and suppressions, the reports, and how the result surfaces in JUnit and Surefire.

### Debt

- [Baseline](concepts/baseline.md): The ratchet that lets a check be enforced on a suite that does not comply yet - existing violations are accepted, new ones fail, and fixed ones must leave the generated baseline, which can only shrink.
- [Suppressions](concepts/suppressions.md): Hand-written, reviewed exceptions in keystoneqa-guards.yml - check, match regex, reason, issue and until date - that accept specific violations until they expire; expired and unused ones fail the check.
- [Housekeeping problems](concepts/housekeeping-problems.md): Problems that are not violations - stale baseline entries, expired suppressions and unused suppressions - which fail a check under fail so the baseline and suppressions stay current.

### Tags and references

- [Tag taxonomy](concepts/tag-taxonomy.md): The project-defined set of allowed Gherkin tags, in groups with placement, cardinality, conditions and patterns, that features.tag-taxonomy enforces - no tag is built in; API, UI and mixed taxonomies are examples only.
- [Tag targets](concepts/tag-targets.md): Linking tag families to the code or resources they name - references.tag-targets checks that every tag of a configured family points to an existing class or test resource.
- [Environments, services and personas](concepts/environments-services-personas.md): How the reference guard sees a project's environment files, service tags and personas, and the key conventions that link them.

### Using the guards

- [Adoption](concepts/adoption.md): The documented five-step path for introducing the guards on an existing suite - measure with warn, fix the rules, freeze with a baseline, burn down, done when the baseline file is gone.
- [Team practices](concepts/team-practices.md): The documented working agreements around the guards - review the rules file like code, off is a team decision, fix over suppress over baseline, short expiries, remove stale entries, run mvn test before pushing.
- [Custom checks](concepts/custom-checks.md): How a project adds its own checks as ordinary JUnit tests from the public building blocks, and how GuardEnforcer gives them severity, baseline and report without touching the guards' configuration.
- [Guard ordering](concepts/guard-ordering.md): When the guards run relative to the project's own tests; in one Surefire execution in no fixed order by default, or first in their own execution or Gradle task.
- [CI integration](concepts/ci-integration.md): How consumer projects run the guards in CI; nothing to change for them to run, plus collecting the HTML, Markdown, SARIF and JUnit outputs.
- [Roadmap](concepts/roadmap.md): What is implemented and what is planned for the guards; four roadmap sections shipped as 28 checks, quarantine governance, configurable HTTP clients, API contract coverage, report trends and build-level rules still proposed.

## Decisions

- [Cucumber optional](decisions/cucumber-optional.md): Cucumber is an optional dependency confined to the steps package, so API-only projects stay free of it and projects with feature files bring their own.
- [Generic tagging](decisions/generic-tagging.md): The library ships no tag taxonomy and no built-in tag; every tag group, tag family and tag target is declared by the project, and the documented taxonomies are examples only.
- [Guards-first Surefire execution](decisions/guards-first-surefire-execution.md): To stop the build before the tests when a guard fails, the documented setup runs the guard engine in its own Surefire execution in process-test-classes, with its own reports directory, and excludes it from default-test.
- [Java 17 baseline](decisions/java-17-baseline.md): The library is compiled for Java 17 and requires Java 17 or newer, lowered from 21; raising it again would be a major release.
- [JUnit Platform engine](decisions/junit-platform-engine.md): The guards are delivered as a JUnit Platform test engine found through ServiceLoader, replacing the earlier guard test classes; a Maven plugin or goal remains an open roadmap question.
- [No network access](decisions/no-network-access.md): The guards make no network calls and need no secrets or running system; they read only the project's files, so they run anywhere mvn test runs.
- [Ratchet, not switch-off](decisions/ratchet-not-switch-off.md): New checks ship enabled at fail; projects adopt them with a generated baseline or with expiring suppressions rather than by switching them off, so existing debt is frozen and only new drift fails.
- [Self-contained HTML report](decisions/self-contained-html-report.md): report.html embeds its stylesheet, script, chart, logo and favicon and loads no fonts, so it opens offline, from a CI artifact and behind a firewall.

## Gotchas

- [Cucumber suite leaves out the guards](gotchas/cucumber-suite-leaves-out-guards.md): A @Suite runner with @IncludeEngines("cucumber") does not run the guards when started on its own, for example from the IDE; Surefire still runs them separately.
- [Failsafe runs the guards twice](gotchas/failsafe-runs-guards-twice.md): mvn verify runs the guards in Surefire and again in Failsafe, because both use every test engine on the classpath; switch them off for Failsafe.
- [Gradle 9 and no discovered tests](gotchas/gradle-9-no-discovered-tests.md): On Gradle 9 a guards-only test task fails when the guards are switched off, because the engine then discovers no tests; set failOnNoDiscoveredTests = false on that task.
- [Gradle ignores command-line properties](gotchas/gradle-ignores-command-line-properties.md): Gradle does not pass -D options of the build to the test JVM, so -Dkeystoneqa.guard.* has no effect until it is forwarded with systemProperty or set in junit-platform.properties.
- [Test selection in the guards-first setup](gotchas/guards-first-dtest-no-tests-matching.md): With the guards in their own Surefire execution, mvn test -Dtest=OrderTest fails with No tests matching pattern unless that execution sets failIfNoSpecifiedTests to false.
- [Invoker does not filter verify.groovy](gotchas/invoker-verify-not-filtered.md): maven-invoker substitutes @project.version@-style tokens in the integration-test POMs and settings, but not in verify.groovy, so expected values there must be literal.
- [JUnit Platform version mismatch](gotchas/junit-platform-version-mismatch.md): Without the JUnit BOM the guards' junit-platform-engine can differ from the project's Jupiter or Cucumber engine version, and tests fail at start with NoSuchMethodError or ClassNotFoundException.
- [Report shows stale check results](gotchas/report-shows-stale-check-results.md): The guard report is rebuilt from checks/*.json, which survive until mvn clean, so a check that did not run in this build still shows its old result.
- [Surefire checksum collision](gotchas/surefire-checksum-collision.md): In the guards-first setup Surefire skips default-test as already run, because include and exclude of the same engine give the same configuration checksum; a distinct reportsDirectory fixes it.
- [Surefire -Dtest with guard names only](gotchas/surefire-dtest-guard-names-only.md): mvn test -Dtest='Keystone*' runs nothing, because Surefire starts the test engines only when one of the project's own test classes matches -Dtest.
- [Unquoted tags in YAML](gotchas/yaml-unquoted-tags.md): YAML reserves @, so tags written unquoted in keystoneqa-guards.yml make the file invalid and every check fails with the same message; quote every tag.

## Questions

- [Run the guards before the tests](questions/run-guards-before-tests.md): Adding the dependency runs the guards alongside the tests in no fixed order; a separate Surefire execution or Gradle task runs them first.
- [Tagging UI tests](questions/tagging-ui-tests.md): How to design tags for UI (and mixed API and UI) suites, and which checks keep them honest.

## Sources

- [Changelog](sources/changelog.md): CHANGELOG.md in Keep a Changelog format; so far one Unreleased section with the engine, 28 new checks, continue-on-failure, the branded reports, Maven Central publishing, Java 17 and the rename from keystoneqa-testkit.
- [CI workflows](sources/ci-workflows.md): The three GitHub Actions workflows of the library; CI on a JDK matrix with a wiki lint job, CodeQL analysis kept as a build artifact, and the tag-triggered release to Maven Central with a GitHub release.
- [Community files](sources/community-files.md): CONTRIBUTING, SECURITY, CODE_OF_CONDUCT, NOTICE, LICENSE, the issue and pull request templates and the Dependabot configuration.
- [Checks reference (docs/checks.md)](sources/docs-checks.md): The user-facing catalogue of all 39 checks in five guards, with what each finds, why, sample violations and the fix.
- [Configuration reference (docs/configuration.md)](sources/docs-configuration.md): The configuration reference - base properties in junit-platform.properties and every key of keystoneqa-guards.yml, with defaults, merge rules, strict validation, the JSON Schema, suppressions and the check ids.
- [Development guide](sources/docs-development.md): The maintainers' guide; build commands and artifacts, project layout, dependency rules, test suites, adding a check, the versioning contract, releasing to Maven Central and CI.
- [Documentation index](sources/docs-index.md): The table of contents of docs/; one line per document with its audience, plus where to start for four typical situations.
- [Installation manual](sources/docs-installation.md): How to add keystoneqa-guard to a Maven or Gradle project, run the guards first, verify the setup, wire up IDE and CI, upgrade and uninstall.
- [Troubleshooting](sources/docs-troubleshooting.md): Symptom and message tables for guards that do not run, do not run first or run twice, rejected configuration, missing setup, surprising check results, baseline, suppressions and the report.
- [User guide (docs/user-guide.md)](sources/docs-user-guide.md): The user guide - concepts, quick starts, when the guards run, tag taxonomy design, layout, failures, baseline, suppressions, adoption, report, own checks and team practices.
- [Integration tests](sources/integration-tests.md): The five consumer projects in src/it that maven-invoker builds against the packaged jar; what each one sets up and what its verify.groovy asserts.
- [Plans](sources/plans.md): PLANS.md, the roadmap; rules for every new guard, the design record of the four implemented sections and the proposals for quarantine, API contract coverage, report trends, build-level rules and configurable HTTP clients for steps.
- [Pom](sources/pom.md): pom.xml; coordinates and versions, the minimal runtime dependency list with Cucumber optional, and the build plugins for enforcement, formatting, Javadoc, integration tests, SBOM and the release profile.
- [README](sources/readme.md): The repository front page; what the library does, the five guards, the three-step quick start and where the documentation lives.
