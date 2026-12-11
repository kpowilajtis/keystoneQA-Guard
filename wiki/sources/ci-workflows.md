---
title: CI workflows
type: source
summary: The three GitHub Actions workflows of the library; CI on a JDK matrix with a wiki lint job, CodeQL analysis kept as a build artifact, and the tag-triggered release to Maven Central with a GitHub release.
sources:
  - .github/workflows
updated: 2026-12-11
---

# CI workflows

[`.github/workflows`](../../.github/workflows/ci.yml) holds the GitHub Actions workflows that build, analyse and
release `keystoneqa-guard` itself. They are not something consumers copy; the consumer side of CI is
[CI integration](../concepts/ci-integration.md). Dependabot, configured next to them, is on
[community files](community-files.md).

## Summary

| Workflow | Triggers | Does |
|---|---|---|
| [`ci.yml`](../../.github/workflows/ci.yml) | Push to `main`, pull requests, manual | Matrix "JDK x on os": Ubuntu with Java 17, 21 and 25, plus Windows with Java 21; Temurin with the Maven cache; `mvn -B -ntp verify` (unit tests, Javadoc, SBOM, the `src/it` projects), on Java 25 with `-Dspotless.check.skip=true` because the current Palantir formatter uses javac internals that changed in JDK 25. On failure, uploads `target/it/*/build.log`, `target/it/*/target/keystoneqa-guards/` and `target/surefire-reports/` as `it-logs-<os>-jdk<java>`, kept 7 days. `fail-fast` off; a newer run on the same ref cancels the older one; permissions `contents: read`. A second job, *Wiki lint*, runs `python wiki/tools/wiki.py lint` on Ubuntu with Python 3 ([schema](../AGENTS.md#tool)). |
| [`codeql.yml`](../../.github/workflows/codeql.yml) | Push to `main`, pull requests to `main`, weekly (Monday 04:23 UTC) | CodeQL for `java-kotlin` with manual build mode: `mvn package` on Java 21 with tests, invoker, Javadoc and CycloneDX skipped. The analysis does not upload to GitHub code scanning (`upload: never`, no database upload); the SARIF results are uploaded as the build artifact `codeql-sarif`, and the job fails when no SARIF file is produced. Permissions `contents: read` and `actions: read` only. |
| [`release.yml`](../../.github/workflows/release.yml) | Tags matching `v<major>.<minor>.<patch>` | In the `maven-central` environment on Java 21: checks that the tag equals `v` plus the POM version (so the POM must not be a snapshot), runs `mvn -B -ntp -P release deploy` with the Central token and GPG secrets, then `gh release create` with the jar, the sources jar and `target/bom.json`, and notes pointing to `CHANGELOG.md`. Permission `contents: write`. |

## Key points

- CI runs the full `mvn verify`, so every pull request builds the consumer integration tests on four JDK/OS
  combinations ([integration tests](integration-tests.md)); the release build runs them again before publishing.
- The CI matrix covers Java 17 to 25, the range the [Java 17 baseline](../decisions/java-17-baseline.md) promises.
  Formatting (Spotless with palantir-java-format) is checked on Java 17 and 21 only. The
  [changelog](changelog.md) and the [development guide](docs-development.md) describe the matrix and the JDK 25
  formatting exception the same way.
- CodeQL findings are not shown in the repository's code scanning view; they have to be read from the
  `codeql-sarif` artifact of each run.
- Secrets are only referenced by name (`CENTRAL_USERNAME`, `CENTRAL_TOKEN`, `GPG_PRIVATE_KEY`, `GPG_PASSPHRASE`) and
  live in the `maven-central` environment ([development guide](docs-development.md)).
- The release procedure around the workflow (setting the version, moving changelog entries, tagging) is in the
  [development guide](../../docs/development.md#releasing).

> [!NOTE]
> Open question: `codeql.yml` keeps CodeQL results as an artifact instead of uploading them to code scanning. The
> sources do not say why, or who reviews the artifact.

The [development guide](../../docs/development.md#ci-githubworkflows) lists `dependabot.yml` in the same table under
the heading `.github/workflows`; the file itself is `.github/dependabot.yml`.

## Pages fed

[CI integration](../concepts/ci-integration.md), [Java 17 baseline](../decisions/java-17-baseline.md),
[development guide](docs-development.md).

## See also

- [Development guide](docs-development.md)
- [Pom](pom.md)
- [Community files](community-files.md)
