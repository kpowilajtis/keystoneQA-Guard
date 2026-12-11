package eu.keystoneqa.guard.references;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import eu.keystoneqa.guard.code.JavaSource;
import eu.keystoneqa.guard.config.ReferencesConfig;
import eu.keystoneqa.guard.gherkin.GherkinFeature;
import eu.keystoneqa.guard.references.perf.CheckoutLoadSimulation;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Unit-tests of the {@code references.*} checks on in-memory features, sources and environments. */
class ReferenceChecksTest {

    private static final GherkinFeature CHECKOUT = GherkinFeature.parse(
            "checkout/pay-order.feature",
            "checkout/pay-order.feature",
            """
            @service_checkout
            Feature: Pay order

              Scenario: Customer pays
                Given the "data provider admin" is logged in
                When the customer pays with payloads/checkout/order.json
            """
                    .lines()
                    .toList());

    private static final GherkinFeature UNTAGGED = GherkinFeature.parse(
            "catalogue/browse.feature",
            "catalogue/browse.feature",
            List.of("@service_checkout", "Feature: Browse", "  Scenario: Customer browses", "    When x"));

    private static final Map<String, Map<String, String>> ENVIRONMENTS = Map.of(
            "qa.properties",
            Map.of(
                    "service.checkout.base-url", "https://checkout.qa",
                    "persona.data-provider-admin.username", "admin",
                    "perf.checkout-load.sla.p95", "800"),
            "uat.properties",
            Map.of(
                    "service.checkout.base-url", "http://localhost:8080",
                    "perf.search-load.sla.p95", "800"));

    @Test
    void serviceTagsMatchFoldersAndConfiguration() {
        assertThat(ReferenceChecks.pathMatchesService(List.of(CHECKOUT, UNTAGGED), "@service_", null))
                .as("inactive without a path pattern")
                .isEmpty();
        assertThat(ReferenceChecks.pathMatchesService(List.of(CHECKOUT, UNTAGGED), "@service_", "other/([^/]+)/.+"))
                .as("features outside the pattern are skipped")
                .isEmpty();
        assertThat(ReferenceChecks.pathMatchesService(List.of(CHECKOUT, UNTAGGED), "@service_", "([^/]+)/.+"))
                .anySatisfy(v -> assertThat(v).contains("browse.feature:2").contains("not tagged @service_catalogue"))
                .anySatisfy(v -> assertThat(v).contains("tagged @service_checkout but lives in catalogue/"))
                .noneSatisfy(v -> assertThat(v).contains("pay-order.feature"));
        assertThat(ReferenceChecks.serviceIsConfigured(
                        List.of(CHECKOUT),
                        "@service_",
                        Optional.of(Set.of("catalogue")),
                        "eu.example.Service",
                        Map.of("qa.properties", Map.of(), "uat.yml", Map.of("service.checkout.base-url", "u")),
                        "environments",
                        "service.{service}.base-url"))
                .containsExactly(
                        "checkout/pay-order.feature:2 @service_checkout: not a service of eu.example.Service",
                        "checkout/pay-order.feature:2 @service_checkout: service.checkout.base-url missing in"
                                + " environments/qa.properties");
    }

    @Test
    void serviceFoldersMatchTagsIgnoringCaseAndSeparators() {
        GherkinFeature camel = GherkinFeature.parse(
                "api/user-roles/assign.feature",
                "api/user-roles/assign.feature",
                List.of("@service_userRoles", "Feature: Assign", "  Scenario: s", "    When x"));

        assertThat(ReferenceChecks.pathMatchesService(List.of(camel), "@service_", "api/([^/]+)/.+"))
                .isEmpty();
    }

    @Test
    void tagsPointToClassesAndResources(@TempDir Path resources) throws IOException {
        Files.createDirectories(resources.resolve("data"));
        Files.writeString(resources.resolve("data/users.csv"), "name");
        GherkinFeature feature = GherkinFeature.parse(
                "ui/welcome.feature",
                "ui/welcome.feature",
                List.of(
                        "@ui @page_checkout-load",
                        "Feature: Welcome",
                        "  @page_welcome @dataset_users",
                        "  Scenario: s",
                        "    When x",
                        "  @page_welcome @dataset_orders",
                        "  Scenario: t",
                        "    When x"));
        JavaClasses classes = new ClassFileImporter().importClasses(CheckoutLoadSimulation.class);
        List<ReferencesConfig.TagTarget> targets = List.of(
                new ReferencesConfig.TagTarget("@page_([a-z-]+)", "{Name}Simulation", "..perf..", null),
                new ReferencesConfig.TagTarget("@page_([a-z-]+)", "{Name}Page", null, null),
                new ReferencesConfig.TagTarget("@dataset_([a-z]+)", null, null, "data/{name}.csv"));

        assertThat(ReferenceChecks.tagTargets(List.of(feature), targets, classes, List.of(resources)))
                .containsExactly(
                        "ui/welcome.feature:4 @page_welcome: no class WelcomeSimulation in ..perf..",
                        "ui/welcome.feature:7 @dataset_orders: no resource data/orders.csv");
        assertThat(ReferenceChecks.pascal("onboarding_request")).isEqualTo("OnboardingRequest");
        assertThat(ReferenceChecks.pascal("userRoles")).isEqualTo("UserRoles");
    }

