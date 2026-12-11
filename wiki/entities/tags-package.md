---
title: Tags package
type: entity
summary: eu.keystoneqa.guard.tags validates the tag taxonomy (TagTaxonomy), reads tags per executable scenario with a line-based reader (GherkinTags) and offers ready-made feature checks (FeatureChecks).
sources:
  - src/main/java/eu/keystoneqa/guard/tags
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java
  - docs/checks.md
updated: 2026-12-09
---

# Tags package

`eu.keystoneqa.guard.tags` implements the two `features.*` checks of the [feature guard](feature-guard.md):
`features.tag-taxonomy` validates every feature file against the project's
[tag taxonomy](../concepts/tag-taxonomy.md), and `features.kebab-case-paths` checks the names of feature files and
folders. It has three public classes: `TagTaxonomy` (the rules), `GherkinTags` (a small tag reader for feature files)
and `FeatureChecks` (entry points that walk a features directory). None of them needs Cucumber or an environment; they
read the feature files as text.

## Classes

| Class | Responsibility |
|---|---|
| [`TagTaxonomy`](../../src/main/java/eu/keystoneqa/guard/tags/TagTaxonomy.java) | Builds the taxonomy from the `tags` section of the [rules file](rules-file.md), rejects invalid taxonomies, and validates one parsed feature. |
| [`GherkinTags`](../../src/main/java/eu/keystoneqa/guard/tags/GherkinTags.java) | Line-based reader that returns the feature tags and one entry per executable scenario with its own and inherited tags. |
| [`FeatureChecks`](../../src/main/java/eu/keystoneqa/guard/tags/FeatureChecks.java) | Lists `.feature` files, runs the taxonomy over all of them, checks kebab-case paths; also usable directly as JUnit dynamic tests. |

## How the taxonomy is built

`TagTaxonomy.from(TagsConfig)` turns each `tags.groups.<name>` entry into an immutable `TagGroup` record (name,
description, literal tags, optional regex `pattern`, placement, `min`, `max`, `required-if`, `allowed-if`). It throws
`IllegalStateException` with the prefix `Invalid tags section of keystoneqa-guards.yml:` when:

- there is no group at all, or `tags.unknown-tags` is neither `fail` nor `ignore` (default `fail`);
- a group has neither `tags` nor `pattern`, a literal tag does not match `@\S+`, or the pattern does not compile;
- `applies-to` is not `feature`, `scenario` or `any` (case-insensitive, default `any`);
- `min < 0` or `max < min` (`min` defaults to 0, `max` to unbounded);
- `required-if` is set while `min` is 0 ("has no effect");
- a literal tag is declared in two groups, or matches another group's pattern;
- a `required-if` or `allowed-if` tag belongs to no group, an `allowed-if` tag belongs to the group itself, or a
  `required-if` tag is missing from a non-empty `allowed-if` (the group "could never be satisfied").

Misspelt keys and wrong types are rejected earlier, when the YAML is read (see [guard configuration](guard-config.md)).
Overlap between two patterns is not detected; only literal tags are checked against patterns.

## How a feature is validated

`validate(ParsedFeature)` returns one message per problem:

1. Each tag on the `Feature:` line must belong to a group (else "unknown tag", only when `unknown-tags: fail`) and
   must not belong to a `scenario` group.
2. Groups with `applies-to: feature` are counted once, on the feature tags.
3. For each executable scenario, its own tags must belong to a group and not to a `feature` group. Then `scenario`
   groups are counted on the scenario's own tags (rule, scenario, outline, examples), and `any` groups on the
   *effective* tags (feature tags plus own tags).
4. A count check uses the group's `min` only when `required-if` is empty or one of its tags is in the effective tags;
   `max` always applies. An `allowed-if` check reports each tag of the group when none of the condition tags is
   present.

A tag is assigned to the first group, in declaration order, whose literals or pattern contain it. The messages
("requires exactly 1 tag(s) of [@api, @ui], found 0 []", "at least 1 (because of [@api])") are composed from the
group's description, the allowed literals and `/pattern/`, and the expected count.

## How GherkinTags reads a file

`GherkinTags.parse` walks the lines once, stripped:

- blank lines and lines starting with `#` are skipped; a line starting with `@` adds its tags to a *pending* set (a
  trailing ` #` comment is cut off);
- `Feature:` takes the pending tags as feature tags; `Rule:` takes them as rule tags and ends any outline;
- `Scenario:` / `Example:` produce one scenario with rule tags plus pending tags; `Scenario Outline:` /
  `Scenario Template:` open an outline;
- each `Examples:` / `Scenarios:` block becomes its own executable scenario named `<outline> [Examples: ...]`, with
  outline tags plus the block's tags; an `Examples:` without an outline throws `IllegalStateException`;
- `Background:` only clears the pending tags; every other line is ignored.

Limits visible in the code: only English keywords are recognised, and doc strings are not tracked, so a doc-string
line starting with `@` or with a keyword is read as structure. The Javadoc states that Cucumber stays the
authoritative parser and that [`steps.coverage`](steps-package.md) proves the files still parse. The
[Gherkin package](gherkin-package.md) has a second, richer reader used by the `gherkin.*` and `references.*` checks.

> [!NOTE]
> Open question: the `gherkin.*` checks skip features with a non-English `# language:` header, but `GherkinTags`
> has no such filter. The sources do not say how `features.tag-taxonomy` is meant to behave on non-English feature
> files, where no `Feature:` or `Scenario:` line is recognised.

## FeatureChecks

- `featureFiles(dir)` walks the directory recursively and returns the `.feature` files sorted; the
  [project scan](project-scan.md) uses it too.
- `tagViolations(dir, taxonomy)` reads every file with `GherkinTags`, located as `<dir name>/<relative path>:<line>`,
  and returns all violations. This is what the feature guard calls, after failing when the rules file does not exist.
- `kebabCaseViolations(dir)` checks every path segment below the directory (folders and the file name without
  `.feature`) against `[a-z0-9]+(-[a-z0-9]+)*`, one message per offending segment.
- `tagTaxonomyTests` and `assertKebabCasePaths` wrap the same logic as JUnit `DynamicTest`s and assertions, for extra
  checks on a second feature directory (see [custom checks](../concepts/custom-checks.md)).

## Checks served

| Check id | Method |
|---|---|
| `features.tag-taxonomy` | `FeatureChecks.tagViolations` + `TagTaxonomy.validate` |
| `features.kebab-case-paths` | `FeatureChecks.kebabCaseViolations` |

Both are wired in `KeystoneFeatureGuard` and run through [enforcement](enforcement.md) with severity, baseline and
suppressions. User-facing descriptions are in the
[checks reference](../../docs/checks.md#featurestag-taxonomy).

## See also

- [Tag taxonomy](../concepts/tag-taxonomy.md)
- [Feature guard](feature-guard.md)
- [Gherkin package](gherkin-package.md)
- [Steps package](steps-package.md)
- [Generic tagging](../decisions/generic-tagging.md)
