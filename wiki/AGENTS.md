# Wiki schema

This directory is the project wiki of keystoneqa-guard: a persistent, interlinked knowledge base that an LLM agent
writes and maintains, following the
[LLM wiki pattern](https://gist.github.com/karpathy/442a6bf555914893e9891c11519de94f). People read it, ask questions
against it and decide what it should cover; the agent does the writing, cross-referencing and bookkeeping.

Read this file before you change anything under `wiki/`.

## Layers

| Layer | Where | Who writes it |
|---|---|---|
| Raw sources | The repository itself: `README.md`, `CHANGELOG.md`, `PLANS.md`, the community files, `docs/`, `pom.xml`, `src/main/`, `src/it/`, `.github/`. The exact scope is `SCOPE` in `tools/wiki.py`. | Maintainers. The wiki never edits them. |
| Wiki | `wiki/` except this file and `tools/` | The agent. People correct it by asking the agent, not by hand. |
| Schema | This file and `tools/wiki.py` | People and agent together, when a convention changes. |

The raw sources are the truth. When a wiki page and a source disagree, the source wins and the page is fixed. When
two sources disagree (for example a doc and the code), the wiki records the contradiction; it does not pick a side.

## Layout

```
wiki/
  AGENTS.md        this schema
  index.md         catalog of every page, by category, with a one-line summary
  log.md           append-only timeline of ingests, queries and lint passes
  overview.md      the synthesis: what the project is and how the parts fit
  sources/         one summary per raw source document or source group
  entities/        concrete things: guards, engine components, packages, files
  concepts/        ideas the project is built on: drift, severity, baseline, tag taxonomy ...
  decisions/       why the project is the way it is (context, decision, consequences)
  gotchas/         traps found in practice, with the symptom, the cause and the fix
  questions/       answers to questions worth keeping, filed back from conversations
  sources.lock     content hashes of the raw sources at their last ingest (managed by the tool)
  tools/wiki.py    status, stamp, lint and search
```

## Page format

Every page except `index.md` and `log.md` starts with YAML front matter:

```yaml
---
title: Feature guard
type: entity            # overview | source | entity | concept | decision | gotcha | question
summary: Runs the features.* and steps.* checks on feature files and step definitions.
sources:                # repository paths (files or directories) this page is based on
  - docs/checks.md
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneFeatureGuard.java
updated: 2026-12-09     # date of the last change to this page
---
```

- `type` matches the directory (`entities/` holds `entity` pages, and so on). `overview.md` has type `overview`.
- `summary` is one sentence; `index.md` repeats it.
- `sources` lists only paths that exist, relative to the repository root. A page about a source lists that source.
  A `question` page that only combines other pages has `sources: []`.
- File names are lower-case kebab-case. Checks live on their guard's page, not on pages of their own.

Body:

- `# Title` equal to `title`, then one paragraph that says what the thing is, written so that someone who lands on
  the page cold understands it.
- Short sections with `##` headings. Tables for catalogues (checks, properties, files).
- Link other wiki pages with relative Markdown links (`[baseline](../concepts/baseline.md)`), never `[[wikilinks]]`,
  so the wiki renders on GitHub and in Obsidian alike. Link the first mention of a page on every page, not every
  mention.
- Link raw sources the same way, relative to the page (`[checks reference](../../docs/checks.md#gherkin-checks)`),
  with an anchor when the claim comes from one section. Anchors follow GitHub: lower case, punctuation other than
  `-` and `_` removed, spaces replaced by `-`.
- End with `## See also`, listing the closest related pages.
- Claims must be backed by a listed source. Write what the project does, not what it should do; plans go on pages
  about the roadmap and say they are plans.
- Contradictions and gaps are marked so that a search finds them:
  - `> [!WARNING]` followed by `> Contradiction: ...` names the two sources and what each says;
  - `> [!NOTE]` followed by `> Open question: ...` records something the sources do not answer.
- Plain English, sentence case headings, no marketing. The wiki is public: no secrets, internal hostnames, customer
  names or personal data, even when a file on someone's machine contains them.

Page types:

| Type | Holds | Typical sections |
|---|---|---|
| `source` | What one raw source says and which pages it feeds | Summary, Key points, Pages fed |
| `entity` | One guard, component, package or file | What it is, Behaviour, Configuration, Where in the code, See also |
| `concept` | One idea used across the project | Definition, How the project uses it, Examples, See also |
| `decision` | One design decision | Context, Decision, Consequences, Alternatives |
| `gotcha` | One trap | Symptom, Cause, Fix, How it was found |
| `question` | One answered question | Question, Answer, Pages used |

## Workflows

### Ingest

Run when a raw source is new or changed. `python wiki/tools/wiki.py status` lists them.

1. Read the source in full. For code, read the classes, not only their Javadoc.
2. Write or update its page in `sources/` (code without a document of its own feeds the `entity` pages directly).
3. Update every entity, concept, decision and gotcha page the source touches; create pages for important things
   that have none. One source often touches ten pages.
4. Check the claims you touch against the other sources. Record contradictions instead of resolving them silently.
5. Update `index.md` (new pages, changed summaries) and `overview.md` if the big picture changed.
6. Run `python wiki/tools/wiki.py stamp <paths>` for the sources you ingested.
7. Append to `log.md`.
8. Run `python wiki/tools/wiki.py lint` and fix what it reports.

### Query

1. Read `index.md`, then the pages it points to; use `python wiki/tools/wiki.py search <words>` when the index is not
   enough. Go to the raw sources only for details the wiki lacks, and then ingest what you learned.
2. Answer with links to the wiki pages and sources you used.
3. When the answer is worth keeping (a comparison, an analysis, a how-to that spans several pages), file it in
   `questions/`, link it from the pages it draws on and from `index.md`, and log it.

### Lint

Run on request, and after every ingest.

1. `python wiki/tools/wiki.py lint` checks front matter, broken links and anchors, orphan pages, the index, and pages
   whose sources changed since they were stamped. Fix every error.
2. Then read for what the tool cannot see: contradictions between pages, claims that newer sources superseded,
   concepts mentioned on several pages without a page of their own, missing cross-links, and questions the wiki
   cannot answer yet. Fix them, or record them as open questions.
3. Log the pass with what was found and fixed.

## Log format

`log.md` is append-only, newest entry last. Every entry starts with a heading that tools can grep:

```
## [2026-12-09] ingest | docs/checks.md
```

Kinds: `ingest`, `query`, `lint`, `schema`. The body lists the pages created and updated, contradictions found and
open questions raised. `grep "^## \[" wiki/log.md | tail -5` shows the last five entries.

## Tool

`tools/wiki.py` needs only Python 3.9 or later, run from the repository root:

| Command | Does |
|---|---|
| `python wiki/tools/wiki.py status` | Lists raw sources that are new, changed or deleted since their last stamp. |
| `python wiki/tools/wiki.py stamp [paths...]` | Records the current content of the given sources (all in scope when none) in `sources.lock`. |
| `python wiki/tools/wiki.py lint [--strict]` | Checks the wiki. Errors exit with 1; stale pages are warnings, and errors with `--strict`. |
| `python wiki/tools/wiki.py search <words>` | Ranks pages by the words, with title and summary weighted higher. |

CI runs `lint`, so a broken link or a page missing from the index fails the build. Staleness does not; keeping the
wiki current is part of ingesting.
