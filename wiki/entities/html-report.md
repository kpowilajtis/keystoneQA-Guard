---
title: HTML report
type: entity
summary: HtmlReport renders report.html, a self-contained page with the verdict, a ring chart, a bar per guard, one section per guard with its checks and violations, file links, status filters and search.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/HtmlReport.java
  - src/main/resources/META-INF/keystoneqa/report/report.css
  - src/main/resources/META-INF/keystoneqa/report/report.js
  - docs/user-guide.md
  - CHANGELOG.md
updated: 2026-12-09
---

# HTML report

`HtmlReport` (public, in `eu.keystoneqa.guard.enforcement`) renders the guard results as `report.html`, the page
people read in a browser. The [guard report](guard-report.md) rewrites it after every check, passing or failing, from
all `checks/*.json`, and a failing check's message names its absolute path. The page is self-contained: the
stylesheet [`report.css`](../../src/main/resources/META-INF/keystoneqa/report/report.css) and the script
[`report.js`](../../src/main/resources/META-INF/keystoneqa/report/report.js) are read from the jar and inlined, the
ring chart is inline SVG, and fonts are the brand stack `Inter, system-ui, sans-serif` without an embedded font file.
The keystoneQA Guard logo (`logo.svg`) is inlined in the header and the Guard favicon (`favicon.svg`) as a
`data:` URI. The favicon is an unmodified brand release 1.0 asset; the logo is the Guard lockup cut from the brand
overview, with \
[self-contained HTML report](../decisions/self-contained-html-report.md). The
[changelog](../../CHANGELOG.md#unreleased) introduces the page in the unreleased version.

## Layout

| Part | Content |
|---|---|
| Header band | a Guard green stripe on top, the keystoneQA Guard logo with "Check report", the latest evaluation time of all checks, the library version when the jar has an `Implementation-Version`, and the theme toggle; the page title ends in "keystoneQA Guard report" |
| Summary panel | a status badge (*Build fails*, *Passes with warnings*, *Passes*, *Switched off*, or *Not run*), the headline (for example *5 of 39 checks fail*), a lead sentence, and four figures: new violations, baselined, suppressed, housekeeping (stale baseline entries + expired + unused suppressions) |
| Ring chart | one segment per status (fail, warn, pass, off) with a legend; the centre shows the pass rate of the checks that ran |
| *Checks per guard* table | one row per guard: a stacked bar of its check statuses, fail / warn / pass / off counts and new violations |
| Side menu | one entry per guard with a badge of its status |
| Toolbar | status filter buttons (disabled when no check has that status) and a search box |
| Guard sections | one per guard, with its description and tallies; each check is a collapsible row |
| Footer | how many results the page is built from, the note that a check that did not run keeps its last result until the next clean build, and a link to the checks reference |

## Guards and checks

- **Grouping by id prefix.** `features.*` and `steps.*` go to the Feature guard; `gherkin.*`, `references.*`,
  `architecture.*` and `code.*` to their guards. Any other prefix gets a section of its own named
  "*Prefix* checks", "Checks added by the project", after the built-in guards
  ([custom checks](../concepts/custom-checks.md)).
- **Order.** Guards in the order above; within a guard, checks by status (fail, warn, pass, off), then by id.
- **Guard status** for the menu: fail if any check fails, else warn, else pass (a guard whose checks are all off shows
  off).
- **Check row.** Status badge, check id, number of housekeeping problems, and counts of new, baselined and suppressed
  violations. Failing and warning checks are open by default. The body shows the severity, the evaluation time,
  "baseline regenerated in this run" when applicable, and a "How this check works" link to the check's section of
  [`docs/checks.md`](../../docs/checks.md).
- **Lists**, each with a count and a hint on what to do: new violations, stale baseline entries, expired suppressions,
  unused suppressions (problems), then suppressed and baselined (accepted). Each item shows the violation and, when
  the [violation locator](violation-locator.md) finds one, its `file:line` as a link relative to the report directory.
- Every status badge has a glyph and a word as well as a colour; all text is HTML-escaped.

## Script and style

`report.js` (inlined) adds a `js` class to the document; without script the toolbar is hidden. It implements:

- filtering by status and a case-insensitive search over the text of each check; guards and menu entries with no
  match are hidden, and checks opened by a search are closed again when the search is cleared; Escape clears it;
- navigation to `#check-<id>` or `#guard-<key>`: resets the filters when the target is hidden and opens the check;
- highlighting the guard in the side menu that is currently in view (`IntersectionObserver`);
- the light/dark theme toggle, which sets `data-theme` on `<html>` and remembers the choice in `localStorage`.
  A small script in the head applies the saved choice before the page paints.

`report.css` uses the keystoneQA brand release 1.0 tokens (`--kqa-*`) with the brand's light and dark roles. The page opens
in the dark theme (`data-theme="dark"`) unless the reader chose light before; print is always light. Statuses always carry a word and a glyph, never colour
alone. It has responsive layouts at 1080,
900 and 680 pixels, turns off the ring animation under `prefers-reduced-motion`, and has print styles that hide the
toolbar and menu.

## Where in the code

[`HtmlReport.java`](../../src/main/java/eu/keystoneqa/guard/enforcement/HtmlReport.java), `render(results, locator,
links)`. The resources are loaded once, in static fields, from `/META-INF/keystoneqa/report/`; a missing resource
throws `IllegalStateException`.

## See also

- [Guard report](guard-report.md)
- [Self-contained HTML report](../decisions/self-contained-html-report.md)
- [SARIF report](sarif-report.md)
- [Check status](../concepts/check-status.md)
- [Housekeeping problems](../concepts/housekeeping-problems.md)
