package eu.keystoneqa.guard.config;

import java.util.List;

/**
 * The {@code references} section: cross-reference checks between features, folders, environment files, resources and
 * simulations. Artefacts that individually look fine but no longer fit together.
 *
 * @param pathMatchesService check {@code references.path-matches-service}: a feature whose path matches
 *     {@code servicePathPattern} carries the service tag of its folder, and service tags match their folder
 * @param serviceIsConfigured check {@code references.service-is-configured}: every tagged service is in the service
 *     registry and has a base URL in every environment
 * @param personasAreDefined check {@code references.personas-are-defined}: every persona named in a step is
 *     configured in every environment
 * @param resourcesExist check {@code references.resources-exist}: every referenced payload, schema or data file
 *     exists
 * @param noOrphanResources check {@code references.no-orphan-resources}: every file in the resource folders is
 *     referenced
 * @param environmentParity check {@code references.environment-parity}: all environments define the same keys, and
 *     only local environments point to localhost
 * @param perfSlaMatchesSimulation check {@code references.perf-sla-matches-simulation}: SLA keys and simulation
 *     classes match
 * @param tagTargets check {@code references.tag-targets}: tags of {@code tagTargetList} point to an existing class
 *     or resource
 * @param serviceTagPrefix prefix of service tags, for example {@code @service_}
 * @param servicePathPattern Java regex matched against the feature path below the features directory; group 1 is
 *     the service folder, for example {@code ([^/]+)/.+}; none: {@code path-matches-service} is inactive
 * @param serviceRegistry fully qualified name of the enum listing the services; none: registry not checked
 * @param serviceUrlKey environment key of a service's base URL; {@code {service}} is the service name
 * @param personaKeys environment keys every persona needs; {@code {persona}} is the kebab-case persona name
 * @param referencePatterns regexes finding resource references in features and Java sources (group 1 if present,
 *     else the whole match), resolved against the test resources
 * @param orphanDirs folders below the test resources whose files must be referenced
 * @param localEnvironments environments (file names without extension) allowed to point to localhost
 * @param perfSlaPrefix prefix of a simulation's SLA keys; {@code {simulation}} is the kebab-case simulation name
 * @param tagTargetList tag families and the class or resource each tag must point to
 * @param perfSimulationSuffix class name suffix of a performance simulation, removed from its id, for example
 *     {@code Simulation}
 * @param perfSimulationBaseClasses fully qualified base classes or interfaces of simulations, for example
 *     {@code io.gatling.javaapi.core.Simulation}
 */
public record ReferencesConfig(
        Severity pathMatchesService,
        Severity serviceIsConfigured,
        Severity personasAreDefined,
        Severity resourcesExist,
        Severity noOrphanResources,
        Severity environmentParity,
        Severity perfSlaMatchesSimulation,
        Severity tagTargets,
        String serviceTagPrefix,
        String servicePathPattern,
        String serviceRegistry,
        String serviceUrlKey,
        List<String> personaKeys,
        List<String> referencePatterns,
        List<String> orphanDirs,
        List<String> localEnvironments,
        String perfSlaPrefix,
        List<TagTarget> tagTargetList,
        String perfSimulationSuffix,
        List<String> perfSimulationBaseClasses) {

    /**
     * A tag family and what each of its tags points to: a class of the test code or a test resource. In
     * {@code className} and {@code resource}, {@code {name}} is the name captured by group 1 of {@code tag} and
     * {@code {Name}} the same name in PascalCase ({@code onboarding-request} becomes {@code OnboardingRequest}).
     *
     * @param tag Java regex matching the whole tag, with group 1 capturing the name, for example
     *     {@code @page_([a-z0-9-]+)}
     * @param className simple name of the class each tag needs, for example {@code {Name}Page}
     * @param inPackage ArchUnit package pattern the class must be in, for example {@code ..pages..} (optional)
     * @param resource path below the test resources each tag needs, for example {@code data/{name}.csv}
     */
    public record TagTarget(String tag, String className, String inPackage, String resource) {}
}
