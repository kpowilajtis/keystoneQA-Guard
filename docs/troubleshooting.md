# Troubleshooting

Find the symptom or the exact message. Installation problems (artifact not found, JDK version, JUnit versions) are in
the [installation manual](installation.md#12-installation-problems). Maven Central needs no account or token.

## The guards do not run

| Symptom | Cause | Fix |
|---|---|---|
| No `Keystone*Guard` tests in the Maven output at all (in the IDE: no *keystoneQA Guard: ...* entries) | The dependency is missing in the module, or `keystoneqa.guard.enabled=false` is set somewhere (`junit-platform.properties`, `-D`, Surefire `configurationParameters`) | `mvn dependency:tree -Dincludes=eu.keystoneqa`; search for `keystoneqa.guard.enabled` |
| Only `KeystoneArchitectureGuard` and `KeystoneCodeGuard` run | No `.feature` file in `src/test/resources/features` and no `keystoneqa.guard.features-dir` set: the feature, Gherkin and reference guards are only contributed for projects with feature files (the reference guard also for projects with a `src/test/resources/environments` directory) | Expected for API-only projects. Otherwise set `keystoneqa.guard.features-dir` |
| Only `KeystoneFeatureGuard`, `KeystoneGherkinGuard` and `KeystoneReferenceGuard` run | No `target/test-classes`: the project has no compiled test code | Expected for feature-only modules |
| `mvn test -Dtest=OrderTest` runs no guard | `-Dtest` filters the guards like any test class | Add them: `-Dtest='OrderTest,Keystone*'` |
| `mvn test -Dtest='Keystone*'` runs nothing (`No tests were executed!` or no tests at all) | Surefire starts the test engines only when one of the project's own test classes matches `-Dtest` | Add a project test class to the pattern, or run plain `mvn test` |
| Running the Cucumber runner class in the IDE does not run the guards | A `@Suite` runs only the engines it includes | Expected. Add `@IncludeEngines({"cucumber", "keystoneqa-guards"})` if you want them in the suite ([user guide 4](user-guide.md#4-when-the-guards-run)) |
| Running a single test method in the IDE does not run the guards | Method selectors do not trigger the guards | Expected. Run the class, package or module |
| Gradle ignores `-Dkeystoneqa.guard...` | Gradle does not pass `-D` options of the build to the test JVM | Forward them in `tasks.test { systemProperty(...) }` ([installation 4](installation.md#4-add-the-dependency-gradle)) |

## The guards do not run first

| Symptom | Cause | Fix |
|---|---|---|
| The project's tests run although a guard fails, or before the guards | All engines share one Surefire execution; their order is not guaranteed and a failure does not stop the others | Give the guards their own Surefire execution ([installation 3.4](installation.md#34-run-the-guards-before-the-tests)) |
| With a separate guard execution, the project's tests no longer run: `Skipping execution of surefire because it has already been run for this configuration` | Surefire treats the guard execution and `default-test` as equal, because it does not tell `includeJUnit5Engines` from `excludeJUnit5Engines` | Give the guard execution its own `reportsDirectory` ([installation 3.4](installation.md#34-run-the-guards-before-the-tests)) |
| With a separate guard execution, `mvn test -Dtest=OrderTest` fails with `No tests matching pattern` | `-Dtest` deselects the guards, so the guard execution runs no test | Set `failIfNoSpecifiedTests` to `false` in the guard execution |

## The guards run twice

`mvn verify` runs them in Surefire and again in Failsafe, because both use all test engines on the classpath.
Switch them off for Failsafe ([installation 3.2](installation.md#32-failsafe)).

## The configuration is rejected

Every check fails with the same message when `keystoneqa-guards.yml` cannot be read. The message names the YAML path
or line.

| Message | Fix |
|---|---|
| `Invalid keystoneqa-guards.yml (line N): ... - YAML reserves @, quote tags: "@api"` | Quote every tag: `tags: ["@api", "@ui"]`, `required-if: ["@api"]` |
| `Invalid keystoneqa-guards.yml at <path>: unknown key 'x' (allowed: [...])` | Typo or wrong nesting. Compare with the allowed keys, or let the [schema](installation.md#8-ide-setup) validate the file in the IDE |
| `... 'error' is not a severity, use one of fail, warn, off` | Use `fail`, `warn` or `off`. `true` is not a severity |
| `Invalid keystoneqa-guards.yml (line N): ... Duplicate field ...` | The same key twice in one mapping, often two `groups:` or two `suppressions:` sections |
| `Invalid keystoneqa-guards.yml: the root must be a mapping of guard sections` | The file is a list or a scalar. Start with `tags:`, `features:`, ... |
| `Invalid keystoneqa-guards.yml at suppressions[N]: '<field>' is required` | Every suppression needs `check`, `match`, `reason`, `issue` and `until` |
| `Invalid keystoneqa-guards.yml at suppressions[N].check: unknown check 'x' (known: [...])` | Use one of the 39 [check ids](configuration.md#check-ids) |
| `Invalid keystoneqa-guards.yml at suppressions[N].match: invalid regex: ...` | `match` is a Java regex: escape `.`, `(`, `[`, `$` (`'Steps\.java'`). Use single quotes so YAML does not interpret `\` |
| `Invalid keystoneqa-guards.yml at suppressions[N].until: 'x' is not a date (yyyy-mm-dd)` | Write the date as `2026-06-30` |
| `Invalid tags section of keystoneqa-guards.yml: ...` | The taxonomy itself is inconsistent; the rest of the message says what. See [configuration, tags](configuration.md#tags) |
| `Projects with feature files must define their tag taxonomy in keystoneqa-guards.yml on the test classpath (src/test/resources)` | Create the file with a `tags.groups` section. If it exists, check that it is in `src/test/resources` and that resources are not filtered out of the build |

## Missing setup

| Message | Fix |
|---|---|
| `Declare the glue packages as cucumber.glue in src/test/resources/junit-platform.properties` | `cucumber.glue=com.example.steps` |
| `The step definition checks run Cucumber, which is not on the test classpath: add the test dependency io.cucumber:cucumber-java (7.x)` (`steps.coverage`, `steps.no-unused`) | Add `io.cucumber:cucumber-java` (test scope). The guards do not bring Cucumber themselves, so API-only projects stay free of it |
| `No feature files in <dir>, the directory configured as keystoneqa.guard.features-dir; fix the path or remove the parameter` | The configured directory does not exist. Relative paths are resolved against the module directory |
| `No compiled test classes in <dir>, the directory configured as keystoneqa.guard.test-classes; fix the path or remove the parameter` | Same for `keystoneqa.guard.test-classes` |
| `No directory <dir>, the directory configured as keystoneqa.guard.test-sources; fix the path or remove the parameter` | Same for `keystoneqa.guard.test-sources`, `keystoneqa.guard.test-resources` and `keystoneqa.guard.environments-dir` |

## Unexpected check results

**`steps.coverage` reports a step as undefined although it exists.**
The step class is not in a `cucumber.glue` package, or the expression does not match the text exactly (Cucumber
expressions are matched in full, including punctuation). Run the scenario in the IDE: Cucumber prints the same
result with a suggested snippet.

**`steps.coverage` fails with `Cucumber dry-run failed with exit status N (no undefined or ambiguous step reported) - see the console`.**
Cucumber itself failed: a Gherkin syntax error, an unknown parameter type, a hook or glue class that cannot be
loaded, or an empty `keystoneqa.guard.features` location. The cause is in the console output above the test result.

**`steps.coverage` finds nothing although some features are not run.**
Check `keystoneqa.guard.features`: the dry-run covers that location only (default `classpath:features`).

**`steps.no-unused` reports a step that a feature uses.**
The feature is outside `keystoneqa.guard.features` (the dry-run location), or the step text matches another
definition (then `steps.coverage` reports it as ambiguous). Steps used only by another repository need a suppression.

**`steps.max-length` or a `code.*` source check reports nothing.**
They read `keystoneqa.guard.test-sources` (default `src/test/java`). Set it when the test sources live elsewhere, for
example `src/it/java`.

**A `gherkin.*` check ignores a feature.**
Features with a `# language:` other than English are skipped; the checks rely on English keywords and phrases.

**`gherkin.banned-phrases` reports a legitimate word.**
Replace `gherkin.banned-phrase-list` in `keystoneqa-guards.yml` with the patterns you want (copy the defaults from the
[configuration reference](configuration.md#gherkin) and drop or narrow the pattern, for example with `\b` boundaries).

**A `references.*` check reports nothing.**
Each one passes while its convention is not used: no `@service_` tags, no files in
`keystoneqa.guard.environments-dir`, no simulations in `architecture.packages.perf`. Check the paths and the
[`references`](configuration.md#references) settings.

**`references.no-orphan-resources` reports a file that is used.**
The file is loaded with a computed path (`"payloads/" + name`), which the reference patterns cannot see. Reference
it literally, extend `references.reference-patterns`, or suppress it.

**An architecture rule reports nothing in a package that clearly breaks it.**
The rule only sees classes matching [`architecture.packages`](configuration.md#architecture). If your steps live in
`com.example.glue`, set `steps: "..glue.."`. A pattern that matches nothing makes the rule pass.

**An architecture rule reports classes from `src/main/java`.**
It does not: only `keystoneqa.guard.test-classes` is analysed. Check whether the classes are in fact compiled into
the test output (for example by a build helper plugin).

**A tag violation names `Scenario 'x [Examples: y]'`.**
Each `Examples` block of a `Scenario Outline` is its own executable scenario with its own tags. Tags on the
`Examples` line count for that block only.

## Baseline and suppressions

**`N baseline entr(ies) no longer occur - remove them from keystoneqa-guards-baseline.yml`.**
Good news: debt was fixed. Remove the listed entries, or regenerate the file and commit it:
`mvn test -Dkeystoneqa.guard.baseline.update=true`.

**After regenerating, the baseline contains violations I meant to fix.**
`baseline.update` accepts everything that is found. Review the diff of `keystoneqa-guards-baseline.yml` before
committing it, like any other change.

**`Invalid <baseline file>: unknown check(s) [...]`.**
The baseline contains a check id that does not exist (a typo, or an id from a newer or older version). Regenerate with
`mvn test -Dkeystoneqa.guard.baseline.update=true`: the sections of unknown checks are dropped (logged as a warning)
and the current violations are recorded under the current ids. Review the diff. When the file is not valid YAML
(`Invalid <baseline file>: ...`), delete it first, then regenerate.

**A violation is still reported although I added a suppression.**
- `until` is in the past: the suppression is expired and no longer applies (`N suppression(s) expired`).
- `match` does not find the violation key. The key is the violation text **without line numbers**
  (`pay-order.feature:6` becomes `pay-order.feature`) and with whitespace collapsed. Copy a part of the message, and
  escape regex characters.
- `check` names a different check. The id is in the first line of the failure.

**`N suppression(s) match nothing - remove them from keystoneqa-guards.yml`.**
The suppressed violation was fixed (or the `match` never matched). Remove the suppression.

**A violation is both baselined and suppressed.**
The suppression wins; the violation is reported as suppressed, and the baseline entry is not stale.

## The report

**The report shows a check I did not run.**
The report is built from `checks/*.json`, which survive until `mvn clean`. A check that did not run in this build
keeps its old result. Compare the *Evaluated* column, or run `mvn clean test`.

**Where is the report?**
`target/keystoneqa-guards/report.html` (Maven), `build/keystoneqa-guards/report.html` (Gradle), or
`keystoneqa.guard.report-dir`. The failure message prints the absolute path.

## Still stuck

1. Look for the summary line each check logs through SLF4J (`<check>: STATUS (severity x) - n new, ...`). It is
   visible when the project has an SLF4J binding, such as Logback, on the test classpath.
2. Run the module or test package in the IDE; the guards appear as *keystoneQA Guard: features*, *gherkin*,
   *references*, *architecture* and *code* (their display names; Maven prints the class names, such as
   `KeystoneFeatureGuard`) with one test per check.
3. Open an [issue](https://github.com/keystoneqa/keystoneqa-guard/issues/new/choose) with the library version,
   the full message, `junit-platform.properties` and `keystoneqa-guards.yml`, or ask in
   [Discussions](https://github.com/keystoneqa/keystoneqa-guard/discussions).
