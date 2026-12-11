---
title: Surefire -Dtest with guard names only
type: gotcha
summary: mvn test -Dtest='Keystone*' runs nothing, because Surefire starts the test engines only when one of the project's own test classes matches -Dtest.
sources:
  - docs/troubleshooting.md
  - docs/user-guide.md
updated: 2026-12-09
---

# Surefire -Dtest with guard names only

Surefire's `-Dtest` selection applies to the guards like to any test class
([Surefire test filter](../entities/surefire-test-filter.md)): `-Dtest=OrderTest` leaves them out, and
`-Dtest='OrderTest,Keystone*'` runs both. The obvious way to run only the guards, `-Dtest='Keystone*'`, does not work.

## Symptom

`mvn test -Dtest='Keystone*'` runs no test at all, or reports `No tests were executed!`
([troubleshooting](../../docs/troubleshooting.md#the-guards-do-not-run)).

## Cause

Surefire first selects the project's own test classes that match `-Dtest`. When none matches, it starts no test
engine, so the guard engine never gets the chance to contribute its guards
([user guide 4](../../docs/user-guide.md#4-when-the-guards-run)).

## Fix

Combine guard names with at least one project test class (`-Dtest='OrderTest,Keystone*'`), or run plain `mvn test`.
To run the guards on their own as a routine, use the guards-first setup with its own execution
([guard ordering](../concepts/guard-ordering.md)).

## How it was found

Documented in troubleshooting and the user guide.

## See also

- [Surefire test filter](../entities/surefire-test-filter.md)
- [Guard ordering](../concepts/guard-ordering.md)
- [test selection in the guards-first setup](guards-first-dtest-no-tests-matching.md)
