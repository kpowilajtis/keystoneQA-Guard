package eu.keystoneqa.guard.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

/**
 * Configuration of all KeystoneQA guards, one section per guard.
 *
 * <p>Read from the project's {@code keystoneqa-guards.yml} (test classpath) layered over keystoneqa-guard defaults: nested
 * mappings are merged key by key, any other value (list, scalar) replaces the default. A project therefore writes only
 * its tag taxonomy and the values it deliberately changes.
 *
 * <p>Reading is strict on purpose, because the file is itself a guard against drift: unknown or misspelt keys,
 * duplicate keys, wrong value types and YAML syntax errors fail with the file, the YAML path and, for syntax errors,
 * the line.
 *
 * <p>Every check has a {@link Severity} ({@code fail}, {@code warn}, {@code off}) and an id ({@link #checks()}).
 * Violations of a check can be accepted temporarily by a {@link SuppressionConfig suppression} in this file or, for
 * existing debt, by the generated baseline file ({@code eu.keystoneqa.guard.enforcement.Baseline}).
 *
 * @param tags tag taxonomy for feature files; project-specific, no defaults besides {@code unknown-tags}
 * @param features severities of the feature file checks
 * @param steps severities and limits of the step definition checks
 * @param gherkin severities and limits of the Gherkin quality checks
 * @param references severities and conventions of the cross-reference checks
 * @param architecture package conventions and rule severities of the architecture guard
 * @param code severities and settings of the code convention checks
 * @param suppressions accepted violations, each with a reason, a ticket and an end date
 */
