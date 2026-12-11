package eu.keystoneqa.guard.references;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.PackageMatcher;
import eu.keystoneqa.guard.code.JavaSource;
import eu.keystoneqa.guard.config.ReferencesConfig.TagTarget;
import eu.keystoneqa.guard.gherkin.GherkinChecks;
import eu.keystoneqa.guard.gherkin.GherkinChecks.Located;
import eu.keystoneqa.guard.gherkin.GherkinFeature;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Examples;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Scenario;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Step;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Cross-reference checks: features, folders, environment files, resources and simulations that individually look
 * fine but no longer fit together.
 *
 * <p>Each method returns one violation per problem. Environment problems are located by the environment file
 * ({@code environments/qa.properties} or {@code environments/qa.yml}), feature problems by the feature line.
 */
public final class ReferenceChecks {

    private static final Pattern LOCALHOST = Pattern.compile("(?i)\\b(localhost|127\\.0\\.0\\.1)\\b");

    /**
     * A resource referenced from a feature or a Java source.
     *
     * @param location where it is referenced, for example {@code features/orders/create.feature:12}
     * @param path referenced path relative to the test resources, for example {@code payloads/order.json}
     */
    public record Reference(String location, String path) {}

    private ReferenceChecks() {}

    /**
     * {@code references.path-matches-service}: a feature whose path matches {@code pathPattern} carries the service
     * tag of its folder, and no service tag contradicts the folder. Folder and tag are compared ignoring case and
     * separators, so {@code user-roles/} matches {@code @service_userRoles} and {@code @service_user_roles}.
     *
     * @param features parsed features
     * @param tagPrefix prefix of service tags, for example {@code @service_}
     * @param pathPattern Java regex matched against the whole feature path below the features directory, group 1
     *     capturing the service folder; {@code null} or blank: the check is inactive
     * @return one violation per untagged or mistagged feature
     */
    public static List<String> pathMatchesService(List<GherkinFeature> features, String tagPrefix, String pathPattern) {
        List<String> violations = new ArrayList<>();
        if (pathPattern == null || pathPattern.isBlank()) {
            return violations;
        }
        Pattern pattern = Pattern.compile(pathPattern);
        for (GherkinFeature feature : features) {
            Matcher matcher = pattern.matcher(feature.relativePath());
            if (!matcher.matches() || matcher.group(1) == null) {
                continue;
            }
            String folder = matcher.group(1);
            String expected = canonical(folder);
            String at = feature.at(Math.max(feature.line(), 1)) + " Feature '" + feature.name() + "'";
            boolean onFeature = feature.tags().stream().anyMatch(t -> isService(t, tagPrefix, expected));
            boolean onEveryScenario = !feature.scenarios().isEmpty()
                    && feature.scenarios().stream()
                            .allMatch(s -> s.tags().stream().anyMatch(t -> isService(t, tagPrefix, expected)));
            if (!onFeature && !onEveryScenario) {
                violations.add(at + ": lives in " + folder + "/ but is not tagged " + tagPrefix + folder);
            }
            for (String tag : serviceTags(feature, tagPrefix)) {
                if (!isService(tag, tagPrefix, expected)) {
                    violations.add(at + ": tagged " + tag + " but lives in " + folder + "/ - move the file or fix"
                            + " the tag");
                }
            }
        }
        return violations;
    }

