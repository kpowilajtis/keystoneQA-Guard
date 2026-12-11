package eu.keystoneqa.guard.config;

/**
 * The {@code features} section: severities of the feature file checks of the feature guard.
 *
 * @param tagTaxonomy check {@code features.tag-taxonomy}: every feature file follows the {@code tags} section
 * @param kebabCasePaths check {@code features.kebab-case-paths}: feature file and folder names are kebab-case
 */
public record FeaturesConfig(Severity tagTaxonomy, Severity kebabCasePaths) {}
