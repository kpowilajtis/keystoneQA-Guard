---
title: Failsafe runs the guards twice
type: gotcha
summary: mvn verify runs the guards in Surefire and again in Failsafe, because both use every test engine on the classpath; switch them off for Failsafe.
sources:
  - docs/installation.md
  - docs/troubleshooting.md
  - docs/user-guide.md
updated: 2026-12-09
---

# Failsafe runs the guards twice

Projects that run integration tests with `maven-failsafe-plugin` see the guards twice in `mvn verify`: once in
Surefire during `test`, and again in Failsafe during `integration-test`.

## Symptom

`mvn verify` lists `KeystoneFeatureGuard`, `KeystoneArchitectureGuard` and the other guards in the Surefire output and
again in the Failsafe output ([troubleshooting](../../docs/troubleshooting.md#the-guards-run-twice)).

## Cause

The guards are a JUnit Platform engine found through `ServiceLoader` ([guard engine](../entities/guard-engine.md)).
Failsafe uses the same test engines on the classpath as Surefire, so it runs the guard engine as well
([installation 3.2](../../docs/installation.md#32-failsafe), [user guide 4](../../docs/user-guide.md#4-when-the-guards-run)).

## Fix

Switch the guards off in Failsafe only:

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

`keystoneqa.guard.enabled` is a base property ([guard settings](../entities/guard-settings.md)).

## How it was found

Documented in the installation manual and in troubleshooting; not covered by an integration test
([integration tests](../sources/integration-tests.md)).

## See also

- [Guard ordering](../concepts/guard-ordering.md)
- [CI integration](../concepts/ci-integration.md)
- [Installation manual](../sources/docs-installation.md)