    /**
     * {@code references.tag-targets}: every tag of a configured family points to an existing class or resource, for
     * example {@code @page_welcome} to a class {@code WelcomePage} or {@code @dataset_users} to {@code data/users.csv}.
     * Each distinct tag is reported once, at its first occurrence.
     *
     * @param features parsed features
     * @param targets tag families and their targets
     * @param classes compiled test classes
     * @param resourceRoots folders resources are resolved against
     * @return one violation per tag without its target
     */
    public static List<String> tagTargets(
            List<GherkinFeature> features, List<TagTarget> targets, JavaClasses classes, List<Path> resourceRoots) {
        List<String> violations = new ArrayList<>();
        if (targets.isEmpty()) {
            return violations;
        }
        Map<String, String> firstSeen = new LinkedHashMap<>();
        for (GherkinFeature feature : features) {
            feature.tags().forEach(t -> firstSeen.putIfAbsent(t, feature.at(Math.max(feature.line(), 1))));
            for (Scenario scenario : feature.scenarios()) {
                scenario.tags().forEach(t -> firstSeen.putIfAbsent(t, feature.at(scenario.line())));
                for (Examples examples : scenario.examples()) {
                    examples.tags().forEach(t -> firstSeen.putIfAbsent(t, feature.at(examples.line())));
                }
            }
        }
        Map<String, Set<String>> packagesBySimpleName = new TreeMap<>();
        for (JavaClass type : classes) {
            packagesBySimpleName
                    .computeIfAbsent(type.getSimpleName(), k -> new TreeSet<>())
                    .add(type.getPackageName());
        }
        firstSeen.forEach((tag, at) -> {
            for (TagTarget target : targets) {
                Matcher matcher = Pattern.compile(target.tag()).matcher(tag);
                if (!matcher.matches() || matcher.group(1) == null) {
                    continue;
                }
                String name = matcher.group(1);
                if (target.className() != null && !target.className().isBlank()) {
                    String className = expand(target.className(), name);
                    String inPackage = target.inPackage();
                    boolean found = packagesBySimpleName.getOrDefault(className, Set.of()).stream()
                            .anyMatch(pkg -> inPackage == null
                                    || inPackage.isBlank()
                                    || PackageMatcher.of(inPackage).matches(pkg));
                    if (!found) {
                        violations.add(at + " " + tag + ": no class " + className
                                + (inPackage == null || inPackage.isBlank() ? "" : " in " + inPackage));
                    }
                } else {
                    String resource = expand(target.resource(), name);
                    if (resourceRoots.stream().noneMatch(root -> Files.isRegularFile(root.resolve(resource)))) {
                        violations.add(at + " " + tag + ": no resource " + resource);
                    }
                }
                break;
            }
        });
        return violations;
    }

    /**
     * {@code references.service-is-configured}: every tagged service is a known service and has a base URL in every
     * environment.
     *
     * @param features parsed features
     * @param tagPrefix prefix of service tags
     * @param registry known service names (lower case, {@code -} for {@code _}), empty when there is no registry
     * @param registryName name of the registry, for messages
     * @param environments environment file name to its keys and values
     * @param environmentsLabel environments directory as shown in messages, for example {@code environments}
     * @param urlKey key of a service's base URL, with {@code {service}}
     * @return one violation per unknown service and per missing base URL
     */
    public static List<String> serviceIsConfigured(
            List<GherkinFeature> features,
            String tagPrefix,
            Optional<Set<String>> registry,
            String registryName,
            Map<String, Map<String, String>> environments,
            String environmentsLabel,
            String urlKey) {
        Map<String, String> services = new TreeMap<>();
        for (GherkinFeature feature : features) {
            serviceTags(feature, tagPrefix)
                    .forEach(tag -> services.putIfAbsent(
                            tag.substring(tagPrefix.length()), feature.at(Math.max(feature.line(), 1))));
        }
        List<String> violations = new ArrayList<>();
        services.forEach((service, at) -> {
            if (registry.isPresent() && !registry.get().contains(normalise(service))) {
                violations.add(at + " " + tagPrefix + service + ": not a service of " + registryName);
            }
            String key = urlKey.replace("{service}", service);
            environments.forEach((environment, properties) -> {
                if (!properties.containsKey(key)) {
                    violations.add(at + " " + tagPrefix + service + ": " + key + " missing in " + environmentsLabel
                            + "/" + environment);
                }
            });
        });
        return violations;
    }

