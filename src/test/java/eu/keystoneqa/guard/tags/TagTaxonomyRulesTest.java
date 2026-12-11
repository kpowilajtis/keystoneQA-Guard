package eu.keystoneqa.guard.tags;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.keystoneqa.guard.config.GuardConfig;
import eu.keystoneqa.guard.tags.GherkinTags.ParsedFeature;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit-tests the tag taxonomy engine independently from the repository's real feature files.
 *
 * <p>These surefire tests run during {@code mvn test} with in-memory Gherkin snippets and YAML only. When they
 * fail, fix {@link eu.keystoneqa.guard.tags.GherkinTags} or
 * {@link eu.keystoneqa.guard.tags.TagTaxonomy}; a broken engine would make feature-level taxonomy failures misleading
 * or allow invalid tags into the suite.
 */
class TagTaxonomyRulesTest {

    private static final TagTaxonomy TAXONOMY = taxonomy(
            """
            tags:
              groups:
                layer:   { tags: ["@api", "@ui"], applies-to: feature, min: 1, max: 1 }
                level:   { tags: ["@smoke", "@regression"], applies-to: scenario, min: 1, max: 1 }
                control: { tags: ["@wip"] }
                tracker: { pattern: '@issue=PROJ-\\d+' }
            """);

    /** Verifies that the parser combines feature, rule, scenario and examples tags into executable scenarios. */
    @Test
    void parserCollectsFeatureRuleScenarioAndExamplesTags() {
        ParsedFeature feature = parse(
                "@api @issue=PROJ-1",
                "Feature: f",
                "  Background:",
                "    Given x",
                "  @smoke",
                "  Scenario: a",
                "    Given x",
                "  @regression # trailing comment",
                "  Rule: r",
                "    @wip",
                "    Scenario Outline: b",
                "      Given <x>",
                "      @issue=PROJ-2",
                "      Examples: first",
                "        | x |",
                "      Examples: second",
                "        | x |");

        assertThat(feature.featureTags()).containsExactlyInAnyOrder("@api", "@issue=PROJ-1");
        assertThat(feature.scenarios()).hasSize(3);
        assertThat(feature.scenarios().get(0).ownTags()).containsExactly("@smoke");
        assertThat(feature.scenarios().get(1).ownTags())
                .containsExactlyInAnyOrder("@regression", "@wip", "@issue=PROJ-2");
        assertThat(feature.scenarios().get(2).ownTags()).containsExactlyInAnyOrder("@regression", "@wip");
        assertThat(feature.scenarios().get(2).effectiveTags()).contains("@api", "@issue=PROJ-1");
        assertThat(feature.scenarios().get(1).location()).isEqualTo("test.feature:14");
    }

    /** Verifies that a feature satisfying all placement and cardinality rules produces no violations. */
    @Test
    void compliantFeatureHasNoViolations() {
        assertThat(validate("@api @issue=PROJ-1", "Feature: f", "@smoke @wip", "Scenario: a"))
                .isEmpty();
    }

