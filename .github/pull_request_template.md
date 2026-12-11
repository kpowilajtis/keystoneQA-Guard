## What and why

<!-- The drift this catches or the problem this fixes. Link the issue: Closes #123 -->

## Checklist

- [ ] `mvn verify` passes (unit tests, Javadoc and the projects in `src/it`)
- [ ] New or changed settings are in `guards-defaults.yml`, the config record and `keystoneqa-guards.schema.json`
- [ ] New checks have passing and failing fixtures, and a section in `docs/checks.md`
- [ ] User-facing changes are documented in `docs/` and listed under *Unreleased* in `CHANGELOG.md`
- [ ] Violation messages do not rely on line numbers (`path: what is wrong`), so baselines survive edits
