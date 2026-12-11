package eu.keystoneqa.guard.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * Unit-tests reading {@code keystoneqa-guards.yml}: layering over the defaults and strict, path-aware error messages.
 *
 * <p>The configuration is itself a drift guard, so a typo must never be silently ignored.
 */
class GuardConfigTest {

    /** Without a project file every check fails on violations, with the conventional package patterns. */
    @Test
    void defaultsFailEveryCheck() {
        GuardConfig config = GuardConfig.parse("");

        assertThat(config.checks())
                .hasSize(39)
                .allSatisfy((check, severity) -> assertThat(severity).as(check).isEqualTo(Severity.FAIL));
        assertThat(config.checks().keySet())
                .startsWith("features.tag-taxonomy", "features.kebab-case-paths", "steps.coverage", "steps.no-unused")
                .contains(
                        "gherkin.single-when",
                        "references.environment-parity",
                        "references.tag-targets",
                        "architecture.no-thread-sleep",
                        "architecture.perf-does-not-depend-on-cucumber",
                        "code.forbidden-apis")
                .doesNotContain("steps.near-duplicate-threshold", "gherkin.banned-phrase-list", "code.naming-rules");
        assertThat(config.gherkin().bannedPhraseList()).isNotEmpty();
        assertThat(config.code().forbiddenApiList()).isNotEmpty();
        assertThat(config.tags().unknownTags()).isEqualTo("fail");
        assertThat(config.tags().groups()).isNull();
        assertThat(config.suppressions()).isEmpty();
        assertThat(config.architecture().packages())
                .isEqualTo(new ArchitectureConfig.Packages("..steps..", "..domain..", "..perf.."));
    }

    /** A project overrides single keys; everything it does not mention keeps the default. */
    @Test
    void projectValuesAreMergedKeyByKey() {
        GuardConfig config = GuardConfig.parse(
                """
                architecture:
                  packages: { steps: "..glue.." }
                  rules: { no-thread-sleep: warn }
                steps:
                  coverage: off
                """);

        assertThat(config.architecture().packages().steps()).isEqualTo("..glue..");
        assertThat(config.architecture().packages().domain()).isEqualTo("..domain..");
        assertThat(config.architecture().rules().noThreadSleep()).isEqualTo(Severity.WARN);
        assertThat(config.architecture().rules().noStandardStreams()).isEqualTo(Severity.FAIL);
        assertThat(config.steps().coverage()).isEqualTo(Severity.OFF);
        assertThat(config.severity("steps.coverage")).isEqualTo(Severity.OFF);
        assertThat(config.features().tagTaxonomy()).isEqualTo(Severity.FAIL);
    }

    /** Tag groups keep their declaration order, which is the order violations are reported in. */
    @Test
    void tagGroupsKeepDeclarationOrder() {
        GuardConfig config = GuardConfig.parse(
                """
                tags:
                  groups:
                    zeta: { tags: ["@z"] }
                    alpha: { tags: "@a" }
                """);

        assertThat(config.tags().groups()).containsOnlyKeys("zeta", "alpha");
        assertThat(config.tags().groups().keySet()).containsExactly("zeta", "alpha");
        assertThat(config.tags().groups().get("alpha").tags())
                .as("a single tag is accepted as a one-element list")
                .containsExactly("@a");
    }

    /** Misspelt keys fail with their YAML path and the allowed keys. */
    @Test
    void unknownKeysFailWithTheirPath() {
        assertThatThrownBy(() -> GuardConfig.parse("tags: { groups: { level: { tags: ['@smoke'], mni: 1 } } }"))
                .hasMessageContaining("at tags.groups.level: unknown key 'mni'")
                .hasMessageContaining("min");
        assertThatThrownBy(() -> GuardConfig.parse("architecture: { rules: { no-sleep: off } }"))
                .hasMessageContaining("at architecture.rules: unknown key 'no-sleep'")
                .hasMessageContaining("no-thread-sleep");
        assertThatThrownBy(() -> GuardConfig.parse("feature: { tag-taxonomy: off }"))
                .hasMessageContaining("at <root>: unknown key 'feature'");
    }

    /** A duplicated key would silently replace the first value; it fails instead. */
    @Test
    void duplicateKeysFail() {
        assertThatThrownBy(
                        () -> GuardConfig.parse(
                                """
                        tags:
                          groups:
                            level: { tags: ["@smoke"] }
                            level: { tags: ["@regression"] }
                        """))
                .hasMessageContaining("Duplicate")
                .hasMessageContaining("level");
    }

    /** Values of the wrong type fail with their path. */
    @Test
    void wrongTypesFailWithTheirPath() {
        assertThatThrownBy(() -> GuardConfig.parse("tags: { groups: { level: { tags: ['@smoke'], min: one } } }"))
                .hasMessageContaining("at tags.groups.level.min");
        assertThat(GuardConfig.parse("steps: { coverage: false }").steps().coverage())
                .as("YAML 1.1 reads an unquoted off as false")
                .isEqualTo(Severity.OFF);
        assertThatThrownBy(() -> GuardConfig.parse("steps: { coverage: true }"))
                .hasMessageContaining("at steps.coverage")
                .hasMessageContaining("use one of fail, warn, off");
        assertThatThrownBy(() -> GuardConfig.parse("steps: { coverage: error }"))
                .hasMessageContaining("at steps.coverage")
                .hasMessageContaining("fail");
        assertThatThrownBy(() -> GuardConfig.parse("- tags")).hasMessageContaining("the root must be a mapping");
    }

    /** YAML syntax errors report the line; an unquoted tag gets a hint because YAML reserves {@code @}. */
    @Test
    void syntaxErrorsReportTheLine() {
        assertThatThrownBy(
                        () -> GuardConfig.parse(
                                """
                        tags:
                          groups:
                            layer:
                              tags: [@api]
                        """))
                .hasMessageContaining("(line 4)")
                .hasMessageContaining("quote tags");
    }

