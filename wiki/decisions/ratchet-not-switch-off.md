---
title: Ratchet, not switch-off
type: decision
summary: New checks ship enabled at fail; projects adopt them with a generated baseline or with expiring suppressions rather than by switching them off, so existing debt is frozen and only new drift fails.
sources:
  - PLANS.md
  - CHANGELOG.md
  - README.md
  - docs/user-guide.md
  - src/main/java/eu/keystoneqa/guard/config/Severity.java
  - src/main/resources/META-INF/keystoneqa/guards-defaults.yml
updated: 2026-12-09
---

# Ratchet, not switch-off

## Context

Drift builds up slowly in long-lived test projects ([drift](../concepts/drift.md)). An existing suite "will not pass
all checks on the first run" ([user guide §11](../../docs/user-guide.md#11-adopting-the-guards-on-an-existing-suite)),
so a new check that fails immediately would either block delivery or be switched off - and a check that is off stops
no new drift either.

## Decision

From the [roadmap rules for every new guard](../../PLANS.md#rules-for-every-new-guard):

> **Ship enabled where possible.** New checks default to `fail`. A project adopts them with a baseline
> (`-Dkeystoneqa.guard.baseline.update=true`) or with suppressions, not by switching them off.

The [baseline](../concepts/baseline.md) is "the ratchet that lets you introduce a check on a suite that does not
comply yet" ([user guide §9](../../docs/user-guide.md#9-the-baseline)): "what exists is accepted, nothing new may be
added, and the file can only shrink." The `Severity` javadoc describes the same path: `warn`, then `fail`
with a baseline of the existing violations, then down to zero. The [README](../../README.md) states it for users:
"a generated baseline accepts today's violations and fails only on new ones, and reviewed, expiring suppressions
document individual exceptions."

## Consequences

- Every check in [`guards-defaults.yml`](../../src/main/resources/META-INF/keystoneqa/guards-defaults.yml) defaults to
  `fail`, and the CHANGELOG tells projects to adopt the new checks with
  `-Dkeystoneqa.guard.baseline.update=true`.
- The ratchet only turns one way: stale baseline entries and unused or expired suppressions fail a `fail` check
  ([housekeeping problems](../concepts/housekeeping-problems.md)), so fixed debt cannot come back unnoticed.
- `off` remains available but is reserved for checks that do not apply to the project at all; it is reported as a
  skipped test naming the setting, and "`off` is a team decision" ([team practices](../concepts/team-practices.md)).
- Violation messages are line-independent so baseline and suppressions survive unrelated edits
  ([violation identity](../concepts/violation-identity.md)).
- Checks that need project input (`references.tag-targets`, `references.path-matches-service`) are inactive until
  configured rather than off ([generic tagging](generic-tagging.md)).

> [!WARNING]
> Contradiction: the [CHANGELOG](../../CHANGELOG.md) announces "29 new checks, all defaulting to `fail`", but the
> checks it lists add up to 28 (8 `gherkin`, 8 `references`, 5 `steps`, 7 `code`), and
> [PLANS](../../PLANS.md) says the implemented sections hold "28 checks".

## Alternatives

The alternatives named in the sources are the other options for handling violations
([user guide §8](../../docs/user-guide.md#8-dealing-with-violations)): `warn` (see the size of a problem without
enforcing it) and `off` (the check does not apply). The guide uses `warn` only as the first, temporary step of
[adoption](../concepts/adoption.md). The sources do not record further alternatives, such as shipping new checks as
`warn` by default.

## See also

- [Baseline](../concepts/baseline.md)
- [Adoption](../concepts/adoption.md)
- [Severity](../concepts/severity.md)
- [Suppressions](../concepts/suppressions.md)
- [Roadmap](../concepts/roadmap.md)
