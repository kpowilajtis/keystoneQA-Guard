# Security policy

## Supported versions

Security fixes are released for the latest minor version. Before 1.0, only the latest release is supported.

## Reporting a vulnerability

Please **do not** open a public issue. Report it privately through
[GitHub private vulnerability reporting](https://github.com/keystoneqa/keystoneqa-guard/security/advisories/new).

Include the affected version, a description, and steps or a sample project to reproduce it. You can expect an
acknowledgement within five working days and an assessment, with a planned fix date, within two weeks. We credit
reporters in the release notes unless you prefer to stay anonymous.

## Scope

keystoneqa-guard runs inside your test JVM and reads your test sources, resources and configuration. It makes no
network calls and needs no secrets. Relevant reports include, for example, a crafted feature, YAML or environment
file that leads to code execution, or a report (`report.html`, `report.md`, `report.sarif`) that leaks content it should not or runs
script from checked content.
