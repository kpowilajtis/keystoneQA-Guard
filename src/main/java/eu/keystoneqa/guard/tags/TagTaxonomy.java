package eu.keystoneqa.guard.tags;

import eu.keystoneqa.guard.config.TagGroupConfig;
import eu.keystoneqa.guard.config.TagsConfig;
import eu.keystoneqa.guard.tags.GherkinTags.ParsedFeature;
import eu.keystoneqa.guard.tags.GherkinTags.ParsedScenario;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Validates and applies the Gherkin tag taxonomy defined in the {@code tags} section of {@code keystoneqa-guards.yml}.
 *
 * <p>The taxonomy model is group based. Each group declares allowed literal tags and/or a regex pattern, where those
 * tags may be placed ({@code feature}, {@code scenario} or {@code any}), minimum and maximum counts, and optional
 * {@code required-if} and {@code allowed-if} condition tags. Scenario validation counts effective tags, which are the feature tags plus
 * {@code Rule}, {@code Scenario}, {@code Scenario Outline} and {@code Examples} tags collected by
 * {@link eu.keystoneqa.guard.tags.GherkinTags}; each {@code Examples} block is a separate executable scenario.
 *
 * <p>This engine is exercised by surefire tests during {@code mvn test} and does not need application access. When it
 * fails, first fix the reported feature tag or taxonomy group. Configuration validation is intentionally strict:
 * misspelled keys and wrong types are rejected when the YAML is read
 * ({@link eu.keystoneqa.guard.config.GuardConfig}); duplicate tags, invalid regexes, impossible cardinalities and
 * ineffective {@code required-if} entries are rejected here, before feature files are checked.
 */
public final class TagTaxonomy {

    /**
     * Defines where a tag group may appear and where the group's cardinality is counted.
     */
    public enum Placement {
        /** Tags are allowed only on the {@code Feature:} line and counted once per feature. */
        FEATURE,
        /** Tags are allowed on rule, scenario, outline or examples lines and counted per executable scenario. */
        SCENARIO,
        /** Tags are allowed on any supported level and counted per executable scenario using effective tags. */
        ANY
    }

    /**
     * One configured group of tags with placement and cardinality rules.
     *
     * @param name group key under {@code tags.groups}
     * @param description human-readable purpose shown in violation messages
     * @param tags literal allowed tags for the group
     * @param pattern optional regex that allowed parameterised tags must match
     * @param placement level where tags may be placed and counted
     * @param min minimum number of matching tags required when the group is active
     * @param max maximum number of matching tags allowed, or {@link eu.keystoneqa.guard.tags.TagTaxonomy#UNBOUNDED}
     * @param requiredIf when not empty, {@code min} is enforced only if the feature or scenario carries one of these
     *     tags, for example endpoint tags are required only for {@code @api}; {@code max} is always enforced
     * @param allowedIf when not empty, tags of the group are allowed only if the feature or scenario carries one of
     *     these tags, for example page tags only with {@code @ui}
     */
    public record TagGroup(
            String name,
            String description,
            Set<String> tags,
            Pattern pattern,
            Placement placement,
            int min,
            int max,
            Set<String> requiredIf,
            Set<String> allowedIf) {

        /**
         * Tests whether this group owns a tag by literal declaration or by regex pattern.
         *
         * @param tag tag including its leading {@code @}
         * @return {@code true} when the tag belongs to this group
         */
        public boolean contains(String tag) {
            return tags.contains(tag)
                    || (pattern != null && pattern.matcher(tag).matches());
        }

        /**
         * Computes the active minimum for a feature or executable scenario.
         *
         * @param context effective tags used to evaluate {@code required-if}
         * @return configured {@code min}, or zero when this conditional group is not triggered
         */
        int minFor(Set<String> context) {
            return requiredIf.isEmpty() || requiredIf.stream().anyMatch(context::contains) ? min : 0;
        }

        /**
         * Formats the allowed literals and pattern for a violation message.
         *
         * @return comma-separated allowed tags and/or regex pattern
         */
        String allowed() {
            List<String> parts = new ArrayList<>(tags);
            if (pattern != null) {
                parts.add("/" + pattern.pattern() + "/");
            }
            return String.join(", ", parts);
        }

        /**
         * Formats the cardinality expected for the current context.
         *
         * @param effectiveMin minimum after applying {@code required-if}
         * @return human-readable expected count for violation messages
         */
        String expectedCount(int effectiveMin) {
            String count;
            if (effectiveMin == max) {
                count = "exactly " + max;
            } else if (max == UNBOUNDED) {
                count = "at least " + effectiveMin;
            } else {
                count = effectiveMin == 0 ? "at most " + max : "between " + effectiveMin + " and " + max;
            }
            return effectiveMin > 0 && !requiredIf.isEmpty() ? count + " (because of " + requiredIf + ")" : count;
        }
    }

    static final int UNBOUNDED = Integer.MAX_VALUE;

    private static final Pattern TAG = Pattern.compile("@\\S+");

