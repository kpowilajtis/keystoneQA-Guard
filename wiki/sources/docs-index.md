---
title: Documentation index
type: source
summary: The table of contents of docs/; one line per document with its audience, plus where to start for four typical situations.
sources:
  - docs/README.md
updated: 2026-12-09
---

# Documentation index

[`docs/README.md`](../../docs/README.md) is the entry page of the user documentation. It lists the six documents in
`docs/` with the reader each is written for, links the project files outside `docs/`, and suggests a starting point
for four common situations.

## Summary

| Document | For | Wiki page |
|---|---|---|
| Installation manual | Everyone setting up a project | [Installation manual](docs-installation.md) |
| User guide | Test engineers and leads | [User guide](docs-user-guide.md) |
| Configuration reference | Looking up a key | [Configuration reference](docs-configuration.md) |
| Checks reference | Fixing a violation | [Checks reference](docs-checks.md) |
| Troubleshooting | Something does not work | [Troubleshooting](docs-troubleshooting.md) |
| Development guide | Maintainers of the library | [Development guide](docs-development.md) |

Also linked: the [changelog](changelog.md), the roadmap in [PLANS.md](plans.md), `CONTRIBUTING.md` and
`SECURITY.md` ([community files](community-files.md)), and the working consumer projects in `src/it`
([integration tests](integration-tests.md)).

## Key points

[Where to start](../../docs/README.md#where-to-start):

- **New project, API tests only:** installation, then user guide section 2.
- **New project with Cucumber:** installation, then user guide sections 3 and 5 (tag taxonomy, see
  [tag taxonomy](../concepts/tag-taxonomy.md)).
- **Existing suite with many violations:** user guide section 11 ([adoption](../concepts/adoption.md)).
- **The build fails on a guard:** user guide section 7 and the checks reference.

The checks reference is described as covering all 39 checks.

## Pages fed

[Overview](../overview.md), and the other `sources/` pages it points to.

## See also

- [README](readme.md)
- [Installation manual](docs-installation.md)
- [Troubleshooting](docs-troubleshooting.md)
