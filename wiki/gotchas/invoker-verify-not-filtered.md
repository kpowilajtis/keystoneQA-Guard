---
title: Invoker does not filter verify.groovy
type: gotcha
summary: maven-invoker substitutes @project.version@-style tokens in the integration-test POMs and settings, but not in verify.groovy, so expected values there must be literal.
sources:
  - pom.xml
  - src/it
updated: 2026-12-09
---

# Invoker does not filter verify.groovy

The consumer integration tests in `src/it` are built by `maven-invoker-plugin`, which fills `@...@` tokens such as
`@project.version@` with values from the library's POM. That filtering applies to the copied project files the
build uses, not to the `verify.groovy` post-build scripts. A token written in `verify.groovy` stays a literal string.

## Symptom

An assertion in `verify.groovy` that contains `@project.version@` (or `@junit.version@`, and so on) compares against
the text `@project.version@` itself, and fails or never matches.

## Cause

In this repository the tokens appear only where the invoker plugin substitutes them:

- every `src/it/*/pom.xml` uses `@project.groupId@`, `@project.artifactId@`, `@project.version@`, `@junit.version@`,
  `@cucumber.version@`, `@compiler-plugin.version@` and `@surefire.version@`;
- [`src/it/settings.xml`](../../src/it/settings.xml) uses `@localRepositoryUrl@`, "filled in by the invoker plugin".

The `verify.groovy` files are run by the plugin as the `postBuildHookScript` ([`pom.xml`](../../pom.xml),
[pom](../sources/pom.md)) and contain no tokens: they hard-code what they expect (check counts such as
`tests="8"`, "All 15 checks pass", "5 of 39 checks fail") or read values from the built project
([integration tests](../sources/integration-tests.md)).

> [!NOTE]
> Open question: no repository source states the Invoker behaviour in words; this page records the maintainers'
> experience and the pattern visible in `src/it`. The invoker plugin's own documentation is the reference for which
> files it filters.

## Fix

Do not put `@...@` tokens in `verify.groovy`. Write literal expected values, or derive them at run time from files
of the built project (for example its `pom.xml` or the reports under `target/`). When a check count changes, update
the literals in the affected `verify.groovy` files.

## How it was found

Writing the integration tests: the maintainers noted that `@project.version@`-style tokens were not substituted in
`verify.groovy`.

## See also

- [Integration tests](../sources/integration-tests.md)
- [Pom](../sources/pom.md)
- [Development guide](../sources/docs-development.md)
