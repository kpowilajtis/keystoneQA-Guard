package eu.keystoneqa.guard.engine;

import eu.keystoneqa.guard.config.GherkinConfig;
import eu.keystoneqa.guard.gherkin.GherkinChecks;
import eu.keystoneqa.guard.gherkin.GherkinFeature;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;

/**
 * KeystoneQA guard: keeps the Gherkin of the feature files readable and declarative.
 *
 * <p>Checks the {@code gherkin.*} rules of {@code keystoneqa-guards.yml} on the parsed feature files: banned phrases,
 * one {@code When} per scenario, scenario size, unique scenario names, outline examples, empty features, title case and
 * background size. Contributed exactly when the feature guard is.
 */
final class KeystoneGherkinGuard implements GuardGroup {

    private record Rule(Check check, BiFunction<List<GherkinFeature>, GherkinConfig, Collection<String>> violations) {}

    private static final List<Rule> RULES = List.of(
            rule(
                    "banned-phrases",
                    "steps do not use banned phrases",
                    (f, c) -> GherkinChecks.bannedPhrases(f, c.bannedPhraseList())),
            rule("single-when", "at most one When block per scenario", (f, c) -> GherkinChecks.singleWhen(f)),
            rule("max-steps", "scenarios are short", (f, c) -> GherkinChecks.maxSteps(f, c.maxStepsLimit())),
            rule(
                    "unique-scenario-names",
                    "scenario names are unique",
                    (f, c) -> GherkinChecks.uniqueScenarioNames(f, c.uniqueScenarioNamesScope())),
            rule(
                    "scenario-outline-rows",
                    "scenario outlines have enough examples",
                    (f, c) -> GherkinChecks.scenarioOutlineRows(f, c.scenarioOutlineMinRows())),
            rule(
                    "no-empty-feature",
                    "every feature has a description and scenarios",
                    (f, c) -> GherkinChecks.noEmptyFeature(f)),
            rule(
                    "title-case",
                    "feature and scenario names follow the title style",
                    (f, c) -> GherkinChecks.titleCase(f, c.titleCaseStyle(), c.titleCaseExceptions())),
            rule(
                    "background-size",
                    "backgrounds are short",
                    (f, c) -> GherkinChecks.backgroundSize(f, c.backgroundSizeLimit())));

    private final GuardSettings settings;

    KeystoneGherkinGuard(GuardSettings settings) {
        this.settings = settings;
    }

    private static Rule rule(
            String name,
            String description,
            BiFunction<List<GherkinFeature>, GherkinConfig, Collection<String>> violations) {
        return new Rule(new Check("gherkin." + name, description), violations);
    }

    @Override
    public String id() {
        return "gherkin";
    }

    @Override
    public String displayName() {
        return "KeystoneQA guard: gherkin";
    }

    @Override
    public List<Check> checks() {
        return RULES.stream().map(Rule::check).toList();
    }

    @Override
    public boolean applies() {
        return settings.isSet(GuardSettings.FEATURES_DIR) || ProjectScan.hasFeatureFiles(settings.featuresDir());
    }

    @Override
    public void run(String checkId) {
        Rule rule = RULES.stream()
                .filter(r -> r.check().id().equals(checkId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown check " + checkId));
        ProjectScan scan = settings.scan();
        scan.requireFeatures();
        Enforcement.enforce(settings, checkId, () -> rule.violations()
                .apply(scan.features(), settings.config().gherkin()));
    }
}