    /** Verifies that tags belonging to no configured group are reported at their feature or scenario location. */
    @Test
    void reportsUnknownTags() {
        assertThat(validate("@api @functional", "Feature: f", "@smoke @lvl_smoke", "Scenario: a"))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v).contains("test.feature:2", "unknown tag @functional"))
                .anySatisfy(v -> assertThat(v).contains("test.feature:4", "unknown tag @lvl_smoke"));
    }

    /** Verifies that minimum and maximum counts are checked separately for feature and scenario groups. */
    @Test
    void reportsMissingAndTooManyTags() {
        assertThat(validate("@api @ui", "Feature: f", "Scenario: a"))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v).contains("Feature", "group 'layer'", "exactly 1", "found 2"))
                .anySatisfy(v -> assertThat(v).contains("Scenario 'a'", "group 'level'", "exactly 1", "found 0"));
    }

    /** Verifies that feature-only and scenario-only tags fail when placed on the opposite level. */
    @Test
    void reportsTagsPlacedOnTheWrongLevel() {
        assertThat(validate("@smoke", "Feature: f", "@api @regression", "Scenario: a"))
                .anySatisfy(v -> assertThat(v).contains("@smoke", "must be placed on scenarios"))
                .anySatisfy(v -> assertThat(v).contains("@api", "must be placed on the Feature line"));
    }

    /** Verifies that each examples block of a scenario outline is counted as a separate executable scenario. */
    @Test
    void scenarioLevelRulesApplyToEveryExamplesBlock() {
        assertThat(validate(
                        "@api",
                        "Feature: f",
                        "Scenario Outline: o",
                        "@smoke",
                        "Examples: one",
                        "| x |",
                        "Examples: two",
                        "| x |"))
                .singleElement()
                .asString()
                .contains("Examples: two", "group 'level'", "found 0");
    }

    /** Verifies that unknown tags can be ignored explicitly for controlled migration periods. */
    @Test
    void unknownTagsCanBeIgnored() {
        TagTaxonomy lenient = taxonomy(
                """
                tags:
                  unknown-tags: ignore
                  groups:
                    layer: { tags: ["@api"] }
                """);

        assertThat(lenient.validate(GherkinTags.parse("x", List.of("@api @anything", "Feature: f", "Scenario: a"))))
                .isEmpty();
    }

    /** Verifies that required-if activates the minimum only for matching contexts while maximum always applies. */
    @Test
    void conditionalGroupIsRequiredOnlyWhenTriggerTagIsPresent() {
        TagTaxonomy taxonomy = taxonomy(
                """
                tags:
                  groups:
                    layer: { tags: ["@api", "@ui"] }
                    endpoint:
                      pattern: '@endpoint_[a-z0-9]+(-[a-z0-9]+)*'
                      min: 1
                      max: 2
                      required-if: ["@api"]
                """);

        assertThat(taxonomy.validate(GherkinTags.parse("x", List.of("@ui", "Feature: f", "Scenario: a"))))
                .as("@ui does not need endpoint tags")
                .isEmpty();
        assertThat(taxonomy.validate(GherkinTags.parse("x", List.of("@api", "Feature: f", "Scenario: a"))))
                .singleElement()
                .asString()
                .contains("group 'endpoint'", "between 1 and 2", "because of [@api]", "found 0");
        assertThat(taxonomy.validate(
                        GherkinTags.parse("x", List.of("@api", "Feature: f", "@endpoint_roles", "Scenario: a"))))
                .isEmpty();
        assertThat(taxonomy.validate(GherkinTags.parse(
                        "x", List.of("@ui @endpoint_a @endpoint_b @endpoint_c", "Feature: f", "Scenario: a"))))
                .as("max applies even when the group is not required")
                .singleElement()
                .asString()
                .contains("at most 2", "found 3");
        assertThat(taxonomy.validate(
                        GherkinTags.parse("x", List.of("@api", "Feature: f", "@endpoint_RolesById", "Scenario: a"))))
                .as("names must follow the pattern")
                .anySatisfy(v -> assertThat(v).contains("unknown tag @endpoint_RolesById"));
    }

    /** Verifies that allowed-if restricts a group to features or scenarios carrying one of its condition tags. */
    @Test
    void conditionalGroupIsAllowedOnlyWithItsConditionTag() {
        TagTaxonomy taxonomy = taxonomy(
                """
                tags:
                  groups:
                    layer: { tags: ["@api", "@ui"], applies-to: feature, max: 1 }
                    page: { pattern: '@page_[a-z]+', min: 1, required-if: ["@ui"], allowed-if: ["@ui"] }
                    browser: { tags: ["@chromium", "@firefox"], applies-to: feature, allowed-if: ["@ui"] }
                """);

        assertThat(taxonomy.validate(
                        GherkinTags.parse("x", List.of("@ui @chromium", "Feature: f", "@page_welcome", "Scenario: a"))))
                .isEmpty();
        assertThat(taxonomy.validate(GherkinTags.parse("x", List.of("@api", "Feature: f", "Scenario: a"))))
                .isEmpty();
        assertThat(taxonomy.validate(
                        GherkinTags.parse("x", List.of("@api @firefox", "Feature: f", "@page_welcome", "Scenario: a"))))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v)
                        .contains("x:2 Feature", "tag @firefox (browser) is only allowed together with one of [@ui]"))
                .anySatisfy(v -> assertThat(v)
                        .contains("x:4 Scenario 'a'", "tag @page_welcome (page) is only allowed together with"));
    }

    /** Verifies that semantically invalid taxonomies fail fast with messages that identify the broken rule. */
    @Test
    void rejectsBrokenConfiguration() {
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x'], min: 1, required-if: ['@api'] } } }"))
                .hasMessageContaining("required-if tag @api belongs to no group");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x'], required-if: ['@x'] } } }"))
                .hasMessageContaining("required-if has no effect without min > 0");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x'], allowed-if: ['@ui'] } } }"))
                .hasMessageContaining("allowed-if tag @ui belongs to no group");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x', '@y'], allowed-if: ['@y'] } } }"))
                .hasMessageContaining("allowed-if tag @y belongs to the group itself");
        assertThatThrownBy(() -> taxonomy(
                        "tags: { groups: { l: { tags: ['@api', '@ui'] }, a: { tags: ['@x'], min: 1, required-if: ['@api'],"
                                + " allowed-if: ['@ui'] } } }"))
                .hasMessageContaining("required-if tag @api is not in allowed-if");
        assertThatThrownBy(() -> taxonomy("tags: { unknown-tags: fail }"))
                .hasMessageContaining("'tags.groups' must declare at least one group");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { level: { min: 1 } } }"))
                .hasMessageContaining("group 'level' needs 'tags' and/or 'pattern'");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { level: } }"))
                .hasMessageContaining("group 'level' is empty");
        assertThatThrownBy(() -> taxonomy("tags: { unknown-tags: warn, groups: { a: { tags: ['@x'] } } }"))
                .hasMessageContaining("must be 'fail' or 'ignore' but was 'warn'");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x'] }, b: { tags: ['@y', '@x'] } } }"))
                .hasMessageContaining("@x is declared in both 'a' and 'b'");
        assertThatThrownBy(() ->
                        taxonomy("tags: { groups: { a: { tags: ['@issue=PROJ-1'] }, b: { pattern: '@issue=.*' } } }"))
                .hasMessageContaining("also matches the pattern of 'b'");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x'], applies-to: step } } }"))
                .hasMessageContaining("applies-to must be feature, scenario or any");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: ['@x'], min: 2, max: 1 } } }"))
                .hasMessageContaining("min <= max");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { tags: [no-at-sign] } } }"))
                .hasMessageContaining("not a valid tag");
        assertThatThrownBy(() -> taxonomy("tags: { groups: { a: { pattern: '@x[' } } }"))
                .hasMessageContaining("invalid pattern '@x['");
    }

    private static List<String> validate(String... lines) {
        return TAXONOMY.validate(parse(lines));
    }

    // The stable file name keeps line-number assertions independent from this test class.
    private static ParsedFeature parse(String... lines) {
        return GherkinTags.parse("test.feature", List.of(lines));
    }

    private static TagTaxonomy taxonomy(String yaml) {
        return TagTaxonomy.from(GuardConfig.parse(yaml).tags());
    }
}