    private final List<TagGroup> groups;
    private final boolean failOnUnknownTags;

    private TagTaxonomy(List<TagGroup> groups, boolean failOnUnknownTags) {
        this.groups = List.copyOf(groups);
        this.failOnUnknownTags = failOnUnknownTags;
    }

    /**
     * Builds and sanity-checks the taxonomy from the {@code tags} section of the guard configuration.
     *
     * @param config {@code tags} section, usually {@code GuardConfig.load(...).tags()}
     * @return validated taxonomy
     * @throws IllegalStateException when groups, tags, regexes, cardinalities or conditions are invalid
     */
    public static TagTaxonomy from(TagsConfig config) {
        if (config == null || config.groups() == null || config.groups().isEmpty()) {
            throw invalid("'tags.groups' must declare at least one group");
        }

        String unknown =
                Objects.requireNonNullElse(config.unknownTags(), "fail").strip();
        if (!unknown.equals("fail") && !unknown.equals("ignore")) {
            throw invalid("'tags.unknown-tags' must be 'fail' or 'ignore' but was '" + unknown + "'");
        }

        List<TagGroup> groups = new ArrayList<>();
        config.groups().forEach((name, group) -> groups.add(group(name, group)));
        checkGroupsDoNotOverlap(groups);
        checkConditionsUseKnownTags(groups);
        return new TagTaxonomy(groups, unknown.equals("fail"));
    }

    // required-if and allowed-if are meaningful only when their tags are known to a configured group.
    private static void checkConditionsUseKnownTags(List<TagGroup> groups) {
        for (TagGroup group : groups) {
            for (String tag : group.requiredIf()) {
                if (groups.stream().noneMatch(g -> g.contains(tag))) {
                    throw invalid("group '" + group.name() + "': required-if tag " + tag + " belongs to no group");
                }
                if (!group.allowedIf().isEmpty() && !group.allowedIf().contains(tag)) {
                    throw invalid("group '" + group.name() + "': required-if tag " + tag
                            + " is not in allowed-if, so the group could never be satisfied");
                }
            }
            for (String tag : group.allowedIf()) {
                if (group.contains(tag)) {
                    throw invalid(
                            "group '" + group.name() + "': allowed-if tag " + tag + " belongs to the group itself");
                }
                if (groups.stream().noneMatch(g -> g.contains(tag))) {
                    throw invalid("group '" + group.name() + "': allowed-if tag " + tag + " belongs to no group");
                }
            }
        }
    }

    /**
     * Returns groups in the order declared under {@code tags.groups}.
     *
     * @return immutable ordered tag groups
     */
    public List<TagGroup> groups() {
        return groups;
    }

    /**
     * Validates a parsed feature against all configured placement and cardinality rules.
     *
     * @param feature parsed feature tags and executable scenarios
     * @return human-readable violations; an empty list means the feature complies
     */
    public List<String> validate(ParsedFeature feature) {
        List<String> violations = new ArrayList<>();

        for (String tag : feature.featureTags()) {
            Optional<TagGroup> group = groupOf(tag);
            if (group.isEmpty()) {
                reportUnknown(violations, feature.location(), "Feature", tag);
            } else if (group.get().placement() == Placement.SCENARIO) {
                violations.add("%s Feature: tag %s (%s) must be placed on scenarios, not on the Feature line"
                        .formatted(feature.location(), tag, group.get().name()));
            }
        }
        for (TagGroup group : groups) {
            if (group.placement() == Placement.FEATURE) {
                checkCount(
                        violations, feature.location(), "Feature", group, feature.featureTags(), feature.featureTags());
                checkAllowed(
                        violations, feature.location(), "Feature", group, feature.featureTags(), feature.featureTags());
            }
        }

        for (ParsedScenario scenario : feature.scenarios()) {
            String where = "Scenario '" + scenario.name() + "'";
            for (String tag : scenario.ownTags()) {
                Optional<TagGroup> group = groupOf(tag);
                if (group.isEmpty()) {
                    reportUnknown(violations, scenario.location(), where, tag);
                } else if (group.get().placement() == Placement.FEATURE) {
                    violations.add("%s %s: tag %s (%s) must be placed on the Feature line"
                            .formatted(
                                    scenario.location(), where, tag, group.get().name()));
                }
            }
            Set<String> context = scenario.effectiveTags();
            for (TagGroup group : groups) {
                switch (group.placement()) {
                    case SCENARIO -> {
                        checkCount(violations, scenario.location(), where, group, scenario.ownTags(), context);
                        checkAllowed(violations, scenario.location(), where, group, scenario.ownTags(), context);
                    }
                    case ANY -> {
                        checkCount(violations, scenario.location(), where, group, context, context);
                        checkAllowed(violations, scenario.location(), where, group, context, context);
                    }
                    case FEATURE -> {
                        // checked once per feature above
                    }
                }
            }
        }
        return violations;
    }

    private Optional<TagGroup> groupOf(String tag) {
        return groups.stream().filter(g -> g.contains(tag)).findFirst();
    }

