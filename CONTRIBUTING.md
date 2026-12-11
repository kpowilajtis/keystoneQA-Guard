# Contributing to keystoneQA Guard

Thanks for helping. Bug reports, check proposals, documentation fixes and code are all welcome.

## Before you start

- **Questions and ideas:** open a [discussion](https://github.com/keystoneqa/keystoneqa-guard/discussions).
- **Bugs:** open an issue with the *Bug report* form. A minimal feature file, class or environment file that
  reproduces the problem helps most.
- **New checks:** open an issue with the *Feature request* form first. Describe the drift it catches in a real
  project; a check must be useful for teams with very different conventions, so it needs configuration rather than
  hard-coded conventions.
- **Security issues:** see [SECURITY.md](SECURITY.md); never report them in a public issue.

## Development

Requirements, the build, the project layout and how to add a check are described in
[docs/development.md](docs/development.md). In short:

```bash
mvn spotless:apply   # format (palantir-java-format)
mvn verify           # unit tests, Javadoc, SBOM and the end-to-end projects in src/it
```

The [project wiki](wiki/index.md) explains how the parts fit together and why; coding agents find their instructions
in [AGENTS.md](AGENTS.md).

The rules every check follows are listed in [PLANS.md](PLANS.md#rules-for-every-new-guard): configurable in
`keystoneqa-guards.yml`, line-independent messages, no network or secrets, fast, and tested with passing and
failing fixtures.

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Keep the change focused; one check or one fix per pull request.
3. Add or update tests and documentation, and add a line under *Unreleased* in [CHANGELOG.md](CHANGELOG.md).
4. Make sure `mvn verify` passes; CI runs it on JDK 17, 21 and 25.

By contributing, you agree that your contributions are licensed under the [Apache License 2.0](LICENSE).

## Code of conduct

This project follows the [Code of Conduct](CODE_OF_CONDUCT.md). By participating, you are expected to uphold it.
