---
title: Violation identity
type: concept
summary: The line-independent key of a violation - its text without line numbers and with whitespace collapsed - that the baseline stores, suppressions match and SARIF uses as fingerprint.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - src/main/java/eu/keystoneqa/guard/enforcement/SarifReport.java
  - docs/user-guide.md
  - docs/troubleshooting.md
  - PLANS.md
updated: 2026-12-09
---

# Violation identity

A violation is a line of text such as `features/a.feature:12 Scenario 'x': ...`. Its *identity*, or *key*, is the
same text with line numbers removed and whitespace collapsed. The key is what the [baseline](baseline.md) stores, what
[suppressions](suppressions.md) match, how duplicate violations are merged, and the fingerprint of a
[SARIF](../entities/sarif-report.md) result. Because the key does not contain a line number, accepted violations
survive edits elsewhere in the file.

## Definition

`GuardEnforcer.key(violation)` ([`GuardEnforcer.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java)):

1. removes `:<digits>` directly after a file name ending in `.feature`, `.java`, `.kt`, `.groovy` or `.scala`
   (`a.feature:12` → `a.feature`, `(Steps.java:118)` → `(Steps.java)`);
2. replaces every run of whitespace with one space and strips both ends.

| Change | Key changes? |
|---|---|
| Adding lines above the violation, moving code within the file | no |
| Reformatting whitespace in the message | no |
| Renaming the file, class or method | yes |
| Changing the content the message quotes (tag, step text, ...) | yes |

Source: [user guide §9](../../docs/user-guide.md#9-the-baseline).

## How the project uses it

- **Deduplication.** `evaluate` keeps the first violation per key, so two violations with the same key count once.
- **Baseline.** The [baseline file](../entities/baseline-file.md) stores keys; a violation is baselined when its key
  is listed, and an entry is stale when no violation has its key.
- **Suppressions.** `match` is a Java regex *searched* (`find`, not a full match) in the key, so it must not rely on
  line numbers. The troubleshooting guide's first advice when a suppression does not apply is to check this
  ([troubleshooting](../../docs/troubleshooting.md#baseline-and-suppressions)).
- **SARIF fingerprints.** Each SARIF result has the partial fingerprint `keystoneqaGuard/v1` = `<check>:<key>`, so code
  scanning tools recognise a violation that only moved
  ([`SarifReport.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/SarifReport.java),
  [user guide §12](../../docs/user-guide.md#12-the-guard-report)).
- **A rule for check authors.** The roadmap requires every new check to produce messages that "identify the problem
  without relying on line numbers (`path: what is wrong`), so baselines and suppressions survive unrelated edits"
  ([PLANS.md](../../PLANS.md#rules-for-every-new-guard)).

The full violation text, with line numbers, is still what the failure message, the report and SARIF locations show;
only matching uses the key.

> [!NOTE]
> Open question: the key removes line numbers only after the five source extensions above. The sources do not say
> whether any check reports `file:line` for other files (for example environment `.properties` or `.yml` files); such
> a violation would keep its line number in the key.

## Examples

| Violation | Key |
|---|---|
| `features/checkout/pay-order.feature:2 Feature: unknown tag @smoke - ...` | `features/checkout/pay-order.feature Feature: unknown tag @smoke - ...` |
| `Method <...aRegisteredUser()> calls method <java.lang.Thread.sleep(long)> in (CheckoutSteps.java:42)` | `Method <...aRegisteredUser()> calls method <java.lang.Thread.sleep(long)> in (CheckoutSteps.java)` |

## See also

- [Baseline](baseline.md)
- [Suppressions](suppressions.md)
- [SARIF report](../entities/sarif-report.md)
- [Violation locator](../entities/violation-locator.md)
