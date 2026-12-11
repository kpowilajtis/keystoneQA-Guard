---
title: Run the guards before the tests
type: question
summary: Adding the dependency runs the guards alongside the tests in no fixed order; a separate Surefire execution or Gradle task runs them first.
sources:
  - docs/user-guide.md
  - docs/installation.md
  - src/it/guards-first
updated: 2026-12-09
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
three builds: a failing guard stops the build before `default-test` starts; with the guards switched off,
`default-test` still runs after the guard execution; and `-Dtest=OrderTest` skips the guards without failing the
guard execution for running no test ([integration tests](../sources/integration-tests.md)).

## Pages used

[Guard ordering](../concepts/guard-ordering.md),
[guards-first Surefire execution](../decisions/guards-first-surefire-execution.md),
[check run pipeline](../concepts/check-run-pipeline.md).

## See also

- [Tagging UI tests](tagging-ui-tests.md)
- [CI integration](../concepts/ci-integration.md)
