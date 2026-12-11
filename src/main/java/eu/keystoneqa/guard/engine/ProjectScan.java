package eu.keystoneqa.guard.engine;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import eu.keystoneqa.guard.code.JavaSource;
import eu.keystoneqa.guard.gherkin.GherkinFeature;
import eu.keystoneqa.guard.references.Environments;
import eu.keystoneqa.guard.steps.StepDefinitionCoverage;
import eu.keystoneqa.guard.steps.StepDryRun;
import eu.keystoneqa.guard.tags.FeatureChecks;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * The project files the checks read, each read at most once per run and shared by all guard groups: parsed features,
 * compiled test classes, tokenised test sources, environment files and the Cucumber dry-run.
 *
 * <p>A location the project configured explicitly must exist (the check fails with the parameter name); a missing
 * conventional location means there is nothing of that kind to check.
 */
final class ProjectScan {

    private static final String CUCUMBER = "io.cucumber.core.cli.Main";

    private final GuardSettings settings;
    private List<GherkinFeature> features;
    private JavaClasses classes;
    private List<JavaSource> sources;
    private Map<String, Map<String, String>> environments;
    private StepDryRun dryRun;

    ProjectScan(GuardSettings settings) {
        this.settings = settings;
    }

    /** Tells whether the features directory contains at least one feature file. */
    static boolean hasFeatureFiles(Path features) {
        return Files.isDirectory(features)
                && !FeatureChecks.featureFiles(features).isEmpty();
    }

    /** Fails unless the features directory contains feature files. */
    void requireFeatures() {
        Path dir = settings.featuresDir();
        if (!hasFeatureFiles(dir)) {
            throw new AssertionError("No feature files in " + dir + ", the directory configured as "
                    + GuardSettings.FEATURES_DIR + "; fix the path or remove the parameter");
        }
    }

    /** Parsed feature files; empty when the conventional features directory has none. */
    synchronized List<GherkinFeature> features() {
        if (features == null) {
            Path dir = settings.featuresDir();
            if (settings.isSet(GuardSettings.FEATURES_DIR)) {
                requireFeatures();
            }
            features = Files.isDirectory(dir)
                    ? FeatureChecks.featureFiles(dir).stream()
                            .map(file -> GherkinFeature.read(dir, file))
                            .toList()
                    : List.of();
        }
        return features;
    }

    /** Compiled test classes; fails when the directory does not exist. */
    synchronized JavaClasses classes() {
        if (classes == null) {
            Path dir = settings.testClasses();
            if (!Files.isDirectory(dir)) {
                throw new AssertionError("No compiled test classes in " + dir + ", the directory configured as "
                        + GuardSettings.TEST_CLASSES + "; fix the path or remove the parameter");
            }
            classes = new ClassFileImporter().importPath(dir);
        }
        return classes;
    }

    /** Compiled test classes, or none when the conventional directory does not exist. */
    JavaClasses classesIfPresent() {
        if (!settings.isSet(GuardSettings.TEST_CLASSES) && !Files.isDirectory(settings.testClasses())) {
            return new ClassFileImporter().importClasses(List.of());
        }
        return classes();
    }

    /** Tokenised test sources; empty when the conventional directory does not exist. */
    synchronized List<JavaSource> sources() {
        if (sources == null) {
            sources = JavaSource.readAll(existing(GuardSettings.TEST_SOURCES, settings.testSources()));
        }
        return sources;
    }

    /** Source directory of the feature files. */
    Path featuresDir() {
        return settings.featuresDir();
    }

    /** Test resources directory; may not exist when the project has none. */
    Path testResources() {
        return existing(GuardSettings.TEST_RESOURCES, settings.testResources());
    }

    /** Environment file name to its flattened keys; empty when the conventional directory does not exist. */
    synchronized Map<String, Map<String, String>> environments() {
        if (environments == null) {
            environments = Environments.read(existing(GuardSettings.ENVIRONMENTS_DIR, settings.environmentsDir()));
        }
        return environments;
    }

    /** Name of the environments directory, as shown in violations. */
    String environmentsLabel() {
        return String.valueOf(settings.environmentsDir().getFileName());
    }

    /** One Cucumber dry-run over all features, shared by {@code steps.coverage} and {@code steps.no-unused}. */
    synchronized StepDryRun dryRun() {
        if (dryRun == null) {
            if (!cucumberPresent()) {
                throw new AssertionError("The step definition checks run Cucumber, which is not on the test"
                        + " classpath: add the test dependency io.cucumber:cucumber-java (7.x)");
            }
            List<String> glue = settings.glue()
                    .orElseThrow(() -> new AssertionError("Declare the glue packages as " + GuardSettings.GLUE
                            + " in src/test/resources/junit-platform.properties"));
            dryRun = StepDefinitionCoverage.analyse(settings.featuresLocation(), glue.toArray(String[]::new));
        }
        return dryRun;
    }

    private Path existing(String key, Path dir) {
        if (settings.isSet(key) && !Files.isDirectory(dir)) {
            throw new AssertionError("No directory " + dir + ", the directory configured as " + key
                    + "; fix the path or remove the parameter");
        }
        return dir;
    }

    // Cucumber is an optional dependency of keystoneqa-guard: StepDefinitionCoverage must not be loaded without it.
    private static boolean cucumberPresent() {
        try {
            Class.forName(CUCUMBER, false, ProjectScan.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
