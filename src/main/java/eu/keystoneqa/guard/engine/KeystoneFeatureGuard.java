package eu.keystoneqa.guard.engine;

import eu.keystoneqa.guard.config.GuardConfig;
import eu.keystoneqa.guard.config.StepsConfig;
import eu.keystoneqa.guard.steps.StepHygiene;
import eu.keystoneqa.guard.tags.FeatureChecks;
import eu.keystoneqa.guard.tags.TagTaxonomy;
import java.nio.file.Path;
import java.util.List;

/**
 * KeystoneQA guard: keeps the feature files and their step definitions consistent as the suite grows.
 *
 * <p>Checks {@code features.tag-taxonomy}, {@code features.kebab-case-paths} and the {@code steps.*} checks, each
 * with the severity, suppressions and baseline configured for it; a check that is {@code off} is reported as skipped.
 * Not contributed at all when the project has no feature files (API-only projects). {@code steps.coverage} and
 * {@code steps.no-unused} share one Cucumber dry-run and need Cucumber on the test classpath, which every project
 * with feature files has; the other step checks read the compiled test classes.
 */
final class KeystoneFeatureGuard implements GuardGroup {

    static final String TAG_TAXONOMY = "features.tag-taxonomy";
    static final String KEBAB_CASE_PATHS = "features.kebab-case-paths";
    static final String STEP_COVERAGE = "steps.coverage";
    static final String NO_UNUSED = "steps.no-unused";
    static final String NO_NEAR_DUPLICATES = "steps.no-near-duplicates";
    static final String EXPRESSIONS_ONLY = "steps.cucumber-expressions-only";
    static final String PARAMETER_TYPES = "steps.parameter-types-registered";
    static final String MAX_LENGTH = "steps.max-length";

    private static final List<Check> CHECKS = List.of(
            new Check(TAG_TAXONOMY, "every feature follows the tag taxonomy"),
            new Check(KEBAB_CASE_PATHS, "feature paths are kebab-case"),
            new Check(STEP_COVERAGE, "every step has exactly one step definition"),
            new Check(NO_UNUSED, "every step definition is used"),
            new Check(NO_NEAR_DUPLICATES, "no near-duplicate step expressions"),
            new Check(EXPRESSIONS_ONLY, "step definitions use Cucumber expressions"),
            new Check(PARAMETER_TYPES, "parameter types are registered once, in one package"),
            new Check(MAX_LENGTH, "step definitions are short"));

    private final GuardSettings settings;

    KeystoneFeatureGuard(GuardSettings settings) {
        this.settings = settings;
    }

    @Override
    public String id() {
        return "features";
    }

    @Override
    public String displayName() {
        return "KeystoneQA guard: features";
    }

    @Override
    public List<Check> checks() {
        return CHECKS;
    }

    @Override
    public boolean applies() {
        return settings.isSet(GuardSettings.FEATURES_DIR) || ProjectScan.hasFeatureFiles(settings.featuresDir());
    }

    @Override
    public void run(String checkId) {
        ProjectScan scan = settings.scan();
        scan.requireFeatures();
        Path features = settings.featuresDir();
        StepsConfig steps = settings.config().steps();
        switch (checkId) {
            case TAG_TAXONOMY -> Enforcement.enforce(settings, checkId, () -> {
                if (!GuardConfig.exists(settings.configResource())) {
                    throw new AssertionError("Projects with feature files must define their tag taxonomy in "
                            + settings.configResource() + " on the test classpath (src/test/resources)");
                }
                return FeatureChecks.tagViolations(
                        features, TagTaxonomy.from(settings.config().tags()));
            });
            case KEBAB_CASE_PATHS -> Enforcement.enforce(
                    settings, checkId, () -> FeatureChecks.kebabCaseViolations(features));
            case STEP_COVERAGE -> Enforcement.enforce(
                    settings, checkId, () -> scan.dryRun().issues());
            case NO_UNUSED -> Enforcement.enforce(
                    settings, checkId, () -> StepHygiene.noUnused(scan.dryRun(), scan.classes()));
            case NO_NEAR_DUPLICATES -> Enforcement.enforce(
                    settings,
                    checkId,
                    () -> StepHygiene.noNearDuplicates(scan.classes(), steps.nearDuplicateThreshold()));
            case EXPRESSIONS_ONLY -> Enforcement.enforce(
                    settings, checkId, () -> StepHygiene.cucumberExpressionsOnly(scan.classes()));
            case PARAMETER_TYPES -> Enforcement.enforce(
                    settings,
                    checkId,
                    () -> StepHygiene.parameterTypesRegistered(scan.classes(), parameterTypesPackage(steps)));
            case MAX_LENGTH -> Enforcement.enforce(
                    settings,
                    checkId,
                    () -> StepHygiene.maxLength(scan.classes(), scan.sources(), steps.maxStatements()));
            default -> throw new IllegalArgumentException("Unknown check " + checkId);
        }
    }

    private String parameterTypesPackage(StepsConfig steps) {
        String configured = steps.parameterTypesPackage();
        return configured == null || configured.isBlank()
                ? settings.config().architecture().packages().steps()
                : configured;
    }
}