    /**
     * {@code references.personas-are-defined}: every persona named in a step is configured in every environment.
     *
     * @param features parsed features
     * @param personaPattern regex finding persona names in steps (group 1)
     * @param environments environment file name to its keys and values
     * @param environmentsLabel environments directory as shown in messages
     * @param personaKeys keys every persona needs, with {@code {persona}}
     * @return one violation per persona, environment and missing key
     */
    public static List<String> personasAreDefined(
            List<GherkinFeature> features,
            String personaPattern,
            Map<String, Map<String, String>> environments,
            String environmentsLabel,
            List<String> personaKeys) {
        Pattern pattern = Pattern.compile(personaPattern);
        Map<String, String> personas = new LinkedHashMap<>();
        for (GherkinFeature feature : features) {
            for (Scenario scenario : feature.scenarios()) {
                for (Located step : GherkinChecks.expandedSteps(scenario)) {
                    Matcher matcher = pattern.matcher(step.text());
                    while (matcher.find()) {
                        String persona = matcher.group(1);
                        if (persona != null && !persona.contains("<")) {
                            personas.putIfAbsent(persona, feature.at(step.line()));
                        }
                    }
                }
            }
        }
        List<String> violations = new ArrayList<>();
        personas.forEach((persona, at) -> {
            String id = kebab(persona);
            environments.forEach((environment, properties) -> {
                for (String template : personaKeys) {
                    String key = template.replace("{persona}", id);
                    if (!properties.containsKey(key)) {
                        violations.add(at + " persona \"" + persona + "\": " + key + " missing in " + environmentsLabel
                                + "/" + environment);
                    }
                }
            });
        });
        return violations;
    }

    /**
     * Finds the resources referenced from features (steps, tables, doc strings, examples) and Java string literals.
     *
     * @param features parsed features
     * @param sources tokenised test sources
     * @param patterns regexes of references (group 1 if present, else the whole match)
     * @return the references in file order
     */
    public static List<Reference> references(
            List<GherkinFeature> features, List<JavaSource> sources, List<String> patterns) {
        List<Pattern> compiled = patterns.stream().map(Pattern::compile).toList();
        List<Reference> references = new ArrayList<>();
        for (GherkinFeature feature : features) {
            List<Located> texts = new ArrayList<>();
            feature.backgrounds().forEach(b -> b.steps().forEach(s -> texts.add(located(s))));
            for (Scenario scenario : feature.scenarios()) {
                scenario.steps().forEach(s -> texts.add(located(s)));
                for (Examples examples : scenario.examples()) {
                    examples.rows().forEach(row -> texts.add(new Located(examples.line(), "", String.join(" ", row))));
                }
            }
            texts.forEach(t -> find(compiled, t.text(), feature.at(t.line()), references));
        }
        for (JavaSource source : sources) {
            source.tokens().stream()
                    .filter(t -> t.kind() == JavaSource.Kind.STRING)
                    .forEach(t -> find(compiled, t.text(), source.at(t.line()), references));
        }
        return references;
    }

    /**
     * {@code references.resources-exist}: every referenced resource exists.
     *
     * @param references references found by {@link #references}
     * @param roots directories a reference is resolved against, usually the test resources and the features
     * @return one violation per missing resource
     */
    public static List<String> resourcesExist(List<Reference> references, List<Path> roots) {
        List<String> violations = new ArrayList<>();
        for (Reference reference : references) {
            if (roots.stream().noneMatch(root -> Files.isRegularFile(root.resolve(reference.path())))) {
                violations.add(reference.location() + " \"" + reference.path() + "\" does not exist");
            }
        }
        return violations;
    }