    @Test
    void personasNeedCredentialsInEveryEnvironment() {
        assertThat(ReferenceChecks.personasAreDefined(
                        List.of(CHECKOUT),
                        "the \"([^\"]+)\" (?:is logged in|logs in)",
                        ENVIRONMENTS,
                        "environments",
                        List.of("persona.{persona}.username")))
                .singleElement(STRING)
                .contains("pay-order.feature:5")
                .contains("persona.data-provider-admin.username missing in environments/uat.properties");
    }

    @Test
    void referencedResourcesExistAndNoneIsOrphaned(@TempDir Path resources) throws IOException {
        Files.createDirectories(resources.resolve("payloads/checkout"));
        Files.writeString(resources.resolve("payloads/checkout/order.json"), "{}");
        Files.writeString(resources.resolve("payloads/checkout/refund.json"), "{}");
        JavaSource source = JavaSource.parse(
                "eu/example/RefundSteps.java",
                "package eu.example;\nclass RefundSteps { String p = \"schemas/refund.json\"; }");
        List<ReferenceChecks.Reference> references = ReferenceChecks.references(
                List.of(CHECKOUT), List.of(source), List.of("(?<![\\w-])(?:payloads|schemas)/[\\w./-]+\\.json"));

        assertThat(references)
                .extracting(ReferenceChecks.Reference::path)
                .containsExactly("payloads/checkout/order.json", "schemas/refund.json");
        assertThat(ReferenceChecks.resourcesExist(references, List.of(resources)))
                .containsExactly("eu/example/RefundSteps.java:2 \"schemas/refund.json\" does not exist");
        assertThat(ReferenceChecks.noOrphanResources(resources, List.of("payloads", "schemas"), references))
                .containsExactly(
                        "payloads/checkout/refund.json is not referenced by any feature or Java source - delete it");
    }

    @Test
    void environmentsHaveTheSameKeys() {
        assertThat(ReferenceChecks.environmentParity(ENVIRONMENTS, "environments", List.of("local")))
                .contains(
                        "environments/uat.properties: persona.data-provider-admin.username is missing (defined in"
                                + " another environment)",
                        "environments/uat.properties: service.checkout.base-url points to localhost - only [local] may");
        assertThat(ReferenceChecks.environmentParity(ENVIRONMENTS, "environments", List.of("local", "uat")))
                .noneSatisfy(v -> assertThat(v).contains("localhost"));
    }

    @Test
    void everySimulationHasItsSla() {
        JavaClasses classes = new ClassFileImporter().importClasses(CheckoutLoadSimulation.class);

        assertThat(ReferenceChecks.perfSlaMatchesSimulation(
                        classes,
                        "..perf..",
                        ENVIRONMENTS,
                        "environments",
                        "perf.{simulation}.sla.",
                        "Simulation",
                        List.of("io.gatling.javaapi.core.Simulation")))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v)
                        .contains("CheckoutLoadSimulation")
                        .contains("no perf.checkout-load.sla.* keys in environments/uat.properties"))
                .anySatisfy(v -> assertThat(v).contains("perf.search-load.sla.p95 belongs to no simulation"));
        assertThat(ReferenceChecks.perfSlaMatchesSimulation(
                        classes,
                        "..perf..",
                        ENVIRONMENTS,
                        "environments",
                        "perf.{simulation}.sla.",
                        "LoadSimulation",
                        List.of()))
                .as("the suffix is configurable")
                .anySatisfy(v -> assertThat(v).contains("no perf.checkout.sla.* keys in environments/qa.properties"));
        assertThat(ReferenceChecks.perfSlaMatchesSimulation(
                        classes,
                        "..perf..",
                        ENVIRONMENTS,
                        "environments",
                        "perf.{simulation}.sla.",
                        "Journey",
                        List.of(CheckoutLoadSimulation.class.getName())))
                .as("simulations are also found by base class")
                .anySatisfy(v -> assertThat(v).contains("no perf.checkout-load-simulation.sla.* keys"));
        assertThat(ReferenceChecks.perfSlaMatchesSimulation(
                        classes,
                        "..perf..",
                        Map.of(),
                        "environments",
                        "perf.{simulation}.sla.",
                        "Simulation",
                        List.of()))
                .as("without environment files there is nothing to compare")
                .isEmpty();
    }

    @Test
    void readsPropertiesAndYamlEnvironments(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("qa.properties"), "service.checkout.base-url=https://checkout.qa\n");
        Files.writeString(
                dir.resolve("local.yaml"),
                """
                service:
                  checkout:
                    base-url: http://localhost:8080
                hosts: [a, b]
                """);
        Files.writeString(dir.resolve("notes.txt"), "ignored");

        Map<String, Map<String, String>> environments = Environments.read(dir);

        assertThat(environments).containsOnlyKeys("qa.properties", "local.yaml");
        assertThat(environments.get("local.yaml"))
                .containsEntry("service.checkout.base-url", "http://localhost:8080")
                .containsEntry("hosts[1]", "b");
        assertThat(Environments.name("local.yaml")).isEqualTo("local");
        assertThat(ReferenceChecks.environmentParity(environments, "environments", List.of("local")))
                .containsExactlyInAnyOrder(
                        "environments/qa.properties: hosts[0] is missing (defined in another environment)",
                        "environments/qa.properties: hosts[1] is missing (defined in another environment)");
    }

    @Test
    void kebabCasesNames() {
        assertThat(ReferenceChecks.kebab("data provider admin")).isEqualTo("data-provider-admin");
        assertThat(ReferenceChecks.kebab("CheckoutLoad")).isEqualTo("checkout-load");
    }
}
