package eu.keystoneqa.guard.engine;

import java.util.List;
import java.util.Optional;
import org.junit.platform.engine.DiscoverySelector;
import org.junit.platform.engine.EngineDiscoveryRequest;
import org.junit.platform.engine.EngineExecutionListener;
import org.junit.platform.engine.ExecutionRequest;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.TestEngine;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.UniqueId;
import org.junit.platform.engine.discovery.ClassSelector;
import org.junit.platform.engine.discovery.ClasspathRootSelector;
import org.junit.platform.engine.discovery.ModuleSelector;
import org.junit.platform.engine.discovery.PackageSelector;
import org.junit.platform.engine.discovery.UniqueIdSelector;
import org.junit.platform.engine.support.descriptor.AbstractTestDescriptor;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.support.descriptor.EngineDescriptor;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.opentest4j.TestAbortedException;

/**
 * JUnit Platform engine that runs the keystoneQA guards in every project that has {@code keystoneqa-guard} on its
 * test classpath: no test class, Surefire configuration or other code is needed in the project.
 *
 * <p>The engine is registered through {@code META-INF/services/org.junit.platform.engine.TestEngine}, so Maven
 * Surefire/Failsafe, Gradle and IDEs find it like the Jupiter or Cucumber engine. It contributes its guards whenever a
 * test run selects classes, packages or classpath roots (a normal {@code mvn test}), and not when only single test
 * methods are selected. A guard group is only contributed when the project has something it checks: an API-only
 * project without feature files gets the architecture and code guards (when it has compiled test classes), plus the
 * reference guard when it has an environments directory. A Surefire {@code -Dtest=...} filter applies to the guards
 * like to any test class ({@link SurefireTestFilter}): {@code -Dtest=OrderTest} runs without them.
 *
 * <p>Base properties (locations, on/off) are JUnit configuration parameters, see {@link GuardSettings}; the rules are
 * configured in {@code keystoneqa-guards.yml}.
 */
public final class KeystoneGuardEngine implements TestEngine {

    /** Engine id, for example for {@code @IncludeEngines} or {@code @ExcludeEngines}. */
    public static final String ENGINE_ID = "keystoneqa-guards";

    private static final List<Class<? extends DiscoverySelector>> RUN_SELECTORS =
            List.of(ClassSelector.class, ClasspathRootSelector.class, PackageSelector.class, ModuleSelector.class);

    /** Created by the JUnit Platform through {@link java.util.ServiceLoader}. */
    public KeystoneGuardEngine() {}

    @Override
    public String getId() {
        return ENGINE_ID;
    }

    @Override
    public Optional<String> getGroupId() {
        return Optional.of("eu.keystoneqa");
    }

    @Override
    public Optional<String> getArtifactId() {
        return Optional.of("keystoneqa-guard");
    }

    @Override
    public TestDescriptor discover(EngineDiscoveryRequest request, UniqueId uniqueId) {
        EngineDescriptor engine = new EngineDescriptor(uniqueId, "keystoneQA Guard");
        GuardSettings settings = GuardSettings.from(request.getConfigurationParameters());
        if (!settings.enabled()) {
            return engine;
        }
        boolean wholeRun = RUN_SELECTORS.stream()
                .anyMatch(type -> !request.getSelectorsByType(type).isEmpty());
        List<UniqueId> selected = request.getSelectorsByType(UniqueIdSelector.class).stream()
                .map(UniqueIdSelector::getUniqueId)
                .filter(id -> id.hasPrefix(uniqueId))
                .toList();
        if (!wholeRun && selected.isEmpty()) {
            return engine;
        }
        Optional<SurefireTestFilter> testFilter =
                SurefireTestFilter.from(request.getConfigurationParameters().get(SurefireTestFilter.PROPERTY));
        for (GuardGroup group : groups(settings)) {
            if (!group.applies()) {
                continue;
            }
            boolean groupInRun = wholeRun
                    && testFilter
                            .map(f -> f.includes(group.getClass().getName()))
                            .orElse(true);
            GroupDescriptor groupDescriptor = new GroupDescriptor(uniqueId, group);
            group.checks().stream()
                    .map(check -> new CheckDescriptor(groupDescriptor, group, check))
                    .filter(check -> groupInRun
                            || selected.stream()
                                    .anyMatch(id -> check.getUniqueId().hasPrefix(id)))
                    .forEach(groupDescriptor::addChild);
            if (!groupDescriptor.getChildren().isEmpty()) {
                engine.addChild(groupDescriptor);
            }
        }
        return engine;
    }

    @Override
    public void execute(ExecutionRequest request) {
        EngineExecutionListener listener = request.getEngineExecutionListener();
        TestDescriptor engine = request.getRootTestDescriptor();
        listener.executionStarted(engine);
        for (TestDescriptor child : engine.getChildren()) {
            GroupDescriptor group = (GroupDescriptor) child;
            listener.executionStarted(group);
            for (TestDescriptor test : group.getChildren()) {
                CheckDescriptor check = (CheckDescriptor) test;
                listener.executionStarted(check);
                listener.executionFinished(check, run(group.group, check.checkId));
            }
            listener.executionFinished(group, TestExecutionResult.successful());
        }
        listener.executionFinished(engine, TestExecutionResult.successful());
    }

    private static List<GuardGroup> groups(GuardSettings settings) {
        return List.of(
                new KeystoneFeatureGuard(settings),
                new KeystoneGherkinGuard(settings),
                new KeystoneReferenceGuard(settings),
                new KeystoneArchitectureGuard(settings),
                new KeystoneCodeGuard(settings));
    }

    private static TestExecutionResult run(GuardGroup group, String checkId) {
        try {
            group.run(checkId);
            return TestExecutionResult.successful();
        } catch (TestAbortedException e) {
            return TestExecutionResult.aborted(e);
        } catch (OutOfMemoryError e) {
            throw e; // like JUnit itself: the run cannot continue reliably
        } catch (Throwable t) {
            return TestExecutionResult.failed(t);
        }
    }

    /** One guard group, reported like a test class (Surefire: one report per group). */
    private static final class GroupDescriptor extends AbstractTestDescriptor {

        private final GuardGroup group;

        GroupDescriptor(UniqueId engineId, GuardGroup group) {
            super(engineId.append("guard", group.id()), group.displayName(), ClassSource.from(group.getClass()));
            this.group = group;
        }

        @Override
        public Type getType() {
            return Type.CONTAINER;
        }
    }

    /**
     * One check, reported like a test method. The method source lets Surefire's {@code -Dtest} filter skip the guards
     * when another test is selected.
     */
    private static final class CheckDescriptor extends AbstractTestDescriptor {

        private final String checkId;

        CheckDescriptor(GroupDescriptor parent, GuardGroup group, GuardGroup.Check check) {
            super(
                    parent.getUniqueId().append("check", check.id()),
                    check.id() + ": " + check.description(),
                    MethodSource.from(group.getClass().getName(), check.id()));
            this.checkId = check.id();
        }

        @Override
        public Type getType() {
            return Type.TEST;
        }

        @Override
        public String getLegacyReportingName() {
            return checkId;
        }
    }
}
