# Installation manual

This manual explains how to add `keystoneqa-guard` to a test project and check that it works. To configure the guards
and work with them day to day, continue with the [user guide](user-guide.md).

- [1. Prerequisites](#1-prerequisites)
- [2. Get the artifact](#2-get-the-artifact)
- [3. Add the dependency (Maven)](#3-add-the-dependency-maven)
- [4. Add the dependency (Gradle)](#4-add-the-dependency-gradle)
- [5. Base properties](#5-base-properties)
- [6. Rules file](#6-rules-file)
- [7. Verify the installation](#7-verify-the-installation)
- [8. IDE setup](#8-ide-setup)
- [9. CI pipeline](#9-ci-pipeline)
- [10. Upgrading](#10-upgrading)
- [11. Disabling and uninstalling](#11-disabling-and-uninstalling)
- [12. Installation problems](#12-installation-problems)

## 1. Prerequisites

| Requirement | Version | Notes |
|---|---|---|
| JDK | 17 or newer | The library is compiled for Java 17 (`maven.compiler.release=17`) and tested on 17, 21 and 25. |
| Maven | 3.9+ with Surefire 3.x | Surefire 3.x is the default from Maven 3.9 on. Surefire 2.x is not supported. |
| Gradle (instead of Maven) | any version with `useJUnitPlatform()` | See [section 4](#4-add-the-dependency-gradle). |
| JUnit | 5.11 or newer | Import `org.junit:junit-bom` so every JUnit Platform artifact has the same version. |
| Cucumber | 7.x | **Only** for projects with `.feature` files. API-only projects do not need Cucumber. |

What the dependency adds to the test classpath:

| Transitive dependency | Why |
|---|---|
| `org.junit.platform:junit-platform-engine` | The guards are a JUnit Platform test engine. |
| `org.junit.jupiter:junit-jupiter-api` | For the `DynamicTest` helpers of the public building block `FeatureChecks` (`tagTaxonomyTests`); every JUnit 5 project has it anyway. `TestAbortedException` comes from `org.opentest4j`, which the JUnit Platform brings. |
| `com.tngtech.archunit:archunit` (core) | Architecture rules. The ArchUnit JUnit engine is **not** added. |
| `com.fasterxml.jackson.core:jackson-databind`, `com.fasterxml.jackson.dataformat:jackson-dataformat-yaml` | Reading `keystoneqa-guards.yml`, writing the report. |
| `org.slf4j:slf4j-api` | Logging. No logging backend is added, so the project keeps its own. |

`keystoneqa-guard` never adds Cucumber, AssertJ, a logging backend or `archunit-junit5` to your project.

## 2. Get the artifact

`keystoneqa-guard` is published to [Maven Central](https://central.sonatype.com/artifact/io.github.kpowilajtis/keystoneqa-guard).
Maven and Gradle resolve it from there by default: no repository declaration, account or token is needed.

- **Corporate proxy (Nexus, Artifactory).** If your builds resolve through a proxy of Maven Central, the artifact is
  available there as well. Nothing else is needed.
- **Air-gapped builds.** Download the jar, `-sources.jar` and `.pom` of a release from Maven Central or the
  [GitHub releases](https://github.com/keystoneqa/keystoneqa-guard/releases) and deploy them to your internal
  repository.
- **Unreleased changes.** Snapshots are not published. Build the `main` branch yourself with `mvn install` (see
  [development](development.md)).

Each release also publishes a CycloneDX software bill of materials (`keystoneqa-guard-<version>-cyclonedx.json`), and
every artifact is signed with GPG.

## 3. Add the dependency (Maven)

A complete minimal `pom.xml` for a JUnit 5 API test project:

```xml
<project>
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.example.qa</groupId>
    <artifactId>orders-api-tests</artifactId>
    <version>1.0.0-SNAPSHOT</version>

    <properties>
        <maven.compiler.release>21</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.junit</groupId>
                <artifactId>junit-bom</artifactId>
                <version>5.11.4</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <dependency>
                <groupId>io.github.kpowilajtis</groupId>
            <artifactId>keystoneqa-guard</artifactId>
            <version>0.1.0</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.5.2</version>
            </plugin>
        </plugins>
    </build>
</project>
```

Notes:

- **Scope `test`.** The guards check test code and run during `mvn test`. They are never needed at runtime.
- **`junit-bom`.** `keystoneqa-guard` brings `junit-platform-engine` along. The BOM makes sure that it has the same
  version as the Jupiter (or Cucumber) engine of the project. Different JUnit Platform versions on one classpath fail
  when the tests start, typically with `NoSuchMethodError` or `ClassNotFoundException` for `org.junit.platform` classes.
- **No plugin configuration.** Surefire finds the guard engine through `ServiceLoader`, like the Jupiter engine. Do
  not add `<includes>` for the guards. The guards then run in the same Surefire execution as the project's tests, in
  no guaranteed order; to run them first and stop before the tests, see [3.4](#34-run-the-guards-before-the-tests).

### 3.1 Cucumber projects

A project with feature files also needs Cucumber and its JUnit Platform engine. Import the Cucumber BOM next to the
JUnit BOM:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.junit</groupId>
            <artifactId>junit-bom</artifactId>
            <version>5.11.4</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <dependency>
            <groupId>io.cucumber</groupId>
            <artifactId>cucumber-bom</artifactId>
            <version>7.20.1</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
                <groupId>io.github.kpowilajtis</groupId>
        <artifactId>keystoneqa-guard</artifactId>
        <version>0.1.0</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>io.cucumber</groupId>
        <artifactId>cucumber-java</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>io.cucumber</groupId>
        <artifactId>cucumber-junit-platform-engine</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.junit.platform</groupId>
        <artifactId>junit-platform-suite</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

`cucumber-java` is required for the `steps.coverage` and `steps.no-unused` checks, which run a Cucumber dry-run.

### 3.2 Failsafe

If the project also runs tests with `maven-failsafe-plugin` (`mvn verify`), the guards run there a second time,
because Failsafe uses the same test engines. To run them in Surefire only:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-failsafe-plugin</artifactId>
    <configuration>
        <properties>
            <configurationParameters>keystoneqa.guard.enabled=false</configurationParameters>
        </properties>
    </configuration>
</plugin>
```

### 3.3 Multi-module builds

Add the dependency to each module whose tests should be guarded. Every module is checked on its own, with its own
`junit-platform.properties`, `keystoneqa-guards.yml`, baseline and report (`<module>/target/keystoneqa-guards`).
To share one version, declare `keystoneqa-guard` in the `<dependencyManagement>` of the parent POM.

### 3.4 Run the guards before the tests

With the plain dependency, the guards are one more test engine next to Jupiter and Cucumber. The JUnit Platform runs
the engines of one Surefire execution one after another, but their order depends on the classpath and is not
guaranteed, and a failing guard does not stop the other engines: the build fails only after all tests have run.

To run the guards first and skip the (possibly long) test run when one fails, give them their own Surefire
execution. It runs in `process-test-classes`, the phase just before `test`, so a guard failure stops the build before
`default-test` starts:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.5.2</version>
    <executions>
        <execution>
            <id>keystoneqa-guards</id>
            <phase>process-test-classes</phase>
            <goals>
                <goal>test</goal>
            </goals>
            <configuration>
                <includeJUnit5Engines>keystoneqa-guards</includeJUnit5Engines>
                <reportsDirectory>${project.build.directory}/surefire-reports/keystoneqa-guards</reportsDirectory>
                <failIfNoSpecifiedTests>false</failIfNoSpecifiedTests>
            </configuration>
        </execution>
        <execution>
            <id>default-test</id>
            <configuration>
                <excludeJUnit5Engines>keystoneqa-guards</excludeJUnit5Engines>
            </configuration>
        </execution>
    </executions>
</plugin>
```

- **`includeJUnit5Engines` / `excludeJUnit5Engines`** (Surefire 3.0.0-M6 or later) split the engines: the first
  execution runs only the guards, `default-test` runs everything else.
- **`reportsDirectory` is required.** Surefire skips an execution whose configuration it considers equal to an
  earlier one (`Skipping execution of surefire because it has already been run for this configuration`), and its
  comparison does not tell `includeJUnit5Engines` from `excludeJUnit5Engines`. Without a difference such as the
  reports directory, `default-test` is skipped and the project's tests silently do not run. Report collectors in CI
  then need `target/surefire-reports/**/TEST-*.xml` (see [9](#9-ci-pipeline)).
- **`failIfNoSpecifiedTests=false`** keeps `mvn test -Dtest=OrderTest` working: `-Dtest` deselects the guards, so the
  guard execution runs no test.
- Everything else works as before: `-Dkeystoneqa.guard.enabled=false`, `-Dtest='OrderTest,Keystone*'`, the baseline
  and the report. `mvn test-compile` and `mvn process-test-classes` now also run the guards.
- **To run the tests even when a guard fails**, add `-Dkeystoneqa.guard.continue-on-failure=true` (or set it in
  `junit-platform.properties`). Failing checks are then reported as skipped with their failure message and stay
  failed in the guard report, the guard execution passes and `default-test` runs the project's tests.
- In a multi-module build, put the plugin configuration in the `<pluginManagement>` of the parent POM.

The consumer integration test `src/it/guards-first` covers this setup.

## 4. Add the dependency (Gradle)

`build.gradle.kts`:

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.github.kpowilajtis:keystoneqa-guard:0.1.0")
}

tasks.test {
    useJUnitPlatform()
}
```

Gradle is detected when the project directory has a `build.gradle` or `build.gradle.kts` and no `pom.xml`. The guards
then read compiled tests from `build/classes/java/test` and write the report to `build/keystoneqa-guards`.

Gradle does not pass `-D` options of the command line to the test JVM. Set base properties in
`junit-platform.properties`, or forward them explicitly:

```kotlin
tasks.test {
    useJUnitPlatform()
    systemProperty("keystoneqa.guard.baseline.update", System.getProperty("keystoneqa.guard.baseline.update") ?: "false")
}
```

**Guards first.** As with Maven ([3.4](#34-run-the-guards-before-the-tests)), the guards run in the `test` task next
to the other engines, in no guaranteed order. To run them first and skip the tests when one fails, give them their
own task and make `test` depend on it:

```kotlin
val keystoneGuards by tasks.registering(Test::class) {
    description = "Runs the keystoneQA guards."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeEngines("keystoneqa-guards") }
}

tasks.test {
    dependsOn(keystoneGuards)
    useJUnitPlatform { excludeEngines("keystoneqa-guards") }
}
```

Forward `-D` options to `keystoneGuards` instead of `test`. On Gradle 9 or later, also set
`failOnNoDiscoveredTests = false` in `keystoneGuards` if the guards may be switched off with
`keystoneqa.guard.enabled=false`.

The consumer integration tests of keystoneqa-guard cover Maven. Gradle support relies on the same JUnit Platform
mechanism, but is not covered by an automated test.

## 5. Base properties

Base properties tell the guards where things are. They are JUnit Platform configuration parameters, so they live in
the file that already configures Jupiter and Cucumber: `src/test/resources/junit-platform.properties`.

- **API-only project** (no feature files): nothing to configure. The file is optional.
- **Cucumber project**: declare the glue packages, the same ones the Cucumber engine uses:

```properties
cucumber.glue=com.example.qa.steps
```

Every other property has a default that matches the standard Maven layout. The full list is in the
[configuration reference](configuration.md#base-properties).

## 6. Rules file

The rules live in `src/test/resources/keystoneqa-guards.yml`.

- **API-only project**: optional. Without the file every check runs with severity `fail`.
- **Project with feature files**: required. It must at least declare the tag taxonomy. Minimal example:

```yaml
tags:
  groups:
    layer: { tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
```

This requires every feature to carry exactly one of `@api` or `@ui` on its `Feature:` line, and rejects any other
tag. Build your real taxonomy with the [user guide](user-guide.md#designing-a-tag-taxonomy) and the
[configuration reference](configuration.md#tags).

## 7. Verify the installation

Run the tests:

```
mvn test
```

The Surefire output contains the guards as extra test classes:

```
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, ... -- in eu.keystoneqa.guard.engine.KeystoneFeatureGuard
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, ... -- in eu.keystoneqa.guard.engine.KeystoneGherkinGuard
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, ... -- in eu.keystoneqa.guard.engine.KeystoneReferenceGuard
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, ... -- in eu.keystoneqa.guard.engine.KeystoneArchitectureGuard
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, ... -- in eu.keystoneqa.guard.engine.KeystoneCodeGuard
```

`KeystoneFeatureGuard`, `KeystoneGherkinGuard` and `KeystoneReferenceGuard` only appear in projects with feature
files (the reference guard also with a `src/test/resources/environments` directory). Maven names the guards by class;
the IDE shows their display names instead ([section 8](#8-ide-setup)). In addition:

- `target/surefire-reports/TEST-eu.keystoneqa.guard.engine.KeystoneArchitectureGuard.xml` exists;
- `target/keystoneqa-guards/report.html` exists; open it in a browser: it lists every check that ran.

Checklist if the guards do not appear:

| Symptom | Cause | Fix |
|---|---|---|
| No `Keystone*Guard` in the output, other tests run | `-Dtest=...` without the guards, or `keystoneqa.guard.enabled=false` | Run `mvn test` without `-Dtest`, check `junit-platform.properties` |
| No `Keystone*Guard`, and `mvn dependency:tree` does not list `keystoneqa-guard` | Dependency missing or in the wrong module | Add the dependency to the module with the tests |
| `Could not resolve ... io.github.kpowilajtis:keystoneqa-guard` | Wrong version, or the proxy does not mirror Maven Central | See [section 2](#2-get-the-artifact) |
| `TestEngine with ID 'keystoneqa-guards' failed to discover tests` | Incompatible JUnit versions | Import `junit-bom`, see [section 3](#3-add-the-dependency-maven) |

More problems and their exact messages are in [troubleshooting](troubleshooting.md).

## 8. IDE setup

**IntelliJ IDEA, Eclipse, VS Code.** No plugin is needed. The IDEs run tests through the JUnit Platform, so the guards
run whenever you run all tests of a module, a package or a test class, and appear in the test tree under the
*keystoneQA Guard* engine as *keystoneQA Guard: features*, *keystoneQA Guard: gherkin*, *keystoneQA Guard: references*,
*keystoneQA Guard: architecture* and *keystoneQA Guard: code* (the display names of `KeystoneFeatureGuard`,
`KeystoneGherkinGuard`, `KeystoneReferenceGuard`, `KeystoneArchitectureGuard` and `KeystoneCodeGuard`, the class names
that Maven prints). Each check is a test named `<check id>: <description>`. Running a single test method leaves them
out. A failed check can be re-run on its own from the test tree.

The IDE reads base properties from `junit-platform.properties` on the test classpath. Options that you pass to Maven
with `-D` are not used by IDE runs. Add them to the VM options of the run configuration instead, for example
`-Dkeystoneqa.guard.enabled=false` to skip the guards while debugging.

**Editor support for `keystoneqa-guards.yml`.** The jar contains a JSON Schema
(`META-INF/keystoneqa/keystoneqa-guards.schema.json`) that gives autocomplete, documentation on hover and validation
while typing:

- *VS Code* (Red Hat YAML extension) and *IntelliJ*: add a first-line comment to the file:

  ```yaml
  # yaml-language-server: $schema=https://raw.githubusercontent.com/keystoneqa/keystoneqa-guard/main/src/main/resources/META-INF/keystoneqa/keystoneqa-guards.schema.json
  ```

  The URL always serves the schema of the `main` branch. To pin it to your version, replace `main` with the release
  tag (for example `v0.1.0`), or extract the schema from the jar and point the comment at a local file path.
- *IntelliJ* without the comment: *Settings > Languages & Frameworks > Schemas and DTDs > JSON Schema Mappings*,
  add the schema file and the file pattern `keystoneqa-guards.yml`.

## 9. CI pipeline

No pipeline change is needed for the guards to run: they are part of `mvn test` or `mvn verify`, and a violation
fails the job like any failing test. The guards write their report in four forms to `target/keystoneqa-guards/`
(Gradle: `build/keystoneqa-guards/`):

| File | Use |
|---|---|
| `report.html` | Every check with its violations, as one self-contained page; open it from the pipeline artifacts. |
| `report.md` | Summary of every check; post it as a pull request comment. |
| `report.sarif` | New violations in [SARIF 2.1.0](https://sarifweb.azurewebsites.net/), with file and line: inline annotations in GitHub code scanning, GitLab, Azure DevOps and IDEs. |
| `checks/<check>.json` | One machine-readable result per check, for dashboards. |

**GitHub Actions**, with violations shown inline in the pull request:

```yaml
jobs:
  test:
    runs-on: ubuntu-latest
    permissions:
      contents: read
      security-events: write                      # for the SARIF upload
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '21', cache: maven }
      - run: mvn -B verify
      - uses: github/codeql-action/upload-sarif@v3
        if: always()                              # upload when a guard fails, too
        with:
          sarif_file: target/keystoneqa-guards/report.sarif
          category: keystoneqa-guard
      - uses: actions/upload-artifact@v4
        if: always()
        with: { name: keystoneqa-guard-report, path: target/keystoneqa-guards/ }
```

Code scanning is free for public repositories; private repositories need GitHub Advanced Security. Without it, keep
the artifact upload and open `report.html`.

**GitLab CI:**

```yaml
test:
  image: maven:3.9-eclipse-temurin-21
  script:
    - mvn --batch-mode verify
  artifacts:
    when: always                                  # keep the report when a guard fails
    expose_as: keystoneqa guard report
    paths:
      - target/keystoneqa-guards/
    reports:
      junit:
        - target/surefire-reports/TEST-*.xml      # guards appear in the merge request test widget
```

With the guards in their own Surefire execution ([3.4](#34-run-the-guards-before-the-tests)), their JUnit results are
in `target/surefire-reports/keystoneqa-guards/`: collect `target/surefire-reports/**/TEST-*.xml`.

- The JUnit report shows each failing check with its message in the pull or merge request.
- Never run `-Dkeystoneqa.guard.baseline.update=true` in CI. Regenerating the baseline is a reviewed change made on a
  developer machine (see the [user guide](user-guide.md#the-baseline)).

## 10. Upgrading

1. Read `CHANGELOG.md` of the new version. Entries under *Changed* and *Removed* need attention.
2. Change the `<version>` of the dependency.
3. Run `mvn test`.

Versions follow [Semantic Versioning](https://semver.org):

| Change | Example | What to expect |
|---|---|---|
| Patch | `0.1.0` → `0.1.1` | Bug fixes. No new violations, except where a check used to miss a real one. |
| Minor | `0.1.x` → `0.2.0` | New checks or options. New checks may report violations: set them to `warn` or baseline them while you adopt them. |
| Major | `0.x` → `1.0.0` | Renamed keys, removed checks, API changes. The rules file or the baseline may need changes; strict validation names every outdated key. |

Before `1.0.0`, minor versions may also contain breaking changes. They are always listed in the changelog.

**Moving from `keystoneqa-testkit`.** Early snapshots were published as `eu.keystoneqa:keystoneqa-testkit` with the
packages `eu.keystoneqa.testkit.*`. Replace the artifact id with `keystoneqa-guard`, and the imports with
`eu.keystoneqa.guard.*` if you use the building blocks. The engine id, the property names and the file names are
unchanged.

## 11. Disabling and uninstalling

| Goal | How |
|---|---|
| Skip the guards for one run | `mvn test -Dkeystoneqa.guard.enabled=false`, or `-Dtest=...` without the guards |
| Switch one check off | `off` for that check in `keystoneqa-guards.yml` (reported as skipped) |
| Switch every guard off in the project | `keystoneqa.guard.enabled=false` in `junit-platform.properties` |
| Uninstall | Remove the dependency, then delete `keystoneqa-guards.yml`, `keystoneqa-guards-baseline.yml` and the `keystoneqa.guard.*` lines of `junit-platform.properties` |

## 12. Installation problems

| Message | Cause | Fix |
|---|---|---|
| `Could not find artifact io.github.kpowilajtis:keystoneqa-guard:jar:...` | Wrong version, offline build, or a proxy that does not mirror Maven Central | Check the [published versions](https://central.sonatype.com/artifact/io.github.kpowilajtis/keystoneqa-guard) and [section 2](#2-get-the-artifact) |
| `UnsupportedClassVersionError ... class file version 61.0` | Tests run on a JDK older than 17 | Use JDK 17+ (`java -version`, `mvn -version`) |
| `NoSuchMethodError` or `ClassNotFoundException` in `org.junit.platform` | Mixed JUnit Platform versions | Import `org.junit:junit-bom` ([3](#3-add-the-dependency-maven)) |
| `The step definition checks run Cucumber, which is not on the test classpath: add the test dependency io.cucumber:cucumber-java (7.x)` | Feature files, but no Cucumber | Add `cucumber-java` ([3.1](#31-cucumber-projects)) |
| `Declare the glue packages as cucumber.glue in src/test/resources/junit-platform.properties` | Feature files, but no glue declared | [5](#5-base-properties) |
| `Projects with feature files must define their tag taxonomy in keystoneqa-guards.yml on the test classpath (src/test/resources)` | No rules file | [6](#6-rules-file) |