    /**
     * {@code references.no-orphan-resources}: every file in the resource folders is referenced.
     *
     * @param testResources test resources directory
     * @param dirs folders below {@code testResources} to check
     * @param references references found by {@link #references}
     * @return one violation per unreferenced file
     */
    public static List<String> noOrphanResources(Path testResources, List<String> dirs, List<Reference> references) {
        Set<String> referenced = new LinkedHashSet<>();
        references.forEach(r -> referenced.add(r.path()));
        List<String> violations = new ArrayList<>();
        for (String dir : dirs) {
            Path folder = testResources.resolve(dir);
            if (!Files.isDirectory(folder)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(folder)) {
                for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                    String path = testResources.relativize(file).toString().replace('\\', '/');
                    if (!referenced.contains(path)) {
                        violations.add(path + " is not referenced by any feature or Java source - delete it");
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot list " + folder.toAbsolutePath(), e);
            }
        }
        return violations;
    }

    /**
     * {@code references.environment-parity}: all environments define the same keys, and only local environments
     * point to {@code localhost} or {@code 127.0.0.1}.
     *
     * @param environments environment file name to its keys and values
     * @param environmentsLabel environments directory as shown in messages
     * @param localEnvironments environments allowed to point to localhost
     * @return one violation per missing key and per local value in a shared environment
     */
    public static List<String> environmentParity(
            Map<String, Map<String, String>> environments, String environmentsLabel, List<String> localEnvironments) {
        Set<String> allKeys = new TreeSet<>();
        environments.values().forEach(p -> allKeys.addAll(p.keySet()));
        List<String> violations = new ArrayList<>();
        environments.forEach((environment, properties) -> {
            String file = environmentsLabel + "/" + environment;
            for (String key : allKeys) {
                if (!properties.containsKey(key)) {
                    violations.add(file + ": " + key + " is missing (defined in another environment)");
                }
            }
            if (!localEnvironments.contains(Environments.name(environment))) {
                properties.forEach((key, value) -> {
                    if (LOCALHOST.matcher(value).find()) {
                        violations.add(file + ": " + key + " points to localhost - only " + localEnvironments + " may");
                    }
                });
            }
        });
        return violations;
    }

    /**
     * {@code references.perf-sla-matches-simulation}: every simulation has SLA keys in every environment, and every
     * simulation-specific key belongs to an existing simulation.
     *
     * @param classes compiled test classes
     * @param perfPackage ArchUnit package pattern of the simulations
     * @param environments environment file name to its keys and values
     * @param environmentsLabel environments directory as shown in messages
     * @param slaPrefix prefix of a simulation's SLA keys, with {@code {simulation}}
     * @param suffix class name suffix of a simulation, for example {@code Simulation}
     * @param baseClasses base classes or interfaces of simulations, for example Gatling's {@code Simulation}
     * @return one violation per simulation without SLA keys and per key without a simulation
     */
    public static List<String> perfSlaMatchesSimulation(
            JavaClasses classes,
            String perfPackage,
            Map<String, Map<String, String>> environments,
            String environmentsLabel,
            String slaPrefix,
            String suffix,
            List<String> baseClasses) {
        PackageMatcher perf = PackageMatcher.of(perfPackage);
        Map<String, JavaClass> simulations = new TreeMap<>();
        for (JavaClass javaClass : classes) {
            if (perf.matches(javaClass.getPackageName())
                    && javaClass.isTopLevelClass()
                    && !javaClass.getModifiers().contains(JavaModifier.ABSTRACT)
                    && !javaClass.isInterface()
                    && (javaClass.getSimpleName().endsWith(suffix)
                            || baseClasses.stream().anyMatch(javaClass::isAssignableTo))) {
                simulations.put(simulationId(javaClass.getSimpleName(), suffix), javaClass);
            }
        }
        int placeholder = slaPrefix.indexOf("{simulation}");
        String namespace = slaPrefix.substring(0, placeholder);
        List<String> violations = new ArrayList<>();
        simulations.forEach((id, simulation) -> {
            String prefix = slaPrefix.replace("{simulation}", id);
            String at = "Class <" + simulation.getName() + "> " + simulation.getSourceCodeLocation();
            if (environments.isEmpty()) {
                violations.add(
                        at + ": no " + prefix + "* keys - there are no environment files in " + environmentsLabel);
            }
            environments.forEach((environment, properties) -> {
                if (properties.keySet().stream().noneMatch(k -> k.startsWith(prefix))) {
                    violations.add(at + ": no " + prefix + "* keys in " + environmentsLabel + "/" + environment
                            + " - a load test needs assertions");
                }
            });
        });
        environments.forEach((environment, properties) -> {
            for (String key : properties.keySet()) {
                if (!key.startsWith(namespace)) {
                    continue;
                }
                String rest = key.substring(namespace.length());
                int dot = rest.indexOf('.');
                if (dot > 0 && !simulations.containsKey(rest.substring(0, dot))) {
                    violations.add(environmentsLabel + "/" + environment + ": " + key + " belongs to no simulation in "
                            + perfPackage + " - rename or delete it");
                }
            }
        });
        return violations;
    }

    /**
     * Turns a persona or class name into its kebab-case key: {@code data provider admin} becomes
     * {@code data-provider-admin}, {@code CheckoutLoad} becomes {@code checkout-load}.
     *
     * @param name name to convert
     * @return lower-case words joined by {@code -}
     */
    public static String kebab(String name) {
        String words = name.replaceAll("([\\p{Ll}\\p{N}])(\\p{Lu})", "$1 $2");
        return words.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-|-$", "");
    }

    /**
     * Normalises a service name for the registry comparison: lower case, {@code -} for {@code _}.
     *
     * @param service service name or enum constant
     * @return normalised name
     */
    public static String normalise(String service) {
        return service.toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Turns a tag name into PascalCase: {@code onboarding-request} and {@code onboarding_request} become
     * {@code OnboardingRequest}, {@code userRoles} becomes {@code UserRoles}.
     *
     * @param name name to convert
     * @return the parts split on non-alphanumerics, each starting upper case
     */
    public static String pascal(String name) {
        StringBuilder result = new StringBuilder();
        for (String part : name.split("[^\\p{L}\\p{N}]+")) {
            if (!part.isEmpty()) {
                result.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
            }
        }
        return result.toString();
    }

    private static String expand(String template, String name) {
        return template.replace("{name}", name).replace("{Name}", pascal(name));
    }

    private static String canonical(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private static boolean isService(String tag, String tagPrefix, String canonicalFolder) {
        return tag.startsWith(tagPrefix)
                && canonical(tag.substring(tagPrefix.length())).equals(canonicalFolder);
    }

    static String simulationId(String simpleName, String suffix) {
        String base = simpleName.endsWith(suffix) && simpleName.length() > suffix.length()
                ? simpleName.substring(0, simpleName.length() - suffix.length())
                : simpleName;
        return kebab(base);
    }

    private static Set<String> serviceTags(GherkinFeature feature, String tagPrefix) {
        Set<String> tags = new TreeSet<>();
        feature.tags().stream().filter(t -> t.startsWith(tagPrefix)).forEach(tags::add);
        for (Scenario scenario : feature.scenarios()) {
            scenario.tags().stream().filter(t -> t.startsWith(tagPrefix)).forEach(tags::add);
            for (Examples examples : scenario.examples()) {
                examples.tags().stream().filter(t -> t.startsWith(tagPrefix)).forEach(tags::add);
            }
        }
        return tags;
    }

    private static Located located(Step step) {
        return new Located(step.line(), "", step.fullText());
    }

    private static void find(List<Pattern> patterns, String text, String location, List<Reference> references) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                String path =
                        matcher.groupCount() >= 1 && matcher.group(1) != null ? matcher.group(1) : matcher.group();
                path = path.replaceFirst("^classpath:", "").replaceFirst("^/+", "");
                references.add(new Reference(location, path));
            }
        }
    }
}
