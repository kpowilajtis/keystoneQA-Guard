package eu.keystoneqa.guard.config;

import java.util.List;

/**
 * The {@code gherkin} section: severities and limits of the Gherkin quality checks, which keep features declarative
 * and readable as business documentation.
 *
 * @param bannedPhrases check {@code gherkin.banned-phrases}: no implementation-leak phrase in names and steps
 * @param bannedPhraseList the banned phrases, each a regex with the reason shown in the violation
 * @param singleWhen check {@code gherkin.single-when}: at most one {@code When} block per scenario
 * @param maxSteps check {@code gherkin.max-steps}: at most {@code maxStepsLimit} steps per scenario, background
 *     included
 * @param maxStepsLimit maximum number of steps of a scenario
 * @param uniqueScenarioNames check {@code gherkin.unique-scenario-names}: no two scenarios with the same name
 * @param uniqueScenarioNamesScope {@code feature} (default): unique within a feature; {@code project}: unique across
 *     all features
 * @param scenarioOutlineRows check {@code gherkin.scenario-outline-rows}: enough example rows, every column used
 * @param scenarioOutlineMinRows minimum number of example rows of a scenario outline
 * @param noEmptyFeature check {@code gherkin.no-empty-feature}: a feature has a description and scenarios with steps
 * @param titleCase check {@code gherkin.title-case}: feature and scenario names follow one style, no trailing period
 * @param titleCaseStyle {@code sentence} (default), {@code title} or {@code any} (trailing period only)
 * @param titleCaseExceptions capitalised words allowed anywhere in a sentence-case name, for example proper nouns
 * @param backgroundSize check {@code gherkin.background-size}: short backgrounds with {@code Given} steps only
 * @param backgroundSizeLimit maximum number of steps of a background
 * @param personaPattern regex finding persona names in steps (group 1), used by
 *     {@code references.personas-are-defined}
 */
public record GherkinConfig(
        Severity bannedPhrases,
        List<BannedPhrase> bannedPhraseList,
        Severity singleWhen,
        Severity maxSteps,
        int maxStepsLimit,
        Severity uniqueScenarioNames,
        String uniqueScenarioNamesScope,
        Severity scenarioOutlineRows,
        int scenarioOutlineMinRows,
        Severity noEmptyFeature,
        Severity titleCase,
        String titleCaseStyle,
        List<String> titleCaseExceptions,
        Severity backgroundSize,
        int backgroundSizeLimit,
        String personaPattern) {

    /**
     * One banned phrase.
     *
     * @param pattern Java regex searched in feature names, scenario names and step texts
     * @param reason what to write instead, shown in the violation
     */
    public record BannedPhrase(String pattern, String reason) {}
}
