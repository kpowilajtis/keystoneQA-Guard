package eu.keystoneqa.guard.gherkin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The structure of one feature file as far as the Gherkin quality and cross-reference checks need it: names, tags,
 * descriptions, backgrounds, scenarios, steps with their arguments, and examples tables.
 *
 * <p>The reader is line based and understands the English Gherkin keywords. Files declaring another language
 * ({@code # language: de}) are read as {@linkplain #english() not English} and skipped by the checks. Cucumber
 * remains the authoritative parser: {@code steps.coverage} proves the files still parse.
 *
 * @param source location prefix of the file, for example {@code features/login/sign-in.feature}
 * @param relativePath path below the features directory with {@code /} separators, for example
 *     {@code login/sign-in.feature}
 * @param english {@code false} when the file declares a language other than English
 * @param line line of the {@code Feature:} keyword, {@code 0} when there is none
 * @param name feature name, empty when there is no {@code Feature:} line
 * @param tags tags of the feature
 * @param description free text below the feature line, lines joined by a new line
 * @param backgrounds the feature background and the backgrounds of its rules, in file order
 * @param scenarios scenarios and scenario outlines, in file order
 */
public record GherkinFeature(
        String source,
        String relativePath,
        boolean english,
        int line,
        String name,
        List<String> tags,
        String description,
        List<Background> backgrounds,
        List<Scenario> scenarios) {

    /**
     * One step.
     *
     * @param line line of the step
     * @param keyword {@code Given}, {@code When}, {@code Then}, {@code And}, {@code But} or {@code *}
     * @param text step text after the keyword
     * @param table data table rows, empty when the step has none
     * @param docString doc string content, {@code null} when the step has none
     */
    public record Step(int line, String keyword, String text, List<List<String>> table, String docString) {

        /**
         * Returns everything an example placeholder or a reference can appear in: text, table cells and doc string.
         *
         * @return text, table cells and doc string separated by new lines
         */
        public String fullText() {
            StringBuilder all = new StringBuilder(text);
            table.forEach(row -> all.append('\n').append(String.join(" | ", row)));
            if (docString != null) {
                all.append('\n').append(docString);
            }
            return all.toString();
        }
    }

    /**
     * A background, of the feature or of a rule.
     *
     * @param line line of the {@code Background:} keyword
     * @param steps steps of the background
     */
    public record Background(int line, List<Step> steps) {}

    /**
     * One examples block of a scenario outline.
     *
     * @param line line of the {@code Examples:} keyword
     * @param name name of the block, may be empty
     * @param tags tags of the block
     * @param header column names, empty when the block has no table
     * @param rows data rows below the header
     */
    public record Examples(int line, String name, List<String> tags, List<String> header, List<List<String>> rows) {}

    /**
     * A scenario or scenario outline.
     *
     * @param line line of the scenario keyword
     * @param keyword {@code Scenario}, {@code Example}, {@code Scenario Outline} or {@code Scenario Template}
     * @param name scenario name
     * @param tags tags of the scenario and of its rule
     * @param background steps of the feature and rule backgrounds that run before this scenario
     * @param steps steps of the scenario
     * @param examples examples blocks; a scenario with examples is an outline
     */
    public record Scenario(
            int line,
            String keyword,
            String name,
            List<String> tags,
            List<Step> background,
            List<Step> steps,
            List<Examples> examples) {

        /**
         * Tells whether this scenario is a template expanded by examples.
         *
         * @return {@code true} for {@code Scenario Outline}, {@code Scenario Template} and scenarios with examples
         */
        public boolean outline() {
            return keyword.equals("Scenario Outline") || keyword.equals("Scenario Template") || !examples.isEmpty();
        }
    }

    private static final Pattern LANGUAGE = Pattern.compile("#\\s*language\\s*:\\s*(\\S+)");
    private static final List<String> STEP_KEYWORDS = List.of("Given ", "When ", "Then ", "And ", "But ", "* ");
    private static final List<String> SCENARIO_KEYWORDS =
            List.of("Scenario Outline:", "Scenario Template:", "Scenario:", "Example:");

    /**
     * Returns a location in this feature file.
     *
     * @param line line number
     * @return {@code <source>:<line>}, for example {@code features/login/sign-in.feature:12}
     */
    public String at(int line) {
        return source + ":" + line;
    }

    /**
     * Reads and parses one feature file.
     *
     * @param featuresDir directory the feature files are searched in; its name prefixes the locations
     * @param file feature file below {@code featuresDir}
     * @return the parsed feature
     * @throws UncheckedIOException when the file cannot be read
     */
    public static GherkinFeature read(Path featuresDir, Path file) {
        String relative = featuresDir.relativize(file).toString().replace('\\', '/');
        try {
            return parse(
                    featuresDir.getFileName() + "/" + relative,
                    relative,
                    Files.readAllLines(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file.toAbsolutePath(), e);
        }
    }

    /**
     * Parses the lines of one feature file.
     *
     * @param source location prefix, for example {@code features/login/sign-in.feature}
     * @param relativePath path below the features directory, for example {@code login/sign-in.feature}
     * @param lines lines of the file
     * @return the parsed feature
     */
    public static GherkinFeature parse(String source, String relativePath, List<String> lines) {
        Parser parser = new Parser();
        for (int i = 0; i < lines.size(); i++) {
            parser.line(i + 1, lines.get(i));
        }
        return new GherkinFeature(
                source,
                relativePath,
                parser.english,
                parser.featureLine,
                parser.featureName,
                parser.featureTags,
                String.join("\n", parser.description).strip(),
                parser.backgrounds.stream().map(BackgroundBuilder::build).toList(),
                parser.scenarios.stream().map(ScenarioBuilder::build).toList());
    }

    /** Mutable state of one parse; the records are built at the end. */
    private static final class Parser {

        private boolean english = true;
        private int featureLine;
        private String featureName = "";
        private List<String> featureTags = List.of();
        private boolean inFeatureDescription;
        private final List<String> description = new ArrayList<>();
        private final List<String> pendingTags = new ArrayList<>();
        private boolean inRule;
        private List<String> ruleTags = List.of();
        private BackgroundBuilder featureBackground;
        private BackgroundBuilder ruleBackground;
        private final List<BackgroundBuilder> backgrounds = new ArrayList<>();
        private final List<ScenarioBuilder> scenarios = new ArrayList<>();
        private List<StepBuilder> steps;
        private ScenarioBuilder scenario;
        private ExamplesBuilder examples;
        private String docStringFence;
        private StringBuilder docString;

        private void line(int number, String raw) {
            String line = raw.strip();
            if (docString != null) {
                if (line.startsWith(docStringFence)) {
                    lastStep().docString = docString.toString();
                    docString = null;
                } else {
                    docString.append(docString.isEmpty() ? "" : "\n").append(line);
                }
                return;
            }
            if (line.isEmpty()) {
                return;
            }
            if (line.startsWith("#")) {
                Matcher language = LANGUAGE.matcher(line);
                if (featureLine == 0 && language.lookingAt()) {
                    english = language.group(1).toLowerCase(Locale.ROOT).startsWith("en");
                }
                return;
            }
            if (line.startsWith("@")) {
                int comment = line.indexOf(" #");
                String tags = comment >= 0 ? line.substring(0, comment) : line;
                pendingTags.addAll(Arrays.asList(tags.strip().split("\\s+")));
                return;
            }
            if ((line.startsWith("\"\"\"") || line.startsWith("```")) && steps != null && !steps.isEmpty()) {
                docStringFence = line.substring(0, 3);
                docString = new StringBuilder();
                return;
            }
            String scenarioKeyword = startingWith(line, SCENARIO_KEYWORDS);
            String stepKeyword = startingWith(line, STEP_KEYWORDS);
            boolean structural = true;
            if (line.startsWith("Feature:")) {
                featureLine = number;
                featureName = titleOf(line);
                featureTags = takeTags();
                inFeatureDescription = true;
                structural = false;
            } else if (line.startsWith("Rule:")) {
                inRule = true;
                ruleTags = takeTags();
                ruleBackground = null;
                steps = null;
                scenario = null;
            } else if (line.startsWith("Background:")) {
                BackgroundBuilder background = new BackgroundBuilder(number);
                backgrounds.add(background);
                if (inRule) {
                    ruleBackground = background;
                } else {
                    featureBackground = background;
                }
                pendingTags.clear();
                steps = background.steps;
                scenario = null;
            } else if (scenarioKeyword != null) {
                List<String> tags = new ArrayList<>(ruleTags);
                tags.addAll(takeTags());
                scenario = new ScenarioBuilder(
                        number,
                        scenarioKeyword.substring(0, scenarioKeyword.length() - 1),
                        titleOf(line),
                        tags,
                        featureBackground,
                        ruleBackground);
                scenarios.add(scenario);
                steps = scenario.steps;
                examples = null;
            } else if (line.startsWith("Examples:") || line.startsWith("Scenarios:")) {
                examples = new ExamplesBuilder(number, titleOf(line), takeTags());
                if (scenario != null) {
                    scenario.examples.add(examples);
                }
                steps = null;
            } else if (line.startsWith("|")) {
                table(line);
            } else if (stepKeyword != null && steps != null) {
                steps.add(new StepBuilder(
                        number,
                        stepKeyword.strip(),
                        line.substring(stepKeyword.length()).strip()));
            } else if (inFeatureDescription) {
                description.add(line);
                structural = false;
            } else {
                structural = false;
            }
            if (structural) {
                inFeatureDescription = false;
            }
        }

        private void table(String line) {
            List<String> cells = cells(line);
            if (steps == null && examples != null) {
                if (examples.header == null) {
                    examples.header = cells;
                } else {
                    examples.rows.add(cells);
                }
            } else if (steps != null && !steps.isEmpty()) {
                lastStep().table.add(cells);
            }
        }

        private StepBuilder lastStep() {
            return steps.get(steps.size() - 1);
        }

        private List<String> takeTags() {
            List<String> tags = List.copyOf(pendingTags);
            pendingTags.clear();
            return tags;
        }
    }

    private static final class StepBuilder {
        private final int line;
        private final String keyword;
        private final String text;
        private final List<List<String>> table = new ArrayList<>();
        private String docString;

        StepBuilder(int line, String keyword, String text) {
            this.line = line;
            this.keyword = keyword;
            this.text = text;
        }

        Step build() {
            return new Step(line, keyword, text, List.copyOf(table), docString);
        }
    }

    private static final class BackgroundBuilder {
        private final int line;
        private final List<StepBuilder> steps = new ArrayList<>();

        BackgroundBuilder(int line) {
            this.line = line;
        }

        Background build() {
            return new Background(line, steps(steps));
        }
    }

    private static final class ExamplesBuilder {
        private final int line;
        private final String name;
        private final List<String> tags;
        private List<String> header;
        private final List<List<String>> rows = new ArrayList<>();

        ExamplesBuilder(int line, String name, List<String> tags) {
            this.line = line;
            this.name = name;
            this.tags = tags;
        }

        Examples build() {
            return new Examples(line, name, tags, header == null ? List.of() : header, List.copyOf(rows));
        }
    }

    private static final class ScenarioBuilder {
        private final int line;
        private final String keyword;
        private final String name;
        private final List<String> tags;
        private final BackgroundBuilder featureBackground;
        private final BackgroundBuilder ruleBackground;
        private final List<StepBuilder> steps = new ArrayList<>();
        private final List<ExamplesBuilder> examples = new ArrayList<>();

        ScenarioBuilder(
                int line,
                String keyword,
                String name,
                List<String> tags,
                BackgroundBuilder featureBackground,
                BackgroundBuilder ruleBackground) {
            this.line = line;
            this.keyword = keyword;
            this.name = name;
            this.tags = List.copyOf(tags);
            this.featureBackground = featureBackground;
            this.ruleBackground = ruleBackground;
        }

        Scenario build() {
            List<Step> background = new ArrayList<>();
            if (featureBackground != null) {
                background.addAll(steps(featureBackground.steps));
            }
            if (ruleBackground != null) {
                background.addAll(steps(ruleBackground.steps));
            }
            return new Scenario(
                    line,
                    keyword,
                    name,
                    tags,
                    List.copyOf(background),
                    steps(steps),
                    examples.stream().map(ExamplesBuilder::build).toList());
        }
    }

    private static List<Step> steps(List<StepBuilder> builders) {
        return builders.stream().map(StepBuilder::build).toList();
    }

    private static String startingWith(String line, List<String> keywords) {
        return keywords.stream().filter(line::startsWith).findFirst().orElse(null);
    }

    private static String titleOf(String line) {
        return line.substring(line.indexOf(':') + 1).strip();
    }

    // Splits a table row on unescaped pipes; \| \\ and \n are Gherkin escapes.
    private static List<String> cells(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        for (int i = 1; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && i + 1 < line.length()) {
                char next = line.charAt(++i);
                cell.append(next == 'n' ? '\n' : next);
            } else if (c == '|') {
                cells.add(cell.toString().strip());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        return List.copyOf(cells);
    }
}
