---
title: Cucumber suite leaves out the guards
type: gotcha
summary: A @Suite runner with @IncludeEngines("cucumber") does not run the guards when started on its own, for example from the IDE; Surefire still runs them separately.
sources:
  - docs/troubleshooting.md
  - docs/user-guide.md
  - src/it/cucumber-compliant
updated: 2026-12-09
---

# Cucumber suite leaves out the guards

Cucumber projects usually have a JUnit Platform `@Suite` runner class that includes only the `cucumber` engine.
Running that class runs the scenarios but not the guards.

## Symptom

Running the Cucumber runner class in the IDE does not run the guards
([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run)).

## Cause

A `@Suite` runs only the engines it includes. The usual runner has `@IncludeEngines("cucumber")`. Under `mvn test`
this does not matter: Surefire runs the guard engine anyway, as its own test classes
([user guide 4](../../docs/user-guide.md#4-when-the-guards-run)). The
[`cucumber-compliant`](../../src/it/cucumber-compliant/src/test/java/com/example/RunCucumberTest.java) integration
test has exactly such a runner and still gets all five guards in its Surefire reports
([integration tests](../sources/integration-tests.md)).

## Fix

Expected behaviour. To run the guards as part of the suite, include their engine:

```java
@Suite
@IncludeEngines({"cucumber", "keystoneqa-guards"})
@SelectClasspathResource("features")
class RunCucumberTest {}
```

Running a module, package or test class in the IDE runs the guards; a single test method does not
([installation 8](../../docs/installation.md#8-ide-setup)).

## How it was found

Documented in troubleshooting and the user guide.

## See also

- [Guard engine](../entities/guard-engine.md)
- [Guard ordering](../concepts/guard-ordering.md)
- [Feature guard](../entities/feature-guard.md)
