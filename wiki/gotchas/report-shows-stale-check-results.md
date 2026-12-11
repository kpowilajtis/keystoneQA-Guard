---
title: Report shows stale check results
type: gotcha
summary: The guard report is rebuilt from checks/*.json, which survive until mvn clean, so a check that did not run in this build still shows its old result.
sources:
  - docs/troubleshooting.md
updated: 2026-12-09
---

# Report shows stale check results

The guard report (`report.html`, `report.md`) is assembled from the per-check result files in
`target/keystoneqa-guards/checks/`. Those files are not deleted between builds.

## Symptom

The report shows a check that did not run in this build ([troubleshooting](../../docs/troubleshooting.md#the-report)).

## Cause

The report is built from `checks/*.json`, which survive until `mvn clean`. A check that did not run keeps its old
result ([guard report](../entities/guard-report.md)).

## Fix

Compare the *Evaluated* column of the report, or run `mvn clean test` to start from an empty report directory.

## How it was found

Documented in troubleshooting.

## See also

- [Guard report](../entities/guard-report.md)
- [HTML report](../entities/html-report.md)
- [CI integration](../concepts/ci-integration.md)