public record GuardConfig(
        TagsConfig tags,
        FeaturesConfig features,
        StepsConfig steps,
        GherkinConfig gherkin,
        ReferencesConfig references,
        ArchitectureConfig architecture,
        CodeConfig code,
        List<SuppressionConfig> suppressions) {

    private static final Set<String> UNIQUE_SCOPES = Set.of("feature", "project");
    private static final Set<String> TITLE_STYLES = Set.of("sentence", "title", "any");
    private static final Pattern CLASS_OR_PACKAGE = Pattern.compile("[\\w$]+(\\.[\\w$]+)*(\\.\\.)?");
    private static final Pattern FORBIDDEN_API =
            Pattern.compile("[\\w$]+(\\.[\\w$]+)*(#([\\w$]+|<init>))?|[\\w$]+(\\.[\\w$]+)*\\.\\.");

    /** Default classpath resource of a project's guard configuration. */
    public static final String PROJECT_RESOURCE = "keystoneqa-guards.yml";

    /** Classpath resource with the defaults shipped in keystoneqa-guard. */
    public static final String DEFAULTS_RESOURCE = "META-INF/keystoneqa/guards-defaults.yml";

    private static final PropertyNamingStrategies.KebabCaseStrategy KEBAB =
            new PropertyNamingStrategies.KebabCaseStrategy();

    private static final ObjectMapper YAML = YAMLMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
            .enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    /**
     * Loads a project's guard configuration from the classpath, layered over keystoneqa-guard defaults.
     *
     * @param resource classpath resource, usually {@link #PROJECT_RESOURCE}; when absent only the defaults apply
     * @return merged, type-checked configuration
     * @throws IllegalStateException when a file cannot be parsed or does not match the configuration model
     */
    public static GuardConfig load(String resource) {
        return merge(resource, read(resource).orElse(null));
    }

    /**
     * Parses a guard configuration from YAML text, layered over keystoneqa-guard defaults.
     *
     * @param yaml content of a {@code keystoneqa-guards.yml}; blank means defaults only
     * @return merged, type-checked configuration
     * @throws IllegalStateException when the text cannot be parsed or does not match the configuration model
     */
    public static GuardConfig parse(String yaml) {
        return merge("inline YAML", parseTree("inline YAML", yaml));
    }

    /**
     * Tells whether a project configuration resource exists on the classpath.
     *
     * @param resource classpath resource name
     * @return {@code true} when the resource can be loaded
     */
    public static boolean exists(String resource) {
        return classLoader().getResource(resource) != null;
    }

    private static GuardConfig merge(String source, JsonNode project) {
        JsonNode defaults = read(DEFAULTS_RESOURCE)
                .orElseThrow(() -> new IllegalStateException(DEFAULTS_RESOURCE + " is missing from keystoneqa-guard"));
        ObjectNode merged = (ObjectNode) defaults.deepCopy();
        if (project != null && !project.isMissingNode() && !project.isNull()) {
            if (!project.isObject()) {
                throw new IllegalStateException("Invalid " + source + ": the root must be a mapping of guard sections");
            }
            mergeInto(merged, project);
        }
        GuardConfig config;
        try {
            config = YAML.treeToValue(merged, GuardConfig.class);
        } catch (JsonProcessingException e) {
            throw invalid(source, e);
        }
        config.validateSettings(source);
        config.validateSuppressions(source);
        return config;
    }

    /**
     * Returns every check with its configured severity, in report order.
     *
     * <p>Check ids are the YAML paths of their severity, without the {@code rules} level of the architecture section:
     * {@code features.tag-taxonomy}, {@code steps.coverage}, {@code gherkin.single-when},
     * {@code references.environment-parity}, {@code architecture.no-thread-sleep}, {@code code.naming}, ... They are
     * used by suppressions, the baseline and the guard report.
     *
     * @return check id to severity
     */
    public Map<String, Severity> checks() {
        Map<String, Severity> checks = new LinkedHashMap<>();
        addSeverities(checks, "features", features);
        addSeverities(checks, "steps", steps);
        addSeverities(checks, "gherkin", gherkin);
        addSeverities(checks, "references", references);
        addSeverities(checks, "architecture", architecture.rules());
        addSeverities(checks, "code", code);
        return checks;
    }

    /**
     * Returns the severity of one check.
     *
     * @param checkId id as listed by {@link #checks()}
     * @return configured severity
     * @throws IllegalArgumentException for an unknown check id
     */
    public Severity severity(String checkId) {
        Severity severity = checks().get(checkId);
        if (severity == null) {
            throw new IllegalArgumentException("Unknown check '" + checkId + "' (known: " + checks().keySet() + ")");
        }
        return severity;
    }

    // Every Severity component of a section record is a check; its id is section + kebab-case component name.
    private static void addSeverities(Map<String, Severity> checks, String section, Record values) {
        for (RecordComponent component : values.getClass().getRecordComponents()) {
            if (component.getType() == Severity.class) {
                try {
                    checks.put(section + "." + KEBAB.translate(component.getName()), (Severity)
                            component.getAccessor().invoke(values));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Cannot read " + component, e);
                }
            }
        }
    }

    private void validateSuppressions(String source) {
        Set<String> known = checks().keySet();
        for (int i = 0; i < suppressions.size(); i++) {
            SuppressionConfig suppression = suppressions.get(i);
            String at = "Invalid " + source + " at suppressions[" + i + "]";
            if (suppression == null) {
                throw new IllegalStateException(at + ": empty entry");
            }
            require(at, "check", suppression.check());
            require(at, "match", suppression.match());
            require(at, "reason", suppression.reason());
            require(at, "issue", suppression.issue());
            require(at, "until", suppression.until());
            if (!known.contains(suppression.check())) {
                throw new IllegalStateException(
                        at + ".check: unknown check '" + suppression.check() + "' (known: " + known + ")");
            }
            try {
                suppression.matchPattern();
            } catch (PatternSyntaxException e) {
                throw new IllegalStateException(at + ".match: invalid regex: " + e.getDescription(), e);
            }
            try {
                suppression.untilDate();
            } catch (DateTimeParseException e) {
                throw new IllegalStateException(
                        at + ".until: '" + suppression.until() + "' is not a date (yyyy-mm-dd)", e);
            }
        }
    }

    // Values whose type is right but whose content is not (regexes, ranges, placeholders), with their YAML path.
    private void validateSettings(String source) {
        String at = "Invalid " + source + " at ";
        atLeast(at + "steps.max-statements", steps.maxStatements(), 1);
        if (steps.nearDuplicateThreshold() < 0 || steps.nearDuplicateThreshold() >= 1) {
            throw new IllegalStateException(
                    at + "steps.near-duplicate-threshold: must be at least 0 and below 1 but was "
                            + steps.nearDuplicateThreshold());
        }

        List<GherkinConfig.BannedPhrase> phrases = nonNull(gherkin.bannedPhraseList());
        for (int i = 0; i < phrases.size(); i++) {
            String path = "gherkin.banned-phrase-list[" + i + "]";
            if (phrases.get(i) == null) {
                throw new IllegalStateException(at + path + ": empty entry");
            }
            require(at + path, "pattern", phrases.get(i).pattern());
            require(at + path, "reason", phrases.get(i).reason());
            regex(at + path + ".pattern", phrases.get(i).pattern());
        }
        atLeast(at + "gherkin.max-steps-limit", gherkin.maxStepsLimit(), 1);
        atLeast(at + "gherkin.scenario-outline-min-rows", gherkin.scenarioOutlineMinRows(), 1);
        atLeast(at + "gherkin.background-size-limit", gherkin.backgroundSizeLimit(), 0);
        oneOf(at + "gherkin.unique-scenario-names-scope", gherkin.uniqueScenarioNamesScope(), UNIQUE_SCOPES);
        oneOf(at + "gherkin.title-case-style", gherkin.titleCaseStyle(), TITLE_STYLES);
        require(at + "gherkin", "persona-pattern", gherkin.personaPattern());
        if (regex(at + "gherkin.persona-pattern", gherkin.personaPattern())
                        .matcher("")
                        .groupCount()
                < 1) {
            throw new IllegalStateException(at + "gherkin.persona-pattern: needs a group capturing the persona name");
        }

        require(at + "references", "service-tag-prefix", references.serviceTagPrefix());
        if (!references.serviceTagPrefix().startsWith("@")) {
            throw new IllegalStateException(at + "references.service-tag-prefix: must start with @ but was '"
                    + references.serviceTagPrefix() + "'");
        }
        String servicePath = references.servicePathPattern();
        if (servicePath != null
                && !servicePath.isBlank()
                && regex(at + "references.service-path-pattern", servicePath)
                                .matcher("")
                                .groupCount()
                        < 1) {
            throw new IllegalStateException(
                    at + "references.service-path-pattern: needs a group capturing the service folder");
        }
        placeholder(at + "references.service-url-key", references.serviceUrlKey(), "{service}");
        List<String> personaKeys = nonNull(references.personaKeys());
        for (int i = 0; i < personaKeys.size(); i++) {
            placeholder(at + "references.persona-keys[" + i + "]", personaKeys.get(i), "{persona}");
        }
        placeholder(at + "references.perf-sla-prefix", references.perfSlaPrefix(), "{simulation}");
        List<String> patterns = nonNull(references.referencePatterns());
        for (int i = 0; i < patterns.size(); i++) {
            regex(at + "references.reference-patterns[" + i + "]", patterns.get(i));
        }

        List<ReferencesConfig.TagTarget> targets = nonNull(references.tagTargetList());
        for (int i = 0; i < targets.size(); i++) {
            String path = "references.tag-target-list[" + i + "]";
            ReferencesConfig.TagTarget target = targets.get(i);
            if (target == null) {
                throw new IllegalStateException(at + path + ": empty entry");
            }
            require(at + path, "tag", target.tag());
            if (regex(at + path + ".tag", target.tag()).matcher("").groupCount() < 1) {
                throw new IllegalStateException(at + path + ".tag: needs a group capturing the name");
            }
            boolean hasClass = target.className() != null && !target.className().isBlank();
            boolean hasResource =
                    target.resource() != null && !target.resource().isBlank();
            if (hasClass == hasResource) {
                throw new IllegalStateException(at + path + ": needs exactly one of 'class-name' and 'resource'");
            }
            if (!hasClass && target.inPackage() != null) {
                throw new IllegalStateException(at + path + ".in-package: only applies to 'class-name'");
            }
        }

        List<CodeConfig.ForbiddenApi> apis = nonNull(code.forbiddenApiList());
        for (int i = 0; i < apis.size(); i++) {
            String path = "code.forbidden-api-list[" + i + "]";
            CodeConfig.ForbiddenApi api = apis.get(i);
            if (api == null) {
                throw new IllegalStateException(at + path + ": empty entry");
            }
            require(at + path, "api", api.api());
            require(at + path, "use", api.use());
            if (!FORBIDDEN_API.matcher(api.api().strip()).matches()) {
                throw new IllegalStateException(at + path + ".api: '" + api.api()
                        + "' is not pkg.Class, pkg.Class#method, pkg.Class#new or pkg..");
            }
        }
        require(at + "code", "assertion-library", code.assertionLibrary());
        classesOrPackages(at + "code.banned-assertions", code.bannedAssertions());
        classesOrPackages(at + "code.banned-assertions-in-steps", code.bannedAssertionsInSteps());
        require(at + "references", "perf-simulation-suffix", references.perfSimulationSuffix());
        require(at + "code", "issue-pattern", code.issuePattern());
        regex(at + "code.issue-pattern", code.issuePattern());
        require(at + "code", "credential-name-pattern", code.credentialNamePattern());
        regex(at + "code.credential-name-pattern", code.credentialNamePattern());
        List<String> urls = nonNull(code.allowedUrls());
        for (int i = 0; i < urls.size(); i++) {
            regex(at + "code.allowed-urls[" + i + "]", urls.get(i));
        }
    }

    private static void classesOrPackages(String path, List<String> values) {
        List<String> entries = nonNull(values);
        for (int i = 0; i < entries.size(); i++) {
            String entry = entries.get(i);
            if (entry == null || !CLASS_OR_PACKAGE.matcher(entry.strip()).matches()) {
                throw new IllegalStateException(path + "[" + i + "]: '" + entry + "' is not pkg.Class or pkg..");
            }
        }
    }

    private static <T> List<T> nonNull(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static Pattern regex(String at, String value) {
        try {
            return Pattern.compile(value == null ? "" : value);
        } catch (PatternSyntaxException e) {
            throw new IllegalStateException(at + ": invalid regex: " + e.getDescription(), e);
        }
    }

    private static void atLeast(String at, int value, int min) {
        if (value < min) {
            throw new IllegalStateException(at + ": must be at least " + min + " but was " + value);
        }
    }

    private static void oneOf(String at, String value, Set<String> allowed) {
        if (value == null || !allowed.contains(value)) {
            throw new IllegalStateException(
                    at + ": must be one of " + new TreeSet<>(allowed) + " but was '" + value + "'");
        }
    }

    private static void placeholder(String at, String value, String placeholder) {
        if (value == null || !value.contains(placeholder)) {
            throw new IllegalStateException(at + ": must contain " + placeholder + " but was '" + value + "'");
        }
    }

    private static void require(String at, String key, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(at + ": '" + key + "' is required");
        }
    }

    // Mappings merge key by key; lists and scalars from the project replace the default.
    private static void mergeInto(ObjectNode target, JsonNode overrides) {
        overrides.properties().forEach(entry -> {
            JsonNode current = target.get(entry.getKey());
            if (current instanceof ObjectNode currentObject && entry.getValue().isObject()) {
                mergeInto(currentObject, entry.getValue());
            } else {
                target.set(entry.getKey(), entry.getValue());
            }
        });
    }

    private static Optional<JsonNode> read(String resource) {
        try (InputStream in = classLoader().getResourceAsStream(resource)) {
            if (in == null) {
                return Optional.empty();
            }
            return Optional.of(parseTree(resource, new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resource, e);
        }
    }

    private static JsonNode parseTree(String source, String yaml) {
        if (yaml == null || yaml.isBlank()) {
            return null;
        }
        try {
            return YAML.readTree(yaml);
        } catch (JsonProcessingException e) {
            throw invalid(source, e);
        }
    }

    private static IllegalStateException invalid(String source, JsonProcessingException e) {
        StringBuilder message = new StringBuilder("Invalid ").append(source);
        if (e instanceof UnrecognizedPropertyException unknown) {
            message.append(" at ")
                    .append(path(unknown.getPath().subList(0, unknown.getPath().size() - 1)))
                    .append(": unknown key '")
                    .append(unknown.getPropertyName())
                    .append("' (allowed: ")
                    .append(unknown.getKnownPropertyIds())
                    .append(')');
        } else if (e instanceof JsonMappingException mapping
                && !mapping.getPath().isEmpty()) {
            message.append(" at ").append(path(mapping.getPath())).append(": ").append(e.getOriginalMessage());
        } else {
            if (e.getLocation() != null && e.getLocation().getLineNr() > 0) {
                message.append(" (line ").append(e.getLocation().getLineNr()).append(')');
            }
            message.append(": ").append(e.getOriginalMessage());
            if (e.getOriginalMessage().contains("'@'")) {
                message.append(" - YAML reserves @, quote tags: \"@api\"");
            }
        }
        return new IllegalStateException(message.toString(), e);
    }

    private static String path(List<JsonMappingException.Reference> references) {
        if (references.isEmpty()) {
            return "<root>";
        }
        return references.stream()
                .map(r -> r.getFieldName() != null ? r.getFieldName() : "[" + r.getIndex() + "]")
                .collect(Collectors.joining("."))
                .replace(".[", "[");
    }

    private static ClassLoader classLoader() {
        return Thread.currentThread().getContextClassLoader();
    }
}
