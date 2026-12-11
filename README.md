<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/brand/keystoneqa-guard-on-dark.svg">
  <img src="docs/images/brand/keystoneqa-guard-ink.svg" alt="keystoneQA Guard" height="56">
</picture>

# keystoneQA Guard

[![CI](https://github.com/keystoneqa/keystoneqa-guard/actions/workflows/ci.yml/badge.svg)](https://github.com/keystoneqa/keystoneqa-guard/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.kpowilajtis/keystoneqa-guard)](https://central.sonatype.com/artifact/io.github.kpowilajtis/keystoneqa-guard)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

`keystoneqa-guard` keeps JUnit 5 test projects, with or without Cucumber, from drifting. Add it as a test dependency
like any other library: its guards then run on every `mvn test` of the project, next to the project's own tests, and
fail the build on drift. No test class, runner or build plugin configuration is needed in the project.

| Guard (reported as) | Checks (id) | Finds |
|---|---|---|
| `KeystoneFeatureGuard` | `features.*` (2), `steps.*` (6) | features breaking the tag taxonomy; feature paths that are not kebab-case; undefined, ambiguous or unused steps (Cucumber dry-run with `cucumber.glue`); near-duplicate step expressions, regex expressions, misplaced parameter types, long step methods |
| `KeystoneGherkinGuard` | `gherkin.*` (8) | implementation details in steps (click, xpath, status codes); several `When` blocks; long scenarios and backgrounds; duplicate scenario names; poor outlines; features without description or scenarios; inconsistent capitalisation |
| `KeystoneReferenceGuard` | `references.*` (8) | service tags not matching the folder or the environment configuration; undefined personas; missing or orphaned payloads; environment files with different keys or `localhost` URLs; simulations without SLAs; tags whose page object, class or data file is missing |
| `KeystoneArchitectureGuard` | `architecture.*` (8) | static mutable state, `System.out`/`err`, `java.util.logging`, `Thread.sleep`; `..steps..` using RestAssured or a UI driver (Playwright, Selenium, Selenide); `..domain..` depending on `..steps..`; `..perf..` depending on steps or Cucumber |
| `KeystoneCodeGuard` | `code.*` (7) | forbidden APIs; classes outside their layer; TODOs without an issue; hard-coded URLs and credentials; ordered tests and static mutable collections; assertions outside the project's assertion library (AssertJ by default) |

The guards are a JUnit Platform test engine (`keystoneqa-guards`, registered through `ServiceLoader`), so Maven
Surefire, Gradle and IDEs pick them up the same way they pick up the Jupiter or Cucumber engine. A guard only runs
when the project has something it checks: an API-only project without feature files gets the architecture and code guards
(plus the reference guard when it has a `src/test/resources/environments` directory), and needs neither Cucumber nor
any configuration.

## Quick start

**1. Dependency** from Maven Central:

```xml
<dependency>
    <groupId>io.github.kpowilajtis</groupId>
    <artifactId>keystoneqa-guard</artifactId>
    <version>0.1.0</version>
    <scope>test</scope>
</dependency>
```

Requires Java 17+, JUnit 5.11+ (import `org.junit:junit-bom`) and Maven Surefire 3.x or Gradle `useJUnitPlatform()`.
Cucumber 7.x only for projects with feature files.

**2. Base properties** in `src/test/resources/junit-platform.properties`. API-only projects need none; Cucumber
projects declare their glue:

```properties
cucumber.glue=com.example.qa.steps
```

**3. Rules** in `src/test/resources/keystoneqa-guards.yml`. Optional for API-only projects; Cucumber projects declare
their tag taxonomy:

```yaml
# yaml-language-server: $schema=https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
tags:
  groups:
    layer: { tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
    suite: { tags: ["@smoke", "@regression"], min: 1, max: 1 }
```

Then run `mvn test`. The guards appear in the Maven output as `KeystoneFeatureGuard`, ... and in the IDE as
*keystoneQA Guard: features*, *gherkin*, *references*, *architecture* and *code*, and reports are written to
`target/keystoneqa-guards/` after every run, passed or failed: `report.html` to
read in a browser, `report.md` for pull request comments, and `report.sarif` for inline annotations in GitHub code
scanning and other SARIF tools.

![HTML report: the verdict "5 of 39 checks fail" with a ring chart of check results, a stacked bar per guard, and the Feature guard section with its failing checks and their violations](docs/images/html-report.png)

Every convention is configurable: tag groups and their rules, naming patterns, paths, forbidden APIs, the assertion
library, environment key patterns. The defaults are a starting point, not a requirement. Working examples are the
consumer projects in [`src/it`](src/it) (an API-only project, a compliant and a drifting Cucumber project), and the
[example taxonomies](docs/user-guide.md#example-taxonomies) for API, UI and mixed suites.

Existing suites adopt the guards without fixing everything first: a generated **baseline** accepts today's violations
and fails only on new ones, and reviewed, expiring **suppressions** document individual exceptions.

## Documentation

| | |
|---|---|
| [Installation manual](docs/installation.md) | Maven and Gradle setup, IDE, CI (GitHub Actions, GitLab), upgrading |
| [User guide](docs/user-guide.md) | Concepts, quick starts, tag taxonomy, baseline, suppressions, adoption, report |
| [Configuration reference](docs/configuration.md) | Every property and every key of `keystoneqa-guards.yml` |
| [Checks reference](docs/checks.md) | The 39 checks: what, why, how to fix |
| [Troubleshooting](docs/troubleshooting.md) | Symptoms and exact messages |
| [Development guide](docs/development.md) | Building, adding a check, releasing |

## Building

```
mvn verify                      # tests, Javadoc and consumer integration tests (JDK 17+, Maven 3.9+)
```

See the [development guide](docs/development.md). Changes are listed in [CHANGELOG.md](CHANGELOG.md), planned guards
in [PLANS.md](PLANS.md).

## Contributing

Bug reports, check proposals and pull requests are welcome: read [CONTRIBUTING.md](CONTRIBUTING.md) and the
[code of conduct](CODE_OF_CONDUCT.md). Report vulnerabilities privately, as described in [SECURITY.md](SECURITY.md).

## License

[Apache License 2.0](LICENSE). The keystoneQA names, logos and icons are brand assets and not covered by it; they
ship unmodified in the jar and in the generated reports. See [NOTICE](NOTICE).