    /** Settings of the right type but with unusable content fail with their path. */
    @Test
    void invalidSettingsFailWithTheirPath() {
        assertThatThrownBy(() -> GuardConfig.parse("steps: { near-duplicate-threshold: 1.5 }"))
                .hasMessageContaining("at steps.near-duplicate-threshold: must be at least 0 and below 1");
        assertThatThrownBy(() -> GuardConfig.parse("gherkin: { banned-phrase-list: [{ pattern: '(x' , reason: r }] }"))
                .hasMessageContaining("at gherkin.banned-phrase-list[0].pattern: invalid regex");
        assertThatThrownBy(() -> GuardConfig.parse("gherkin: { banned-phrase-list: [{ pattern: x }] }"))
                .hasMessageContaining("at gherkin.banned-phrase-list[0]: 'reason' is required");
        assertThatThrownBy(() -> GuardConfig.parse("gherkin: { title-case-style: shouting }"))
                .hasMessageContaining("at gherkin.title-case-style: must be one of");
        assertThatThrownBy(() -> GuardConfig.parse("gherkin: { persona-pattern: 'as an? \\w+' }"))
                .hasMessageContaining("at gherkin.persona-pattern: needs a group");
        assertThatThrownBy(() -> GuardConfig.parse("references: { service-url-key: 'services.url' }"))
                .hasMessageContaining("at references.service-url-key: must contain {service}");
        assertThatThrownBy(() -> GuardConfig.parse("references: { service-path-pattern: '[^/]+/.+' }"))
                .hasMessageContaining("at references.service-path-pattern: needs a group");
        assertThatThrownBy(
                        () -> GuardConfig.parse("references: { tag-target-list: [{ tag: '@page_.+' , resource: x }] }"))
                .hasMessageContaining("at references.tag-target-list[0].tag: needs a group");
        assertThatThrownBy(() -> GuardConfig.parse(
                        "references: { tag-target-list: [{ tag: '@page_(.+)', class-name: A, resource: x }] }"))
                .hasMessageContaining(
                        "at references.tag-target-list[0]: needs exactly one of 'class-name' and 'resource'");
        assertThatThrownBy(() -> GuardConfig.parse("references: { tag-target-list: [{ tag: '@page_(.+)' }] }"))
                .hasMessageContaining("at references.tag-target-list[0]: needs exactly one of");
        assertThatThrownBy(() -> GuardConfig.parse("code: { forbidden-api-list: [{ api: 'not an api', use: x }] }"))
                .hasMessageContaining("at code.forbidden-api-list[0].api: 'not an api' is not pkg.Class");
        assertThatThrownBy(() -> GuardConfig.parse("code: { banned-assertions: [org.assertj.., 'Assert#that'] }"))
                .hasMessageContaining("at code.banned-assertions[1]: 'Assert#that' is not pkg.Class or pkg..");
        assertThatThrownBy(() -> GuardConfig.parse("code: { naming: loud }")).hasMessageContaining("at code.naming");
    }

    /** A project file that does not exist means defaults only. */
    @Test
    void missingProjectResourceMeansDefaults() {
        assertThat(GuardConfig.exists("no-such-guards.yml")).isFalse();
        assertThat(GuardConfig.load("no-such-guards.yml")).isEqualTo(GuardConfig.parse(""));
    }

    /** A complete suppression is accepted; its date and pattern are usable. */
    @Test
    void suppressionsAreRead() {
        GuardConfig config = GuardConfig.parse(
                """
                suppressions:
                  - check: architecture.no-thread-sleep
                    match: 'LegacySteps\\.poll'
                    reason: legacy polling
                    issue: PROJ-1234
                    until: 2026-06-30
                """);

        SuppressionConfig suppression = config.suppressions().get(0);
        assertThat(suppression.untilDate()).hasYear(2026).hasMonthValue(6).hasDayOfMonth(30);
        assertThat(suppression.matchPattern().matcher("eu.LegacySteps.poll()").find())
                .isTrue();
    }

    /** Suppressions must be complete, name a known check, and carry a valid regex and date. */
    @Test
    void invalidSuppressionsFailWithTheirPath() {
        String valid = "{ check: steps.coverage, match: x, reason: r, issue: PROJ-1, until: 2030-01-01 }";
        assertThat(GuardConfig.parse("suppressions: [" + valid + "]").suppressions())
                .hasSize(1);

        assertThatThrownBy(() -> GuardConfig.parse(
                        "suppressions: [{ check: steps.coverage, match: x, reason: r, until: 2030-01-01 }]"))
                .hasMessageContaining("at suppressions[0]: 'issue' is required");
        assertThatThrownBy(() ->
                        GuardConfig.parse("suppressions: [" + valid.replace("steps.coverage", "steps.cover") + "]"))
                .hasMessageContaining("at suppressions[0].check: unknown check 'steps.cover'")
                .hasMessageContaining("steps.coverage");
        assertThatThrownBy(() -> GuardConfig.parse("suppressions: [" + valid.replace("match: x", "match: '(x'") + "]"))
                .hasMessageContaining("at suppressions[0].match: invalid regex");
        assertThatThrownBy(() -> GuardConfig.parse("suppressions: [" + valid.replace("2030-01-01", "31.12.2030") + "]"))
                .hasMessageContaining("at suppressions[0].until: '31.12.2030' is not a date");
        assertThatThrownBy(() -> GuardConfig.parse("suppressions: [" + valid.replace("reason", "reasn") + "]"))
                .hasMessageContaining("at suppressions[0]: unknown key 'reasn'");
    }
}
