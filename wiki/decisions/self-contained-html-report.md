---
title: Self-contained HTML report
type: decision
summary: report.html embeds its stylesheet, script and chart and uses only system fonts, so it opens offline, from a CI artifact and behind a firewall.
sources:
  - src/main/java/eu/keystoneqa/guard/enforcement/HtmlReport.java
  - src/main/resources/META-INF/keystoneqa/report/report.css
  - src/main/resources/META-INF/keystoneqa/report/report.js
  - docs/user-guide.md
  - docs/installation.md
  - CHANGELOG.md
updated: 2026-12-09
---

# Self-contained HTML report

This decision is about the shape of `report.html`, the page the guards write for people: a single file that loads
nothing from anywhere else. The implementation is the [HTML report](../entities/html-report.md).

## Context

The report is read in places with limited access: locally from `target/keystoneqa-guards`, and from CI pipeline
artifacts ([installation 9](../../docs/installation.md#9-ci-pipeline)). The user guide gives the reason directly:
"no external fonts, scripts or styles, so it opens offline, from a CI artifact and behind a firewall"
([user guide 12](../../docs/user-guide.md#12-the-guard-report)). The `HtmlReport` Javadoc says the same ("so it opens
offline and as a CI artifact"), and the [changelog](../../CHANGELOG.md#unreleased) lists the page as
"Self-contained (works offline)".

## Decision

- `report.css` and `report.js` live in the jar under `META-INF/keystoneqa/report/` and are inlined into `<style>` and
  `<script>` elements of every page.
- The ring chart is inline SVG; the per-guard bars are styled `<span>` elements.
- Fonts are system font stacks (`"Segoe UI"`, `system-ui`, ...; `Consolas`, `Menlo`, ... for code); there are no web
  fonts and no `@import` or `url(...)` references.
- Links to the files a violation is about are relative to the report directory, so they work when the page is opened
  from `target/keystoneqa-guards` and survive moving the project ([guard report](../entities/guard-report.md)).
- The only absolute URLs are links to the checks reference on GitHub ("How this check works", footer), which the page
  does not need in order to render.

## Consequences

- One file to archive or attach; it renders the same without network access.
- Every page carries the full stylesheet and script; the page is rebuilt after every check
  ([guard report](../entities/guard-report.md)).
- Interactivity is optional: without script the filter and search toolbar is hidden and the rest of the page still
  works, with failing and warning checks open by default.
- Light and dark themes (dark by default, with a toggle), responsive layout, reduced motion and print come from the inlined stylesheet, not from a
  framework.
- The approach matches the library's general stance of making no network calls
  ([no network access](no-network-access.md)).

## Alternatives

> [!NOTE]
> Open question: the sources do not discuss alternatives (for example a page with separate asset files or a CDN
> stylesheet) or why they were rejected beyond the offline argument above.

## See also

- [HTML report](../entities/html-report.md)
- [Guard report](../entities/guard-report.md)
- [CI integration](../concepts/ci-integration.md)
- [No network access](no-network-access.md)
