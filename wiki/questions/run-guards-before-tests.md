---
title: Run the guards before the tests
type: question
summary: Adding the dependency runs the guards alongside the tests in no fixed order; a separate Surefire execution or Gradle task runs them first.
sources:
  - docs/user-guide.md
  - docs/installation.md
  - docs/configuration.md
  - src/it/guards-first
updated: 2026-12-11
---

# Run the guards before the tests

Asked when adding the dependency to a project: how can we be sure the guards execute before the tests?

## Answer

With only the dependency, you cannot. The guards are one more [JUnit Platform engine](../entities/guard-engine.md)
in the same Surefire execution as the project's tests. The JUnit Platform does not guarantee the order of engines,
and a failing guard does not stop the tests; the build fails at the end
([user guide 4](../../docs/user-guide.md#4-when-the-guards-run)).

To run them first and skip the tests when a guard fails, give the guards their own run
([installation 3.4](../../docs/installation.md#34-run-the-guards-before-the-tests)):

- **Maven:** a Surefire execution `keystoneqa-guards` in an earlier phase (`process-test-classes`) that includes only
  the `keystoneqa-guards` engine, while `default-test` excludes it. The guards execution needs its own
  `reportsDirectory`; without it Surefire skips `default-test`
  ([Surefire checksum collision](../gotchas/surefire-checksum-collision.md)).
- **Gradle:** a separate test task for the engine that the `test` task depends on
  ([Gradle 9 and no discovered tests](../gotchas/gradle-9-no-discovered-tests.md)).

The integration test [`src/it/guards-first`](../../src/it/guards-first/invoker.properties) proves the Maven setup in
four builds: a failing guard stops the build before `default-test` starts; with the guards switched off,
`default-test` still runs after the guard execution; `-Dtest=OrderTest` skips the guards without failing the
guard execution for running no test; and with `keystoneqa.guard.continue-on-failure=true` a failing guard is
reported as skipped and `default-test` still runs ([integration tests](../sources/integration-tests.md)).

To keep the order but still run the tests when a guard fails (for example to see both results in one CI run), set
`keystoneqa.guard.continue-on-failure=true`: JUnit sees a failing check as skipped (aborted, with the failure message), while the guard
report still records it as `FAIL` ([configuration reference](../../docs/configuration.md#base-properties)).

## Pages used

[Guard ordering](../concepts/guard-ordering.md),
[guards-first Surefire execution](../decisions/guards-first-surefire-execution.md),
[check run pipeline](../concepts/check-run-pipeline.md).

## See also

- [Tagging UI tests](tagging-ui-tests.md)
- [CI integration](../concepts/ci-integration.md)
