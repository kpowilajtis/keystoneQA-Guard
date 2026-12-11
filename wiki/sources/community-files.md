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
updated: 2026-12-11
---

# Community files

The community files tell people outside the core team how to ask, report, contribute and disclose vulnerabilities,
and set the licence. They are [`CONTRIBUTING.md`](../../CONTRIBUTING.md), [`SECURITY.md`](../../SECURITY.md),
[`CODE_OF_CONDUCT.md`](../../CODE_OF_CONDUCT.md), [`NOTICE`](../../NOTICE), the Apache 2.0 `LICENSE`, the GitHub issue
forms, the pull request template and the Dependabot configuration.

## Summary

| File | Says |
|---|---|
| `CONTRIBUTING.md` | Questions and ideas go to Discussions; bugs use the *Bug report* form with a minimal reproduction; new checks start with a *Feature request* and must be configurable rather than hard-code conventions; security issues follow `SECURITY.md`. Development in short: `mvn spotless:apply` formats (palantir-java-format), `mvn verify` runs unit tests, Javadoc, the SBOM and the `src/it` projects. It points to this wiki and to the root `AGENTS.md` for coding agents. Pull requests: branch from `main`, one check or fix per pull request, tests, documentation and a line under *Unreleased* in the changelog, `mvn verify` passing (CI runs JDK 17, 21 and 25). Contributions are licensed under Apache 2.0. |
| `SECURITY.md` | Fixes for the latest minor version; before 1.0 only the latest release. Report privately through GitHub private vulnerability reporting; acknowledgement within five working days, assessment with a planned fix date within two weeks; reporters are credited unless they prefer not to be. Scope: the library runs in the test JVM, reads test sources, resources and configuration, makes no network calls and needs no secrets; relevant reports include crafted input files leading to code execution, or reports that leak content or run script from checked content. |
| `CODE_OF_CONDUCT.md` | Contributor Covenant 2.1. Reports go privately to the maintainers through a private security advisory or by e-mail. |
| `NOTICE` | Product name and copyright (2026) of the keystoneQA contributors; Apache License 2.0. The keystoneQA and keystoneQA Guard names, logos and icons (`docs/images/brand/` and `src/main/resources/META-INF/keystoneqa/report/*.svg`) are brand assets of keystoneQA brand release 1.0 and are not licensed under Apache 2.0 or any open-source licence. They may be used and redistributed unmodified only as part of the product (including its released jar) and of the reports it generates (for example `report.html`, which embeds the logo and the favicon), and to refer to keystoneQA Guard; any other use or modification needs prior written permission. No trademark licence is granted. |
| `.github/ISSUE_TEMPLATE/bug_report.yml` | Required: library version, Java, build tool, JUnit and Cucumber versions, what happened (ideally from `report.md`) and what was expected. Optional: check id, the relevant part of `keystoneqa-guards.yml`, minimal input. Label `bug`. |
| `.github/ISSUE_TEMPLATE/feature_request.yml` | Required: the drift to catch and a proposal (check id, keys, example message). Optional: alternatives. Label `enhancement`. |
| `.github/ISSUE_TEMPLATE/config.yml` | Blank issues off; contact links to Discussions and to private vulnerability reporting. |
| `.github/pull_request_template.md` | What and why, then a checklist: `mvn verify` passes; settings in `guards-defaults.yml`, the config record and the schema; fixtures and a `docs/checks.md` section for new checks; docs and changelog; violation messages without line numbers. |
| `.github/dependabot.yml` | Weekly Maven and GitHub Actions updates. Maven updates are grouped into `maven-plugins` (Maven plugins, Spotless, CycloneDX, the Central publishing plugin) and `test-libraries` (AssertJ, Logback); all Actions updates form one `github-actions` group; major updates of `junit-bom` and `cucumber-bom` are ignored because they change the consumer contract. |

## Key points

- The checklists in `CONTRIBUTING.md` and the pull request template repeat the
  [rules for every new guard](../../PLANS.md#rules-for-every-new-guard) of the roadmap: configurable,
  line-independent messages, no network or secrets, fast, tested ([plans](plans.md),
  [violation identity](../concepts/violation-identity.md)).
- `SECURITY.md` is the plainest statement that the library makes no network calls
  ([no network access](../decisions/no-network-access.md)). It also names the three reports as attack surface:
  they must not leak content or run script from checked content ([HTML report](../entities/html-report.md)).
- `NOTICE` splits the licence: the code is Apache 2.0, the brand artwork (the README logo and the logo and favicon
  inlined in the [HTML report](../entities/html-report.md)) is not open source, but may be redistributed unmodified
  inside the jar and in generated reports. Consumers are told through the jar itself, which carries `LICENSE` and
  `NOTICE` in `META-INF` ([pom](pom.md)), the [README](../../README.md#license) licence section and the
  [changelog](changelog.md).
- Dependabot ignoring JUnit and Cucumber majors matches the versioning rule that raising a supported platform is a
  major release ([development guide](docs-development.md)).

## Pages fed

[No network access](../decisions/no-network-access.md), [CI workflows](ci-workflows.md),
[development guide](docs-development.md).

## See also

- [CI workflows](ci-workflows.md)
- [Development guide](docs-development.md)
- [Plans](plans.md)
