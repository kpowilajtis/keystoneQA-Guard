package eu.keystoneqa.guard.gherkin;

import eu.keystoneqa.guard.config.GherkinConfig.BannedPhrase;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Background;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Examples;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Scenario;
import eu.keystoneqa.guard.gherkin.GherkinFeature.Step;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Gherkin quality checks: features stay declarative, readable business documentation.
 *
 * <p>Each method returns one violation per problem, prefixed with its location ({@code features/x.feature:12}), for
 * the baseline and suppressions. Features in another language than English are skipped.
 */
public final class GherkinChecks {

    private static final Pattern PLACEHOLDER = Pattern.compile("<([^<>\\n]+)>");
    private static final Pattern QUOTED = Pattern.compile("\"[^\"]*\"|<[^<>]*>");
    private static final Pattern CAPITALISED = Pattern.compile("\\p{Lu}\\p{Ll}+.*");
    private static final Set<String> MINOR_WORDS = Set.of(
            "a", "an", "and", "as", "at", "but", "by", "for", "from", "in", "into", "is", "nor", "of", "on", "or",
            "per", "the", "to", "vs", "via", "with");

    private GherkinChecks() {}

    /**
     * {@code gherkin.banned-phrases}: no implementation-leak phrase in feature names, scenario names and steps.
     *
     * @param features parsed features
     * @param phrases banned phrases with their reasons
     * @return one violation per name or step and phrase
     */
    public static List<String> bannedPhrases(List<GherkinFeature> features, List<BannedPhrase> phrases) {
        List<Pattern> patterns =
                phrases.stream().map(p -> Pattern.compile(p.pattern())).toList();
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            List<Located> texts = new ArrayList<>();
            texts.add(new Located(feature.line(), "Feature '" + feature.name() + "'", feature.name()));
            feature.backgrounds().forEach(b -> b.steps().forEach(s -> texts.add(step(s))));
            for (Scenario scenario : feature.scenarios()) {
                texts.add(new Located(scenario.line(), "Scenario '" + scenario.name() + "'", scenario.name()));
                scenario.steps().forEach(s -> texts.add(step(s)));
            }
            for (Located text : texts) {
                for (int i = 0; i < patterns.size(); i++) {
                    Matcher matcher = patterns.get(i).matcher(text.text());
                    if (matcher.find()) {
                        violations.add("%s %s: '%s' - %s"
                                .formatted(
                                        feature.at(text.line()),
                                        text.what(),
                                        matcher.group(),
                                        phrases.get(i).reason()));
                    }
                }
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.single-when}: one behaviour per scenario, so at most one block of {@code When} steps.
     *
     * @param features parsed features
     * @return one violation per scenario with several {@code When} blocks
     */
    public static List<String> singleWhen(List<GherkinFeature> features) {
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            for (Scenario scenario : feature.scenarios()) {
                int whenBlocks = 0;
                String previous = "Given";
                for (Step step : scenario.steps()) {
                    String keyword = effectiveKeyword(step, previous);
                    if (keyword.equals("When") && !previous.equals("When")) {
                        whenBlocks++;
                    }
                    previous = keyword;
                }
                if (whenBlocks > 1) {
                    violations.add(feature.at(scenario.line()) + " Scenario '" + scenario.name()
                            + "': more than one When block - one behaviour per scenario, split it");
                }
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.max-steps}: short scenarios, background steps included.
     *
     * @param features parsed features
     * @param limit maximum number of steps
     * @return one violation per longer scenario
     */
    public static List<String> maxSteps(List<GherkinFeature> features, int limit) {
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            for (Scenario scenario : feature.scenarios()) {
                if (scenario.background().size() + scenario.steps().size() > limit) {
                    violations.add(feature.at(scenario.line()) + " Scenario '" + scenario.name() + "': more than "
                            + limit + " steps (background included) - move set-up into fewer, higher-level steps");
                }
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.unique-scenario-names}: a scenario name identifies the scenario in reports and history.
     *
     * @param features parsed features
     * @param scope {@code feature}: unique within each feature; {@code project}: unique across all features
     * @return one violation per repeated name, pointing at the first occurrence
     */
    public static List<String> uniqueScenarioNames(List<GherkinFeature> features, String scope) {
        List<String> violations = new ArrayList<>();
        Map<String, String> seen = new LinkedHashMap<>();
        for (GherkinFeature feature : english(features)) {
            if (!"project".equals(scope)) {
                seen.clear();
            }
            for (Scenario scenario : feature.scenarios()) {
                String key = scenario.name().strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
                String location = feature.at(scenario.line());
                String first = seen.putIfAbsent(key, location);
                if (first != null) {
                    violations.add(
                            location + " Scenario '" + scenario.name() + "': same name as the scenario at " + first);
                }
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.scenario-outline-rows}: an outline earns its table: enough rows, every column used, every
     * placeholder defined.
     *
     * @param features parsed features
     * @param minRows minimum number of example rows over all examples blocks
     * @return one violation per problem
     */
    public static List<String> scenarioOutlineRows(List<GherkinFeature> features, int minRows) {
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            for (Scenario scenario : feature.scenarios()) {
                if (!scenario.outline()) {
                    continue;
                }
                String at = feature.at(scenario.line()) + " Scenario Outline '" + scenario.name() + "'";
                int rows = scenario.examples().stream()
                        .mapToInt(e -> e.rows().size())
                        .sum();
                if (rows < minRows) {
                    violations.add(at + ": fewer than " + minRows
                            + " example rows - write a plain Scenario or add the missing cases");
                }
                Set<String> placeholders = placeholders(scenario);
                Set<String> columns = new LinkedHashSet<>();
                for (Examples examples : scenario.examples()) {
                    for (String column : examples.header()) {
                        columns.add(column);
                        if (!placeholders.contains(column)) {
                            violations.add(feature.at(examples.line()) + " Examples of '" + scenario.name()
                                    + "': column '" + column + "' is not used by the outline");
                        }
                    }
                }
                for (String placeholder : placeholders) {
                    if (!columns.contains(placeholder)) {
                        violations.add(at + ": <" + placeholder + "> has no Examples column");
                    }
                }
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.no-empty-feature}: a feature explains why it exists and specifies something.
     *
     * @param features parsed features
     * @return one violation per missing feature line, description, scenario or step
     */
    public static List<String> noEmptyFeature(List<GherkinFeature> features) {
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            if (feature.line() == 0) {
                violations.add(feature.source() + ": no Feature line");
                continue;
            }
            String at = feature.at(feature.line()) + " Feature '" + feature.name() + "'";
            if (feature.description().isBlank()) {
                violations.add(at + ": no description - say who needs it and why (As a ..., I want ..., so that ...)");
            }
            if (feature.scenarios().isEmpty()) {
                violations.add(at + ": no scenarios");
            }
            for (Scenario scenario : feature.scenarios()) {
                if (scenario.steps().isEmpty()) {
                    violations.add(feature.at(scenario.line()) + " Scenario '" + scenario.name() + "': no steps");
                }
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.title-case}: feature and scenario names follow one capitalisation style and are titles, not
     * sentences ending with a period.
     *
     * @param features parsed features
     * @param style {@code sentence}, {@code title} or {@code any}
     * @param exceptions capitalised words allowed anywhere in a sentence-case name
     * @return one violation per name
     */
    public static List<String> titleCase(List<GherkinFeature> features, String style, List<String> exceptions) {
        Set<String> allowed = Set.copyOf(exceptions);
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            if (feature.line() > 0) {
                titleProblem(feature.name(), style, allowed)
                        .ifPresent(p ->
                                violations.add(feature.at(feature.line()) + " Feature '" + feature.name() + "': " + p));
            }
            for (Scenario scenario : feature.scenarios()) {
                titleProblem(scenario.name(), style, allowed)
                        .ifPresent(p -> violations.add(
                                feature.at(scenario.line()) + " Scenario '" + scenario.name() + "': " + p));
            }
        }
        return violations;
    }

    /**
     * {@code gherkin.background-size}: a background sets up shared context: few steps, all {@code Given}.
     *
     * @param features parsed features
     * @param limit maximum number of steps of a background
     * @return one violation per long background and per background step that is not a {@code Given}
     */
    public static List<String> backgroundSize(List<GherkinFeature> features, int limit) {
        List<String> violations = new ArrayList<>();
        for (GherkinFeature feature : english(features)) {
            for (Background background : feature.backgrounds()) {
                if (background.steps().size() > limit) {
                    violations.add(feature.at(background.line()) + " Background: more than " + limit
                            + " steps - every scenario pays for them; move specifics into the scenarios");
                }
                String previous = "Given";
                for (Step step : background.steps()) {
                    previous = effectiveKeyword(step, previous);
                    if (!previous.equals("Given")) {
                        violations.add(feature.at(step.line()) + " Background step \"" + step.keyword() + " "
                                + step.text() + "\": not a Given - a background only sets up context");
                    }
                }
            }
        }
        return violations;
    }

    /**
     * Resolves {@code And}, {@code But} and {@code *} to the keyword they continue.
     *
     * @param step step to resolve
     * @param previous effective keyword of the previous step ({@code Given} for the first step)
     * @return {@code Given}, {@code When} or {@code Then}
     */
    public static String effectiveKeyword(Step step, String previous) {
        return switch (step.keyword()) {
            case "Given", "When", "Then" -> step.keyword();
            default -> previous;
        };
    }

    /**
     * Expands the steps of a scenario for each example row: placeholders replaced by the row's values.
     *
     * @param scenario scenario or outline
     * @return the step texts of every executable scenario (the steps themselves for a plain scenario), background
     *     included
     */
    public static List<Located> expandedSteps(Scenario scenario) {
        List<Located> expanded = new ArrayList<>();
        scenario.background().forEach(s -> expanded.add(step(s)));
        if (!scenario.outline()) {
            scenario.steps().forEach(s -> expanded.add(step(s)));
            return expanded;
        }
        for (Examples examples : scenario.examples()) {
            for (List<String> row : examples.rows()) {
                for (Step step : scenario.steps()) {
                    String text = step.fullText();
                    for (int c = 0; c < examples.header().size() && c < row.size(); c++) {
                        text = text.replace("<" + examples.header().get(c) + ">", row.get(c));
                    }
                    expanded.add(new Located(step.line(), "step", text));
                }
            }
        }
        return expanded;
    }

    /**
     * A text with the line it comes from.
     *
     * @param line line in the feature file
     * @param what what the text is, for example {@code step "When ..."}
     * @param text the text
     */
    public record Located(int line, String what, String text) {}

    private static Located step(Step step) {
        return new Located(step.line(), "step \"" + step.keyword() + " " + step.text() + "\"", step.fullText());
    }

    private static List<GherkinFeature> english(List<GherkinFeature> features) {
        return features.stream().filter(GherkinFeature::english).toList();
    }

    private static Set<String> placeholders(Scenario scenario) {
        Set<String> placeholders = new LinkedHashSet<>();
        Matcher name = PLACEHOLDER.matcher(scenario.name());
        while (name.find()) {
            placeholders.add(name.group(1));
        }
        for (Step step : scenario.steps()) {
            Matcher matcher = PLACEHOLDER.matcher(step.fullText());
            while (matcher.find()) {
                placeholders.add(matcher.group(1));
            }
        }
        return placeholders;
    }

    private static Optional<String> titleProblem(String name, String style, Set<String> exceptions) {
        String title = name.strip();
        if (title.isEmpty()) {
            return Optional.of("no name");
        }
        if (title.endsWith(".") && !title.endsWith("...")) {
            return Optional.of("ends with a period - names are titles, not sentences");
        }
        if ("any".equals(style)) {
            return Optional.empty();
        }
        boolean first = true;
        boolean afterBreak = false;
        for (String raw : QUOTED.matcher(title).replaceAll(" ").strip().split("\\s+")) {
            String word = raw.replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$", "");
            boolean breakNext = raw.endsWith(":") || raw.equals("-");
            if (word.isEmpty()) {
                afterBreak = afterBreak || breakNext;
                continue;
            }
            boolean letter = Character.isLetter(word.codePointAt(0));
            boolean lower = letter && Character.isLowerCase(word.codePointAt(0));
            if (first) {
                if (lower && !exceptions.contains(word)) {
                    return Optional.of("must start with a capital letter");
                }
            } else if (letter && !afterBreak && !exceptions.contains(word)) {
                if ("sentence".equals(style) && CAPITALISED.matcher(word).matches()) {
                    return Optional.of("'" + word + "' is capitalised - use sentence case, or list the word in"
                            + " gherkin.title-case-exceptions");
                }
                if ("title".equals(style) && lower && !MINOR_WORDS.contains(word)) {
                    return Optional.of("'" + word + "' is not capitalised - use title case");
                }
            }
            first = false;
            afterBreak = breakNext;
        }
        return Optional.empty();
    }
}
