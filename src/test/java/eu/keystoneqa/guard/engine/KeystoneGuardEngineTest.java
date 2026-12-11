package eu.keystoneqa.guard.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectUniqueId;
import static org.junit.platform.testkit.engine.EventConditions.abortedWithReason;
import static org.junit.platform.testkit.engine.EventConditions.event;
import static org.junit.platform.testkit.engine.EventConditions.finishedWithFailure;
import static org.junit.platform.testkit.engine.EventConditions.test;
import static org.junit.platform.testkit.engine.TestExecutionResultConditions.message;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.engine.DiscoverySelector;
import org.junit.platform.engine.UniqueId;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;

class KeystoneGuardEngineTest {

    private static final DiscoverySelector WHOLE_RUN = selectPackage("eu.keystoneqa.guard.fixtures");

    @TempDir
    Path tmp;

    @Test
    void compliant_project_passes_every_check() {
        run(fixture("compliant"), WHOLE_RUN).testEvents().assertStatistics(s -> s.started(39)
                .succeeded(39));

        assertThat(tmp.resolve("report").resolve("report.md")).exists();
    }

    @Test
    void drifting_project_fails_the_checks_it_breaks() {
        run(fixture("drifting"), WHOLE_RUN)
                .testEvents()
                .assertStatistics(s -> s.started(39).succeeded(30).failed(9))
                .assertThatEvents()
                .haveExactly(1, failed("features.tag-taxonomy"))
                .haveExactly(1, failed("features.kebab-case-paths"))
                .haveExactly(1, failed("steps.coverage"))
                .haveExactly(1, failed("steps.no-unused", "theCustomerCancelsTheOrder"))
                .haveExactly(1, failed("gherkin.banned-phrases", "clicks"))
                .haveExactly(1, failed("gherkin.no-empty-feature"))
                .haveExactly(1, failed("references.environment-parity", "service.checkout.timeout"))
                .haveExactly(1, failed("architecture.no-thread-sleep"))
                .haveExactly(1, failed("code.todo-has-issue", "CheckoutSteps.java"));
    }

    @Test
    void baseline_accepts_existing_drift() {
        Map<String, String> drifting = fixture("drifting");
        drifting.put(GuardSettings.BASELINE_UPDATE, "true");
        run(drifting, WHOLE_RUN).testEvents().assertStatistics(s -> s.succeeded(39));

        drifting.remove(GuardSettings.BASELINE_UPDATE);
        run(drifting, WHOLE_RUN).testEvents().assertStatistics(s -> s.succeeded(39)
                .failed(0));
    }

    @Test
    void baseline_update_drops_sections_of_unknown_checks() throws IOException {
        Path baseline = tmp.resolve("baseline.yml");
        Files.writeString(baseline, "architecture.steps-do-not-use-playwright:\n  - old debt\n");
        Map<String, String> compliant = fixture("compliant");
        run(compliant, WHOLE_RUN).testEvents().assertStatistics(s -> s.failed(39));

        compliant.put(GuardSettings.BASELINE_UPDATE, "true");
        run(compliant, WHOLE_RUN).testEvents().assertStatistics(s -> s.succeeded(39));

        assertThat(baseline).doesNotExist();
    }

    @Test
    void joins_runs_of_test_classes() {
        run(fixture("compliant"), selectClass(KeystoneGuardEngineTest.class))
                .testEvents()
                .assertStatistics(s -> s.started(39));
    }

    @Test
    void stays_out_of_runs_of_single_methods() {
        run(fixture("compliant"), selectMethod(KeystoneGuardEngineTest.class, "stays_out_of_runs_of_single_methods"))
                .allEvents()
                .assertStatistics(s -> s.started(1).finished(1));
    }

    @Test
    void can_be_disabled() {
        Map<String, String> parameters = fixture("compliant");
        parameters.put(GuardSettings.ENABLED, "false");

        run(parameters, WHOLE_RUN).allEvents().assertStatistics(s -> s.started(1)
                .finished(1));
    }

    @Test
    void follows_the_surefire_test_filter() {
        Map<String, String> parameters = fixture("compliant");
        parameters.put(SurefireTestFilter.PROPERTY, "OrderTest");
        run(parameters, WHOLE_RUN).allEvents().assertStatistics(s -> s.started(1));

        parameters.put(SurefireTestFilter.PROPERTY, "OrderTest,KeystoneArchitectureGuard");
        run(parameters, WHOLE_RUN).testEvents().assertStatistics(s -> s.started(8));
    }

    @Test
    void runs_only_the_selected_check() {
        UniqueId check = UniqueId.forEngine(KeystoneGuardEngine.ENGINE_ID)
                .append("guard", "architecture")
                .append("check", "architecture.no-thread-sleep");

        run(fixture("drifting"), selectUniqueId(check)).testEvents().assertStatistics(s -> s.started(1)
                .failed(1));
    }

    @Test
    void contributes_no_feature_checks_without_feature_files() {
        Map<String, String> parameters = fixture("compliant");
        parameters.put(GuardSettings.PROJECT_DIR, tmp.toString());
        parameters.remove(GuardSettings.FEATURES_DIR);
        parameters.remove(GuardSettings.ENVIRONMENTS_DIR);
        for (String location :
                List.of(GuardSettings.TEST_CLASSES, GuardSettings.TEST_SOURCES, GuardSettings.TEST_RESOURCES)) {
            parameters.put(
                    location, Path.of(parameters.get(location)).toAbsolutePath().toString());
        }

        EngineExecutionResults results = run(parameters, WHOLE_RUN);

        results.testEvents().assertStatistics(s -> s.started(15).succeeded(15).skipped(0));
        results.containerEvents()
                .assertThatEvents()
                .noneMatch(e -> e.getTestDescriptor().getUniqueId().toString().contains("[guard:features]"))
                .noneMatch(e -> e.getTestDescriptor().getUniqueId().toString().contains("[guard:gherkin]"))
                .noneMatch(e -> e.getTestDescriptor().getUniqueId().toString().contains("[guard:references]"));
    }

