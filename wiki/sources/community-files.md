---
title: Community files
type: source
summary: CONTRIBUTING, SECURITY, CODE_OF_CONDUCT, NOTICE, LICENSE, the issue and pull request templates and the Dependabot configuration.
sources:
  - CONTRIBUTING.md
  - SECURITY.md
  - CODE_OF_CONDUCT.md
  - NOTICE
  - LICENSE
  - .github/ISSUE_TEMPLATE
  - .github/pull_request_template.md
  - .github/dependabot.yml
updated: 2026-12-09
---

# Community files

The community files tell people outside the core team how to ask, report, contribute and disclose vulnerabilities,
and set the licence. They are [`CONTRIBUTING.md`](../../CONTRIBUTING.md), [`SECURITY.md`](../../SECURITY.md),
[`CODE_OF_CONDUCT.md`](../../CODE_OF_CONDUCT.md), [`NOTICE`](../../NOTICE), the Apache 2.0 `LICENSE`, the GitHub issue
forms, the pull request template and the Dependabot configuration.

## Summary

| File | Says |
|---|---|
| `CONTRIBUTING.md` | Questions and ideas go to Discussions; bugs use the *Bug report* form with a minimal reproduction; new checks start with a *Feature request* and must be configurable rather than hard-code conventions; security issues follow `SECURITY.md`. It points to this wiki and to the root `AGENTS.md` for coding agents. Pull requests: branch from `main`, one check or fix per pull request, tests, documentation and a line under *Unreleased* in the changelog, `mvn verify` passing (CI runs JDK 17, 21 and 25). Contributions are licensed under Apache 2.0. |
| `SECURITY.md` | Fixes for the latest minor version; before 1.0 only the latest release. Report privately through GitHub private vulnerability reporting; acknowledgement within five working days, assessment with a planned fix date within two weeks; reporters are credited unless they prefer not to be. Scope: the library runs in the test JVM, reads test sources, resources and configuration, makes no network calls and needs no secrets; relevant reports include crafted input files leading to code execution, or reports that leak content or run script from checked content. |
| `CODE_OF_CONDUCT.md` | Contributor Covenant 2.1. Reports go privately to the maintainers through a private security advisory or by e-mail. |
| `NOTICE` | Product name and copyright of the KeystoneQA contributors; Apache License 2.0. |
| `.github/ISSUE_TEMPLATE/bug_report.yml` | Required: library version, Java, build tool, JUnit and Cucumber versions, what happened (ideally from `report.md`) and what was expected. Optional: check id, the relevant part of `keystoneqa-guards.yml`, minimal input. Label `bug`. |
| `.github/ISSUE_TEMPLATE/feature_request.yml` | Required: the drift to catch and a proposal (check id, keys, example message). Optional: alternatives. Label `enhancement`. |
| `.github/ISSUE_TEMPLATE/config.yml` | Blank issues off; contact links to Discussions and to private vulnerability reporting. |
| `.github/pull_request_template.md` | What and why, then a checklist: `mvn verify` passes; settings in `guards-defaults.yml`, the config record and the schema; fixtures and a `docs/checks.md` section for new checks; docs and changelog; violation messages without line numbers. |
| `.github/dependabot.yml` | Weekly Maven and GitHub Actions updates. Maven updates are grouped into `maven-plugins` and `test-libraries`; major updates of `junit-bom` and `cucumber-bom` are ignored because they change the consumer contract. |

## Key points

- The checklists in `CONTRIBUTING.md` and the pull request template repeat the
  [rules for every new guard](../../PLANS.md#rules-for-every-new-guard) of the roadmap: configurable,
  line-independent messages, no network or secrets, fast, tested ([plans](plans.md),
  [violation identity](../concepts/violation-identity.md)).
- `SECURITY.md` is the plainest statement that the library makes no network calls
  ([no network access](../decisions/no-network-access.md)). It also names the three reports as attack surface:
  they must not leak content or run script from checked content ([HTML report](../entities/html-report.md)).
- Dependabot ignoring JUnit and Cucumber majors matches the versioning rule that raising a supported platform is a
  major release ([development guide](docs-development.md)).

## Pages fed

[No network access](../decisions/no-network-access.md), [CI workflows](ci-workflows.md),
[development guide](docs-development.md).

## See also

- [CI workflows](ci-workflows.md)
- [Development guide](docs-development.md)
- [Plans](plans.md)
