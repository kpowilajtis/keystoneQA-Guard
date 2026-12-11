package eu.keystoneqa.guard.config;

/**
 * The {@code steps} section: severities and limits of the step definition checks.
 *
 * @param coverage check {@code steps.coverage}: a Cucumber dry-run finds no undefined or ambiguous step
 * @param noUnused check {@code steps.no-unused}: every step definition of the project is used by a Gherkin step
 * @param noNearDuplicates check {@code steps.no-near-duplicates}: no two step expressions that are nearly the same
 * @param cucumberExpressionsOnly check {@code steps.cucumber-expressions-only}: step annotations use Cucumber
 *     expressions, not regular expressions
 * @param parameterTypesRegistered check {@code steps.parameter-types-registered}: custom parameter types are
 *     registered once, in the parameter types package
 * @param maxLength check {@code steps.max-length}: a step definition method has at most {@code maxStatements}
 *     statements
 * @param nearDuplicateThreshold normalised Levenshtein distance (0 to 1) up to which two expressions are near
 *     duplicates
 * @param parameterTypesPackage ArchUnit package pattern for {@code @ParameterType} methods; default
 *     {@code architecture.packages.steps}
 * @param maxStatements maximum number of statements of a step definition method
 */
public record StepsConfig(
        Severity coverage,
        Severity noUnused,
        Severity noNearDuplicates,
        Severity cucumberExpressionsOnly,
        Severity parameterTypesRegistered,
        Severity maxLength,
        double nearDuplicateThreshold,
        String parameterTypesPackage,
        int maxStatements) {}
