package eu.keystoneqa.guard.tags;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads enough Gherkin structure to validate tag placement and effective tags for each executable scenario.
 *
 * <p>These helpers support surefire self-tests run by {@code mvn test}; they do not need environment access because
 * they read feature files as text. If a self-test fails through this parser, either fix the tag placement in the
 * reported feature file or extend this reader only when valid Gherkin syntax is not represented correctly.
 *
 * <p>The model mirrors the taxonomy rules: feature tags are inherited, {@code Rule}, {@code Scenario},
 * {@code Scenario Outline} and {@code Examples} tags are scenario-level tags, and every {@code Examples} block is a
 * separate executable scenario. Effective tags are the union of feature tags and the executable scenario's own tags.
 * Cucumber remains the authoritative parser; {@link eu.keystoneqa.guard.steps.StepDefinitionCoverage} proves the files
 * still parse.
 */
public final class GherkinTags {

    /**
     * Tags and executable scenarios extracted from one feature file.
     *
     * @param location location of the {@code Feature:} line, or the source name when no feature line was found
     * @param featureTags tags placed directly above the {@code Feature:} line
     * @param scenarios executable scenarios found in the feature, including one entry per examples block
     */
    public record ParsedFeature(String location, Set<String> featureTags, List<ParsedScenario> scenarios) {}

    /**
     * One executable scenario: a {@code Scenario}, or one {@code Examples} block of a {@code Scenario Outline}.
     *
     * @param location line where the scenario or examples block starts
     * @param name scenario title, with the examples heading appended for scenario outlines
     * @param inheritedTags tags placed on the {@code Feature:} line
     * @param ownTags tags placed below the feature line, including {@code Rule}, scenario and examples tags
     */
    public record ParsedScenario(String location, String name, Set<String> inheritedTags, Set<String> ownTags) {

        /**
         * Returns tags that apply to this executable scenario after feature-level inheritance.
         *
         * @return feature tags followed by rule, scenario and examples tags with duplicates removed
         */
        public Set<String> effectiveTags() {
            Set<String> all = new LinkedHashSet<>(inheritedTags);
            all.addAll(ownTags);
            return all;
        }
    }

    /**
     * Scenario outline state kept until each following {@code Examples:} block becomes an executable scenario.
     *
     * @param location line where the outline starts
     * @param name outline title
     * @param tags tags inherited by all examples blocks of this outline, including surrounding rule tags
     */
    private record Outline(String location, String name, Set<String> tags) {}

    private GherkinTags() {}

    /**
     * Reads and parses one feature file.
     *
     * @param file path to the feature file on disk
     * @param displayName source name to include in reported locations
     * @return parsed tags and executable scenarios
     * @throws UncheckedIOException when the file cannot be read
     * @throws IllegalStateException when an {@code Examples:} block appears without a preceding scenario outline
     */
    public static ParsedFeature read(Path file, String displayName) {
        try {
            return parse(displayName, Files.readAllLines(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Parses Gherkin lines into feature tags and executable scenario tags.
     *
     * <p>The reader is intentionally line based: pending tag lines are attached to the next structural keyword, and
     * each {@code Examples:} block of a scenario outline becomes its own
     * {@link eu.keystoneqa.guard.tags.GherkinTags.ParsedScenario}.
     *
     * @param source source name used in locations
     * @param lines feature file lines in order
     * @return parsed tags and executable scenarios
     * @throws IllegalStateException when an {@code Examples:} block appears without a preceding scenario outline
     */
    public static ParsedFeature parse(String source, List<String> lines) {
        List<ParsedScenario> scenarios = new ArrayList<>();
        Set<String> pending = new LinkedHashSet<>();
        Set<String> featureTags = Set.of();
        String featureLocation = source;
        Set<String> ruleTags = Set.of();
        Outline outline = null;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            String location = source + ":" + (i + 1);
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("@")) {
                pending.addAll(tagsOf(line));
                continue;
            }
            if (line.startsWith("Feature:")) {
                featureTags = Set.copyOf(pending);
                featureLocation = location;
            } else if (line.startsWith("Rule:")) {
                ruleTags = Set.copyOf(pending);
                outline = null;
            } else if (line.startsWith("Scenario Outline:") || line.startsWith("Scenario Template:")) {
                outline = new Outline(location, titleOf(line), union(ruleTags, pending));
            } else if (line.startsWith("Scenario:") || line.startsWith("Example:")) {
                scenarios.add(new ParsedScenario(location, titleOf(line), featureTags, union(ruleTags, pending)));
                outline = null;
            } else if (line.startsWith("Examples:") || line.startsWith("Scenarios:")) {
                if (outline == null) {
                    throw new IllegalStateException("Examples without a Scenario Outline at " + location);
                }
                String name = outline.name() + " [" + line + "]";
                scenarios.add(new ParsedScenario(location, name, featureTags, union(outline.tags(), pending)));
            } else if (!line.startsWith("Background:")) {
                continue;
            }
            pending.clear();
        }
        return new ParsedFeature(featureLocation, featureTags, List.copyOf(scenarios));
    }

    // A tag line may end with a Gherkin comment; the comment is not part of the tag expression.
    private static Set<String> tagsOf(String line) {
        int comment = line.indexOf(" #");
        String tags = comment >= 0 ? line.substring(0, comment) : line;
        return new LinkedHashSet<>(Arrays.asList(tags.strip().split("\\s+")));
    }

    private static String titleOf(String line) {
        return line.substring(line.indexOf(':') + 1).strip();
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> all = new LinkedHashSet<>(a);
        all.addAll(b);
        return Set.copyOf(all);
    }
}
