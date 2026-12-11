---
title: Java 17 baseline
type: decision
summary: The library is compiled for Java 17 and requires Java 17 or newer, lowered from 21; raising it again would be a major release.
sources:
  - pom.xml
  - CHANGELOG.md
  - docs/installation.md
  - docs/development.md
  - .github/workflows/ci.yml
  - src/it
updated: 2026-12-09
---

# Java 17 baseline

`keystoneqa-guard` targets Java 17: it is compiled with `maven.compiler.release=17`, consumers need JDK 17 or newer,
and the build itself refuses older JDKs. The library required Java 21 before; the
[changelog](../sources/changelog.md) records the change as "Requires Java 17 or newer (was 21)".

## Context

- The library runs inside the consumer's test JVM, so its class-file version sets the oldest JDK a test project can
  use. On an older JDK the tests fail with `UnsupportedClassVersionError ... class file version 61.0`
  ([installation 12](../../docs/installation.md#12-installation-problems)).
- The guards read the consumer's compiled test classes with ArchUnit. The changelog notes that the ArchUnit version
  in use, 1.5.1, reads class files of Java 25 ([`CHANGELOG.md`](../../CHANGELOG.md)), so a Java 17 library still
  analyses projects compiled for newer Java.

## Decision

| Where | What |
|---|---|
| [`pom.xml`](../../pom.xml) | `maven.compiler.release` 17; enforcer `requireJavaVersion [17,)` and `requireMavenVersion [3.9,)` |
| [Installation 1](../../docs/installation.md#1-prerequisites) | JDK 17 or newer; tested on 17, 21 and 25 |
| [Development guide](../../docs/development.md#versioning-and-compatibility) | Supported platforms: Java 17+, JUnit Platform 1.11+, Cucumber 7.x, Surefire 3.x |
| [`ci.yml`](../../.github/workflows/ci.yml) | Builds on Java 17, 21 and 25 (Ubuntu) and 21 (Windows) |
| `src/it/*/pom.xml` | The consumer projects compile with release 17 |

## Consequences

- Projects still on Java 17 can adopt the guards; newer JDKs are covered by the CI matrix
  ([CI workflows](../sources/ci-workflows.md)).
- Raising the Java (or JUnit) baseline is listed as a major-version change in the versioning policy
  ([development guide](../sources/docs-development.md)).
- Release and CodeQL builds run on Java 21 while the bytecode target stays 17 ([pom](../sources/pom.md)).

## Alternatives

The previous baseline was Java 21. The sources record the change but not why it was made.

> [!NOTE]
> Open question: the sources do not state the reason for lowering the requirement from Java 21 to 17, or which
> Java 21 features (if any) had to be given up.

## See also

- [Pom](../sources/pom.md)
- [Installation manual](../sources/docs-installation.md)
- [CI workflows](../sources/ci-workflows.md)
- [Cucumber optional](cucumber-optional.md)
