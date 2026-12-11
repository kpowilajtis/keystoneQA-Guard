---
title: Gherkin package
type: entity
summary: eu.keystoneqa.guard.gherkin parses feature files without Cucumber (GherkinFeature) and implements the eight gherkin.* quality checks (GherkinChecks).
sources:
  - src/main/java/eu/keystoneqa/guard/gherkin
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneGherkinGuard.java
  - src/main/java/eu/keystoneqa/guard/engine/ProjectScan.java
  - docs/checks.md
updated: 2026-12-09
---

# Gherkin package

`eu.keystoneqa.guard.gherkin` holds the feature file model used by the [Gherkin guard](gherkin-guard.md) and the
[reference guard](reference-guard.md). `GherkinFeature` is a line-based parser that turns a `.feature` file into
records (feature, backgrounds, scenarios, steps with tables and doc strings, examples) without depending on Cucumber;
`GherkinChecks` implements the `gherkin.*` checks on top of it and provides helpers the
[references package](references-package.md) reuses.

## Classes

| Class | Responsibility |
|---|---|
| [`GherkinFeature`](../../src/main/java/eu/keystoneqa/guard/gherkin/GherkinFeature.java) | Record of one feature file plus nested records `Step`, `Background`, `Examples`, `Scenario`; `read` and `parse` build it. |
| [`GherkinChecks`](../../src/main/java/eu/keystoneqa/guard/gherkin/GherkinChecks.java) | The eight `gherkin.*` checks, `effectiveKeyword`, `expandedSteps` and the `Located` record (line, label, text). |

The [project scan](project-scan.md) reads every `.feature` file below `keystoneqa.guard.features-dir` once with
`GherkinFeature.read(dir, file)` and shares the list between guards. Locations are `<features dir name>/<relative
path>:<line>`, for example `features/login/sign-in.feature:12`.

## How the parser works

`GherkinFeature.parse` feeds each line to a private, mutable `Parser` and builds immutable records at the end. Per
stripped line:

| Line | Effect |
|---|---|
| inside a doc string | appended (stripped) until a line starting with the same fence (`"""` or ```` ``` ````), which closes it and stores it on the last step |
| empty | ignored |
| `#...` | comment; before the `Feature:` line, `# language: xx` sets `english` to whether `xx` starts with `en` |
| `@...` | tags added to a pending list (a trailing ` #` comment is cut off) |
| `"""` or ```` ``` ```` after at least one step | opens a doc string (the rest of the fence line is dropped) |
| `Feature:` | name, line and pending tags; following free lines become the description |
| `Rule:` | rule tags from pending tags; resets the rule background and the current scenario |
| `Background:` | new background of the feature, or of the current rule; pending tags are discarded |
| `Scenario Outline:`, `Scenario Template:`, `Scenario:`, `Example:` | new scenario with rule tags plus pending tags, and references to the current feature and rule backgrounds |
| `Examples:` / `Scenarios:` | new examples block with pending tags, attached to the current scenario |
| `\|...` | table row: examples header, then rows; otherwise a data table row of the last step |
| `Given `, `When `, `Then `, `And `, `But `, `* ` | step of the current background or scenario (keyword needs a trailing space) |
| other text | description while still below the `Feature:` line, otherwise ignored |

Table cells are split on unescaped pipes; `\|`, `\\` and `\n` are unescaped, and text after the last pipe is
dropped. A scenario's `background` is the steps of the feature background followed by those of its rule background;
its `tags` are the rule's plus its own (feature tags stay on the feature). A scenario with an examples block counts as
an outline whatever its keyword.

Limits visible in the code:

- Only English keywords are understood. A file with a `# language:` header not starting with `en` is marked
  `english = false`, and every `gherkin.*` check skips it. The `references.*` checks do not filter on language.
- Doc strings lose their indentation and media type; a doc string is only recognised after a step.
- Descriptions of rules, scenarios and examples are not kept. An `Examples:` block without a scenario is parsed but
  attached to nothing.
- The Javadoc names Cucumber as the authoritative parser: [`steps.coverage`](steps-package.md) proves the files
  parse. The [tags package](tags-package.md) has a separate, smaller reader for the tag taxonomy.

## The checks

Every check method takes the parsed features, keeps the English ones, and returns one message per problem prefixed
with its location, so the messages work as keys for the [baseline](../concepts/baseline.md) and
[suppressions](../concepts/suppressions.md).

| Check id | Method | Algorithm |
|---|---|---|
| `gherkin.banned-phrases` | `bannedPhrases(features, phrases)` | Compiles each `pattern` of `gherkin.banned-phrase-list`; searches the feature name, scenario names and every background and scenario step (text, table cells, doc string). One violation per text and pattern, quoting the first match and the configured `reason`. |
| `gherkin.single-when` | `singleWhen(features)` | Resolves `And`/`But`/`*` to the previous keyword (`effectiveKeyword`, starting from `Given`) and counts transitions into `When`; more than one block is a violation. Backgrounds are not included. |
| `gherkin.max-steps` | `maxSteps(features, limit)` | Background steps plus scenario steps greater than `gherkin.max-steps-limit`. |
| `gherkin.unique-scenario-names` | `uniqueScenarioNames(features, scope)` | Key is the name stripped, whitespace collapsed and lower case; the seen-map is cleared per feature unless scope is `project`. Repeats point at the first occurrence. |
| `gherkin.scenario-outline-rows` | `scenarioOutlineRows(features, minRows)` | For outlines: total rows over all examples blocks below the minimum; header columns not used as `<placeholder>` in the scenario name or steps (text, tables, doc strings); placeholders without a column. |
| `gherkin.no-empty-feature` | `noEmptyFeature(features)` | No `Feature:` line (then nothing else is checked), blank description, no scenarios, scenarios without steps. |
| `gherkin.title-case` | `titleCase(features, style, exceptions)` | See below. |
| `gherkin.background-size` | `backgroundSize(features, limit)` | Feature and rule backgrounds with more steps than the limit, and each background step whose effective keyword is not `Given`. |

### Title case

`titleProblem` checks feature and scenario names:

1. Empty name: "no name". A name ending in `.` but not `...`: "ends with a period". Style `any` stops here.
2. Quoted text (`"..."`) and placeholders (`<...>`) are removed; the rest is split on whitespace and each word trimmed of
   leading and trailing non-alphanumerics.
3. The first word must not start lower case unless it is listed in `gherkin.title-case-exceptions`.
4. In `sentence` style, a later word that matches `\p{Lu}\p{Ll}+.*` (capital then lower case) is reported unless it
   follows a word ending in `:` or a standalone `-`, or is an exception. Acronyms such as `API` do not match the
   pattern and pass.
5. In `title` style, a later word starting lower case is reported unless it is one of the minor words (`a`, `an`,
   `and`, `as`, `at`, `but`, `by`, `for`, `from`, `in`, `into`, `is`, `nor`, `of`, `on`, `or`, `per`, `the`, `to`,
   `vs`, `via`, `with`), follows a break, or is an exception.

Only the first problem of a name is reported.

### Helpers for other packages

- `effectiveKeyword(step, previous)` returns `Given`, `When` or `Then` for any step.
- `expandedSteps(scenario)` returns the background steps, then either the scenario's steps or, for an outline, every
  step once per example row with `<column>` placeholders replaced by the row's values. The
  [references package](references-package.md) uses it to find personas in outlines.

## See also

- [Gherkin guard](gherkin-guard.md)
- [Tags package](tags-package.md)
- [References package](references-package.md)
- [Project scan](project-scan.md)
- [Violation identity](../concepts/violation-identity.md)
