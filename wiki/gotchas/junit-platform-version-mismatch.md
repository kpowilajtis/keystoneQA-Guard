---
title: JUnit Platform version mismatch
type: gotcha
summary: Without the JUnit BOM the guards' junit-platform-engine can differ from the project's Jupiter or Cucumber engine version, and tests fail at start with NoSuchMethodError or ClassNotFoundException.
sources:
  - docs/installation.md
  - pom.xml
updated: 2026-12-09
---

# JUnit Platform version mismatch

`keystoneqa-guard` brings `org.junit.platform:junit-platform-engine` (and `junit-jupiter-api`) onto the test
classpath ([pom](../sources/pom.md)). If the project does not align all JUnit Platform artifacts, Maven can resolve
different versions for the guards' platform artifacts and for the project's Jupiter or Cucumber engine.

## Symptom

The test run fails as it starts, typically with `NoSuchMethodError` or `ClassNotFoundException` for
`org.junit.platform` classes, or with `TestEngine with ID 'keystoneqa-guards' failed to discover tests`
([installation 3](../../docs/installation.md#3-add-the-dependency-maven),
[installation 7](../../docs/installation.md#7-verify-the-installation)).

## Cause

Different JUnit Platform versions on one classpath. The library is built against JUnit 5.11.4 and supports JUnit
Platform 1.11+ (JUnit 5.11+) ([development guide](../sources/docs-development.md)).

## Fix

Import `org.junit:junit-bom` in `<dependencyManagement>` (Gradle: `testImplementation(platform("org.junit:junit-bom:..."))`),
so every JUnit Platform artifact has the same version. Cucumber projects also import `io.cucumber:cucumber-bom`
([installation 3.1](../../docs/installation.md#31-cucumber-projects)).

## How it was found

Documented in the installation manual's prerequisites, notes and problem table
([installation 12](../../docs/installation.md#12-installation-problems)). Every consumer project in `src/it` imports
the JUnit BOM ([integration tests](../sources/integration-tests.md)).

## See also

- [Installation manual](../sources/docs-installation.md)
- [Guard engine](../entities/guard-engine.md)
- [Java 17 baseline](../decisions/java-17-baseline.md)
