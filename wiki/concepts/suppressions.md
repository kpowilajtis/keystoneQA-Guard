---
title: Suppressions
type: concept
summary: Hand-written, reviewed exceptions in keystoneqa-guards.yml - check, match regex, reason, issue and until date - that accept specific violations until they expire; expired and unused ones fail the check.
sources:
  - src/main/java/eu/keystoneqa/guard/config/SuppressionConfig.java
  - src/main/java/eu/keystoneqa/guard/config/GuardConfig.java
  - src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java
  - docs/user-guide.md
  - docs/configuration.md
  - docs/troubleshooting.md
updated: 2026-12-09
---

# Suppressions

A *suppression* is "an individual, reviewed exception: this violation is accepted, for this reason, until this ticket
is done" ([user guide §10](../../docs/user-guide.md#10-suppressions)). Suppressions are entries of the `suppressions`
list in the [rules file](../entities/rules-file.md). Unlike the generated [baseline](baseline.md), each one is
written by hand, documents a reason and a ticket, and expires. An expired suppression, or one that matches nothing,
fails its check.

## Definition

All five fields are required ([configuration reference](../../docs/configuration.md#suppressions)):

| Field | Meaning |
|---|---|
| `check` | Check id, one of the 39 ([check](check.md)). |
| `match` | Java regex, searched (`find`, not a full match) in the [violation key](violation-identity.md): the text without line numbers, whitespace collapsed. |
| `reason` | Why the violation is accepted. |
| `issue` | Ticket that removes the suppression. |
| `until` | Last day the suppression applies, `yyyy-mm-dd`. |

```yaml
suppressions:
  - check: architecture.no-thread-sleep
    match: 'LegacyPollingSteps'
    reason: legacy polling, replaced by the Waiter
    issue: ORDERS-1234
    until: 2026-06-30
```

## How the project uses it

### Validation

`GuardConfig` validates every entry when the rules are loaded; any error fails every guard with
`Invalid keystoneqa-guards.yml at suppressions[N]` followed by `: empty entry`, `: '<field>' is required`,
`.check: unknown check '...' (known: [...])`, `.match: invalid regex: ...` or
`.until: '...' is not a date (yyyy-mm-dd)` ([guard config](../entities/guard-config.md#semantic-validation)).
Because `suppressions` is a list, a project file replaces the (empty) default list as a whole.

### Evaluation

For each check, `GuardEnforcer` ([`GuardEnforcer.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/GuardEnforcer.java)):

1. splits the check's suppressions into **expired** (`until` before today) and **active** (today up to and including
   `until`);
2. gives each violation to the first active suppression whose `match` is found in its key; the violation is then
   *suppressed*, listed as `<violation> <- suppressed by '<match>' (<issue>, until <until>): <reason>`;
3. reports active suppressions that matched no violation as **unused**.

Expired and unused suppressions are [housekeeping problems](housekeeping-problems.md): they fail the check under
`fail` and are reported under `warn`. From the day after `until`, the violations of an expired suppression count as
new (or baselined) again. An expired suppression is not also reported as unused.

Precedence: suppressed > baselined > new. A violation that is both suppressed and baselined is reported as
suppressed, and its baseline entry is not stale ([troubleshooting](../../docs/troubleshooting.md#baseline-and-suppressions)).
A baseline regeneration does not record suppressed violations.

### Writing a good suppression

- One suppression can match several violations; keep `match` as narrow as possible: a class or method name, a feature
  file, a tag ([user guide §10](../../docs/user-guide.md#10-suppressions)).
- Copy part of the violation message into `match`, without the line number, and escape regex characters. Single quotes
  keep backslashes as written.
- Keep `until` short, weeks not years: "A renewed suppression is a conscious decision; a forgotten one fails"
  ([team practices](team-practices.md)).
- Remove the suppression when the violation is fixed; otherwise it becomes unused and fails.

### When to use one

Use a suppression "for a specific, deliberate decision that someone owns", and the baseline "for anonymous existing
debt when you introduce a check". Suppressions rank after fixing and changing the rules in the user guide's order of
options ([user guide §8](../../docs/user-guide.md#8-dealing-with-violations), [baseline](baseline.md#baseline-or-suppression)).

### Limits

Suppressions are only possible for the 39 known check ids. Checks a project writes itself cannot be suppressed in
`keystoneqa-guards.yml`, but `GuardEnforcer` accepts a list of `SuppressionConfig` from anywhere
([custom checks](custom-checks.md)).

## Examples

A suppression for a feature-file tag ([configuration reference](../../docs/configuration.md#suppressions)):

```yaml
  - check: features.tag-taxonomy
    match: 'features/legacy/.*unknown tag @manual'
    reason: manual test cases are migrated to the test management tool
    issue: ORDERS-1300
    until: 2026-03-31
```

## See also

- [Baseline](baseline.md)
- [Housekeeping problems](housekeeping-problems.md)
- [Violation identity](violation-identity.md)
- [Team practices](team-practices.md)