    // Unknown tags can be ignored temporarily for migrations, but the default is to fail the self-test.
    private void reportUnknown(List<String> violations, String location, String where, String tag) {
        if (failOnUnknownTags) {
            violations.add("%s %s: unknown tag %s - use a tag of tags.groups in keystoneqa-guards.yml or add it there"
                    .formatted(location, where, tag));
        }
    }

    // Count checks receive both the tags to count and the broader context used to activate required-if rules.
    private static void checkCount(
            List<String> violations,
            String location,
            String where,
            TagGroup group,
            Set<String> tags,
            Set<String> context) {
        List<String> found = tags.stream().filter(group::contains).toList();
        int min = group.minFor(context);
        if (found.size() < min || found.size() > group.max()) {
            violations.add("%s %s: group '%s' (%s) requires %s tag(s) of [%s], found %d %s"
                    .formatted(
                            location,
                            where,
                            group.name(),
                            group.description(),
                            group.expectedCount(min),
                            group.allowed(),
                            found.size(),
                            found));
        }
    }

    // allowed-if: a tag of the group needs one of the condition tags in its context.
    private static void checkAllowed(
            List<String> violations,
            String location,
            String where,
            TagGroup group,
            Set<String> tags,
            Set<String> context) {
        if (group.allowedIf().isEmpty() || group.allowedIf().stream().anyMatch(context::contains)) {
            return;
        }
        tags.stream()
                .filter(group::contains)
                .forEach(tag -> violations.add("%s %s: tag %s (%s) is only allowed together with one of %s"
                        .formatted(location, where, tag, group.name(), group.allowedIf())));
    }

    // Converts one tags.groups.<name> entry into an immutable TagGroup and validates local invariants.
    private static TagGroup group(String name, TagGroupConfig config) {
        if (config == null) {
            throw invalid("group '" + name + "' is empty; it needs 'tags' and/or 'pattern'");
        }
        Set<String> tags = new LinkedHashSet<>(strip(config.tags()));
        for (String tag : tags) {
            if (!TAG.matcher(tag).matches()) {
                throw invalid("group '" + name + "': '" + tag + "' is not a valid tag (must start with @, no spaces)");
            }
        }

        Pattern pattern = null;
        String regex = Objects.requireNonNullElse(config.pattern(), "").strip();
        if (!regex.isEmpty()) {
            try {
                pattern = Pattern.compile(regex);
            } catch (PatternSyntaxException e) {
                throw invalid("group '" + name + "': invalid pattern '" + regex + "': " + e.getDescription());
            }
        }
        if (tags.isEmpty() && pattern == null) {
            throw invalid("group '" + name + "' needs 'tags' and/or 'pattern'");
        }

        String appliesTo = Objects.requireNonNullElse(config.appliesTo(), "any").strip();
        Placement placement = Arrays.stream(Placement.values())
                .filter(p -> p.name().equalsIgnoreCase(appliesTo))
                .findFirst()
                .orElseThrow(() -> invalid("group '" + name + "': applies-to must be feature, scenario or any but was '"
                        + appliesTo + "'"));

        int min = Objects.requireNonNullElse(config.min(), 0);
        int max = Objects.requireNonNullElse(config.max(), UNBOUNDED);
        if (min < 0 || max < min) {
            throw invalid("group '" + name + "': requires 0 <= min <= max (min=" + min + ", max=" + max + ")");
        }
        String description =
                Objects.requireNonNullElse(config.description(), name).strip();
        Set<String> requiredIf = new LinkedHashSet<>(strip(config.requiredIf()));
        if (!requiredIf.isEmpty() && min == 0) {
            throw invalid("group '" + name + "': required-if has no effect without min > 0");
        }
        return new TagGroup(
                name,
                description,
                Collections.unmodifiableSet(tags),
                pattern,
                placement,
                min,
                max,
                Collections.unmodifiableSet(requiredIf),
                Collections.unmodifiableSet(new LinkedHashSet<>(strip(config.allowedIf()))));
    }

    // Literal tag overlaps are rejected even when the overlap happens through another group's regex pattern.
    private static void checkGroupsDoNotOverlap(List<TagGroup> groups) {
        Map<String, String> owner = new LinkedHashMap<>();
        for (TagGroup group : groups) {
            for (String tag : group.tags()) {
                String previous = owner.putIfAbsent(tag, group.name());
                if (previous != null) {
                    throw invalid("tag " + tag + " is declared in both '" + previous + "' and '" + group.name() + "'");
                }
                for (TagGroup other : groups) {
                    if (other != group
                            && other.pattern() != null
                            && other.pattern().matcher(tag).matches()) {
                        throw invalid("tag " + tag + " of '" + group.name() + "' also matches the pattern of '"
                                + other.name() + "'");
                    }
                }
            }
        }
    }

    private static List<String> strip(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private static IllegalStateException invalid(String message) {
        return new IllegalStateException("Invalid tags section of keystoneqa-guards.yml: " + message);
    }
}
