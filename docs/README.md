# keystoneqa-guard documentation

| Document | For | Contents |
|---|---|---|
| [Installation manual](installation.md) | Everyone setting up a project | Prerequisites, getting the artifact, Maven and Gradle setup, base properties, verifying the installation, IDE and CI setup, upgrading, uninstalling |
| [User guide](user-guide.md) | Test engineers and leads | Concepts, quick starts (API-only and Cucumber), when the guards run, designing a tag taxonomy, reading failures, baseline, suppressions, adopting on an existing suite, the report, custom checks, team practices |
| [Configuration reference](configuration.md) | Looking up a key | Every base property and every key of `keystoneqa-guards.yml`, defaults, validation rules, check ids |
| [Checks reference](checks.md) | Fixing a violation | All 39 checks: what they find, why, example messages, how to fix |
| [Troubleshooting](troubleshooting.md) | Something does not work | Symptoms and exact messages with causes and fixes |
| [Development guide](development.md) | Maintainers of the library | Build, tests, adding a check, API stability and versioning, releasing to Maven Central, CI |

Also in the repository: [CHANGELOG](../CHANGELOG.md), the roadmap of planned guards in [PLANS.md](../PLANS.md),
[CONTRIBUTING](../CONTRIBUTING.md) and [SECURITY](../SECURITY.md). Working consumer projects are in
[`src/it`](../src/it).

## Where to start

- **New project, API tests only:** [installation](installation.md), then [user guide 2](user-guide.md#2-quick-start-api-only-project).
- **New project with Cucumber:** [installation](installation.md), then [user guide 3](user-guide.md#3-quick-start-cucumber-project) and [5](user-guide.md#designing-a-tag-taxonomy).
- **Existing suite with many violations:** [user guide 11](user-guide.md#11-adopting-the-guards-on-an-existing-suite).
- **The build fails on a guard:** [user guide 7](user-guide.md#7-reading-a-failure) and the [checks reference](checks.md).
