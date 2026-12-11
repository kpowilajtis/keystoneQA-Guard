---
title: Violation locator
type: entity
summary: ViolationLocator finds the file and line a violation text is about, for the file links of the HTML report and the locations of the SARIF report.
sources:
  - src/main/java/eu/keystoneqa/guard/engine/ViolationLocator.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardReport.java
  - docs/user-guide.md
updated: 2026-12-09
---

# Violation locator

`ViolationLocator` is a package-private function in `eu.keystoneqa.guard.engine` that maps a violation text to a
`SarifReport.Location` (a project-relative file path with forward slashes, and a 1-based line or `0`). Violations are
plain strings; the locator recovers where they point from their text. [Enforcement](enforcement.md) creates one per
check and passes it to the [guard report](guard-report.md), which uses it for the locations in the
[SARIF report](sarif-report.md) and the file links in the [HTML report](html-report.md).

## Behaviour

The locator tries three things, in order:

1. **Leading path.** If the violation starts with a relative path and an optional line (`features/pay.feature:12 ...`,
   `environments/qa.yml: ...`, `eu/example/PaySteps.java:3 ...`), it resolves the path against these roots, first match
   wins:
   1. the parent of the features directory (so `features/pay.feature` resolves under `src/test/resources`);
   2. the features directory;
   3. the parent of the environments directory;
   4. the test sources;
   5. the test resources;
   6. the project directory.

   The file must exist and stay inside the root.
2. **ArchUnit message.** If the violation names a class as `<eu.example.PaySteps.pay()>` and a source position as
   `(PaySteps.java:42)` (or `.kt`), it builds the source path from the package of the class (handling nested
   classes, `PaySteps$Inner`) and looks for it under the test sources.
3. **Fallback.** Otherwise the location is the rules file, `<test resources>/<keystoneqa.guard.config>`, with no
   line, provided that file exists. If it does not exist, the violation has no location.

Locations inside the project directory are written relative to it; files outside it keep their absolute path.

The user guide summarises this as: SARIF results are "located at the feature, source or resource file", and
"violations that concern no single file point at `keystoneqa-guards.yml`"
([user guide 12](../../docs/user-guide.md#12-the-guard-report)). The code adds two details the guide does not
mention: the fallback is whichever resource `keystoneqa.guard.config` names, and it applies only when that file is in
the test resources directory.

## Where in the code

[`ViolationLocator.java`](../../src/main/java/eu/keystoneqa/guard/engine/ViolationLocator.java). The HTML links
built from its locations are computed in `GuardReport.link` (relative to the report directory).

## See also

- [SARIF report](sarif-report.md)
- [HTML report](html-report.md)
- [Guard report](guard-report.md)
- [Violation identity](../concepts/violation-identity.md)
- [Guard settings](guard-settings.md)
