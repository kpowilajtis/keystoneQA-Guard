package eu.keystoneqa.guard.gherkin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import eu.keystoneqa.guard.config.GherkinConfig.BannedPhrase;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit-tests of the Gherkin parser and the {@code gherkin.*} checks on small in-memory features. */
class GherkinChecksTest {

    private static GherkinFeature feature(String text) {
        return GherkinFeature.parse(
                "orders/pay-order.feature",
                "orders/pay-order.feature",
                text.lines().toList());
    }

    @Test
    void parsesBackgroundsOutlinesTablesAndDocStrings() {
        GherkinFeature feature = feature(
                """
                @api
                Feature: Pay order

                  Customers pay their open orders.

                  Background:
                    Given a registered customer

                  @smoke
                  Scenario Outline: Customer pays by <method>
                    When the customer pays by <method>
                      \"\"\"
                      Then this is not a step
                      \"\"\"
                    Then the order is paid
                      | status |
                      | PAID   |

                    Examples:
                      | method |
                      | card   |
                      | iban   |
                """);

        assertThat(feature.name()).isEqualTo("Pay order");
        assertThat(feature.tags()).containsExactly("@api");
        assertThat(feature.description()).contains("Customers pay their open orders.");
        GherkinFeature.Scenario outline = feature.scenarios().get(0);
        assertThat(outline.outline()).isTrue();
        assertThat(outline.tags()).containsExactly("@smoke");
        assertThat(outline.steps())
                .extracting(GherkinFeature.Step::text)
                .containsExactly("the customer pays by <method>", "the order is paid");
        assertThat(outline.steps().get(0).docString()).contains("Then this is not a step");
        assertThat(outline.steps().get(1).table()).hasSize(2);
        assertThat(outline.examples().get(0).rows()).hasSize(2);
        assertThat(GherkinChecks.expandedSteps(outline))
                .extracting(GherkinChecks.Located::text)
                .as("outline rows substituted, doc strings and tables included")
                .contains(
                        "a registered customer",
                        "the customer pays by card\nThen this is not a step",
                        "the customer pays by iban\nThen this is not a step",
                        "the order is paid\nstatus\nPAID");
    }

    @Test
    void reportsEachRuleWithItsLocation() {
        List<GherkinFeature> features = List.of(
                feature(
                        """
                Feature: pay Order

                  Background:
                    Given a registered customer
                    And a basket
                    And a coupon

                  Scenario: Customer clicks pay
                    When the customer clicks the pay button
                    Then the order is paid
                    When the customer confirms

                  Scenario: Customer clicks pay
                    Given an empty basket

                  Scenario Outline: Customer pays by <method>
                    When the customer pays by <method> for <amount>

                    Examples:
                      | method |
                      | card   |
                """));
        List<BannedPhrase> banned = List.of(new BannedPhrase("(?i)\\bclick(s|ed)?\\b", "describe intent"));

        assertThat(GherkinChecks.bannedPhrases(features, banned))
                .anySatisfy(v -> assertThat(v).contains("pay-order.feature:9").contains("describe intent"));
        assertThat(GherkinChecks.singleWhen(features))
                .singleElement(STRING)
                .contains(":8")
                .contains("Customer clicks pay");
        assertThat(GherkinChecks.maxSteps(features, 4)).singleElement(STRING).contains(":8");
        assertThat(GherkinChecks.uniqueScenarioNames(features, "feature"))
                .singleElement(STRING)
                .contains(":13");
        assertThat(GherkinChecks.scenarioOutlineRows(features, 2))
                .anySatisfy(v -> assertThat(v).contains("fewer than 2"))
                .anySatisfy(v -> assertThat(v).contains("<amount>"));
        assertThat(GherkinChecks.noEmptyFeature(features)).singleElement(STRING).contains("no description");
        assertThat(GherkinChecks.titleCase(features, "sentence", List.of()))
                .anySatisfy(v -> assertThat(v).contains("Feature 'pay Order'"));
        assertThat(GherkinChecks.backgroundSize(features, 2))
                .anySatisfy(v -> assertThat(v).contains(":3").contains("more than 2"));
    }

    @Test
    void cleanFeaturePassesEveryRule() {
        List<GherkinFeature> features = List.of(
                feature(
                        """
                Feature: Pay order with SEPA

                  As a customer I want to pay by bank transfer, so that I need no card.

                  Scenario: Customer pays by SEPA transfer
                    Given a registered customer
                    When the customer pays by SEPA transfer
                    Then the order is paid
                """));

        assertThat(GherkinChecks.bannedPhrases(
                        features, List.of(new BannedPhrase("(?i)\\bbutton\\b", "describe intent"))))
                .isEmpty();
        assertThat(GherkinChecks.singleWhen(features)).isEmpty();
        assertThat(GherkinChecks.maxSteps(features, 10)).isEmpty();
        assertThat(GherkinChecks.uniqueScenarioNames(features, "project")).isEmpty();
        assertThat(GherkinChecks.scenarioOutlineRows(features, 2)).isEmpty();
        assertThat(GherkinChecks.noEmptyFeature(features)).isEmpty();
        assertThat(GherkinChecks.titleCase(features, "sentence", List.of("SEPA")))
                .isEmpty();
        assertThat(GherkinChecks.backgroundSize(features, 0)).isEmpty();
    }

    @Test
    void uniqueNamesAcrossTheProject() {
        GherkinFeature first = feature("Feature: A\n  Scenario: Customer pays\n    When x\n");
        GherkinFeature second = GherkinFeature.parse(
                "other/b.feature", "other/b.feature", List.of("Feature: B", "  Scenario: Customer pays", "    When y"));

        assertThat(GherkinChecks.uniqueScenarioNames(List.of(first, second), "feature"))
                .isEmpty();
        assertThat(GherkinChecks.uniqueScenarioNames(List.of(first, second), "project"))
                .singleElement(STRING)
                .contains("other/b.feature:2");
    }
}