    @Test
    void contributes_reference_checks_for_environment_files_alone() {
        Map<String, String> parameters = fixture("drifting");
        parameters.remove(GuardSettings.FEATURES_DIR);
        parameters.put(SurefireTestFilter.PROPERTY, "KeystoneReferenceGuard");
        parameters.put(GuardSettings.PROJECT_DIR, tmp.toString());
        for (String location : List.of(
                GuardSettings.TEST_CLASSES,
                GuardSettings.TEST_SOURCES,
                GuardSettings.TEST_RESOURCES,
                GuardSettings.ENVIRONMENTS_DIR)) {
            parameters.put(
                    location, Path.of(parameters.get(location)).toAbsolutePath().toString());
        }

        run(parameters, WHOLE_RUN)
                .testEvents()
                .assertStatistics(s -> s.started(8).succeeded(7).failed(1))
                .assertThatEvents()
                .haveExactly(1, failed("references.environment-parity", "uat.properties"));
    }

    @Test
    void fails_when_a_configured_location_is_missing() {
        Map<String, String> parameters = fixture("compliant");
        parameters.put(
                GuardSettings.FEATURES_DIR, tmp.resolve("missing-features").toString());
        parameters.put(
                GuardSettings.TEST_CLASSES, tmp.resolve("missing-classes").toString());

        run(parameters, WHOLE_RUN)
                .testEvents()
                .assertStatistics(s -> s.started(39).failed(35).succeeded(4))
                .assertThatEvents()
                .haveExactly(22, event(finishedWithFailure(message(m -> m.contains(GuardSettings.FEATURES_DIR)))))
                .haveExactly(13, event(finishedWithFailure(message(m -> m.contains(GuardSettings.TEST_CLASSES)))));
    }

    @Test
    void reports_checks_that_are_off_as_aborted() {
        Map<String, String> parameters = fixture("drifting");
        parameters.put(GuardSettings.CONFIG, "fixtures/drifting/keystoneqa-guards-sleep-off.yml");

        run(parameters, WHOLE_RUN)
                .testEvents()
                .assertStatistics(s -> s.aborted(1).failed(8))
                .assertThatEvents()
                .haveExactly(
                        1,
                        event(
                                test("architecture.no-thread-sleep"),
                                abortedWithReason(message(m -> m.contains("is off")))));
    }

    @Test
    void continue_on_failure_reports_failing_checks_as_aborted() {
        Map<String, String> parameters = fixture("drifting");
        parameters.put(GuardSettings.CONTINUE_ON_FAILURE, "true");

        run(parameters, WHOLE_RUN)
                .testEvents()
                .assertStatistics(s -> s.started(39).succeeded(30).aborted(9).failed(0))
                .assertThatEvents()
                .haveExactly(
                        1,
                        event(
                                test("architecture.no-thread-sleep"),
                                abortedWithReason(message(m -> m.contains(GuardSettings.CONTINUE_ON_FAILURE)
                                        && m.contains("architecture.no-thread-sleep")))));
        assertThat(tmp.resolve("report").resolve("checks").resolve("architecture.no-thread-sleep.json"))
                .content()
                .contains("\"FAIL\"");
    }

    private Map<String, String> fixture(String name) {
        Map<String, String> parameters = new HashMap<>();
        parameters.put(SurefireTestFilter.PROPERTY, "");
        parameters.put(GuardSettings.ENABLED, "true");
        parameters.put(GuardSettings.CONFIG, "fixtures/" + name + "/keystoneqa-guards.yml");
        parameters.put(GuardSettings.FEATURES_DIR, "src/test/resources/fixtures/" + name + "/features");
        parameters.put(GuardSettings.FEATURES, "classpath:fixtures/" + name + "/features");
        parameters.put(GuardSettings.GLUE, "eu.keystoneqa.guard.fixtures." + name + ".steps");
        parameters.put(GuardSettings.TEST_CLASSES, "target/test-classes/eu/keystoneqa/guard/fixtures/" + name);
        parameters.put(GuardSettings.TEST_SOURCES, "src/test/java/eu/keystoneqa/guard/fixtures/" + name);
        parameters.put(GuardSettings.TEST_RESOURCES, "src/test/resources/fixtures/" + name);
        parameters.put(GuardSettings.ENVIRONMENTS_DIR, "src/test/resources/fixtures/" + name + "/environments");
        parameters.put(GuardSettings.BASELINE, tmp.resolve("baseline.yml").toString());
        parameters.put(GuardSettings.REPORT_DIR, tmp.resolve("report").toString());
        return parameters;
    }

    private static EngineExecutionResults run(Map<String, String> parameters, DiscoverySelector selector) {
        return EngineTestKit.engine(new KeystoneGuardEngine())
                .configurationParameters(parameters)
                .selectors(selector)
                .execute();
    }

    private static Condition<Event> failed(String check, String... details) {
        return event(
                test(check),
                finishedWithFailure(
                        message(m -> m.contains(check) && Arrays.stream(details).allMatch(m::contains))));
    }
}
