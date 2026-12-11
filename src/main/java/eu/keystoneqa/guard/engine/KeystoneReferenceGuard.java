package eu.keystoneqa.guard.engine;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import eu.keystoneqa.guard.config.GuardConfig;
import eu.keystoneqa.guard.config.ReferencesConfig;
import eu.keystoneqa.guard.references.ReferenceChecks;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;

/**
 * keystoneQA Guard: cross-reference consistency between feature files, test resources, environment files and code.
 *
 * <p>Checks the {@code references.*} rules of {@code keystoneqa-guards.yml}: service tags match the feature paths and
 * the configured services, personas are defined, referenced resources exist and are all referenced, the environment
 * files have the same keys, every performance simulation has its SLA, and configured tag families point to existing
 * classes or resources. Contributed when the project has feature
 * files or environment files.
 */
final class KeystoneReferenceGuard implements GuardGroup {

    private record Rule(Check check, BiFunction<ProjectScan, GuardConfig, Collection<String>> violations) {}

    private static final List<Rule> RULES = List.of(
            rule(
                    "path-matches-service",
                    "service tags match the feature paths",
                    (s, c) -> ReferenceChecks.pathMatchesService(
                            s.features(),
                            c.references().serviceTagPrefix(),
                            c.references().servicePathPattern())),
            rule(
                    "service-is-configured",
                    "every tagged service is configured",
                    KeystoneReferenceGuard::serviceIsConfigured),
            rule(
                    "personas-are-defined",
                    "every persona has credentials in every environment",
                    (s, c) -> ReferenceChecks.personasAreDefined(
                            s.features(),
                            c.gherkin().personaPattern(),
                            s.environments(),
                            s.environmentsLabel(),
                            c.references().personaKeys())),
            rule(
                    "resources-exist",
                    "every referenced resource exists",
                    (s, c) -> ReferenceChecks.resourcesExist(
                            references(s, c), List.of(s.testResources(), s.featuresDir()))),
            rule(
                    "no-orphan-resources",
                    "every resource is referenced",
                    (s, c) -> ReferenceChecks.noOrphanResources(
                            s.testResources(), c.references().orphanDirs(), references(s, c))),
            rule(
                    "environment-parity",
                    "environment files have the same keys",
                    (s, c) -> ReferenceChecks.environmentParity(
                            s.environments(),
                            s.environmentsLabel(),
                            c.references().localEnvironments())),
            rule(
                    "perf-sla-matches-simulation",
                    "every performance simulation has its SLA",
                    (s, c) -> ReferenceChecks.perfSlaMatchesSimulation(
                            s.classesIfPresent(),
                            c.architecture().packages().perf(),
                            s.environments(),
                            s.environmentsLabel(),
                            c.references().perfSlaPrefix(),
                            c.references().perfSimulationSuffix(),
                            c.references().perfSimulationBaseClasses() == null
                                    ? List.of()
                                    : c.references().perfSimulationBaseClasses())),
            rule("tag-targets", "tags point to existing classes or resources", KeystoneReferenceGuard::tagTargets));

    private final GuardSettings settings;

    KeystoneReferenceGuard(GuardSettings settings) {
        this.settings = settings;
    }

    private static Rule rule(
            String name, String description, BiFunction<ProjectScan, GuardConfig, Collection<String>> violations) {
        return new Rule(new Check("references." + name, description), violations);
    }

    @Override
    public String id() {
        return "references";
    }

    @Override
    public String displayName() {
        return "keystoneQA Guard: references";
    }

    @Override
    public List<Check> checks() {
        return RULES.stream().map(Rule::check).toList();
    }

    @Override
    public boolean applies() {
        return settings.isSet(GuardSettings.FEATURES_DIR)
                || ProjectScan.hasFeatureFiles(settings.featuresDir())
                || settings.isSet(GuardSettings.ENVIRONMENTS_DIR)
                || Files.isDirectory(settings.environmentsDir());
    }

    @Override
    public void run(String checkId) {
        Rule rule = RULES.stream()
                .filter(r -> r.check().id().equals(checkId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown check " + checkId));
        Enforcement.enforce(settings, checkId, () -> rule.violations().apply(settings.scan(), settings.config()));
    }

    private static List<ReferenceChecks.Reference> references(ProjectScan scan, GuardConfig config) {
        return ReferenceChecks.references(
                scan.features(), scan.sources(), config.references().referencePatterns());
    }

    private static Collection<String> serviceIsConfigured(ProjectScan scan, GuardConfig config) {
        ReferencesConfig references = config.references();
        String registry = references.serviceRegistry();
        return ReferenceChecks.serviceIsConfigured(
                scan.features(),
                references.serviceTagPrefix(),
                registry(registry),
                registry,
                scan.environments(),
                scan.environmentsLabel(),
                references.serviceUrlKey());
    }

    private static Collection<String> tagTargets(ProjectScan scan, GuardConfig config) {
        List<ReferencesConfig.TagTarget> targets = config.references().tagTargetList() == null
                ? List.of()
                : config.references().tagTargetList();
        if (targets.isEmpty()) {
            return List.of();
        }
        // Classes are imported only when a target points to one.
        boolean needsClasses = targets.stream()
                .anyMatch(t -> t.className() != null && !t.className().isBlank());
        return ReferenceChecks.tagTargets(
                scan.features(),
                targets,
                needsClasses ? scan.classesIfPresent() : new ClassFileImporter().importClasses(List.of()),
                List.of(scan.testResources(), scan.featuresDir()));
    }

    // The registry is an enum of the test project, so it is loaded from the test classpath.
    private static Optional<Set<String>> registry(String className) {
        if (className == null || className.isBlank()) {
            return Optional.empty();
        }
        Class<?> type;
        try {
            type = Class.forName(className, false, Thread.currentThread().getContextClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            throw new AssertionError("references.service-registry: class " + className
                    + " is not on the test classpath; fix the class name or remove the setting");
        }
        Object[] constants = type.getEnumConstants();
        if (constants == null) {
            throw new AssertionError("references.service-registry: " + className + " is not an enum");
        }
        Set<String> services = new TreeSet<>();
        Arrays.stream(constants)
                .map(c -> ReferenceChecks.normalise(((Enum<?>) c).name()))
                .forEach(services::add);
        return Optional.of(services);
    }
}
