package eu.keystoneqa.guard.engine;

import eu.keystoneqa.guard.config.GuardConfig;
import eu.keystoneqa.guard.enforcement.Baseline;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.platform.engine.ConfigurationParameters;

/**
 * The base properties of the guards: where the project's files are, and whether the guards run at all.
 *
 * <p>Every value is a JUnit Platform configuration parameter, so it can be set in
 * {@code src/test/resources/junit-platform.properties}, as {@code -Dkey=value}, or as Surefire
 * {@code configurationParameters}. Every value has a convention-based default; relative paths are resolved against
 * the project directory. What the guards check is configured separately, in {@code keystoneqa-guards.yml}.
 */
final class GuardSettings {

    /** {@code false} switches every guard off (no tests are contributed). Default {@code true}. */
    static final String ENABLED = "keystoneqa.guard.enabled";

    /** Classpath resource with the guard rules. Default {@value GuardConfig#PROJECT_RESOURCE}. */
    static final String CONFIG = "keystoneqa.guard.config";

    /** Directory relative paths are resolved against. Default: Maven's {@code basedir}, else the working directory. */
    static final String PROJECT_DIR = "keystoneqa.guard.project-dir";

    /** Source directory of the feature files. Default {@code src/test/resources/features}. */
    static final String FEATURES_DIR = "keystoneqa.guard.features-dir";

    /** Feature location of the step coverage dry-run, in Cucumber syntax. Default {@code classpath:features}. */
    static final String FEATURES = "keystoneqa.guard.features";

    /**
     * Compiled test classes checked by the architecture and code guards and the {@code steps.*} checks. Default
     * {@code target/test-classes}, in Gradle projects {@code build/classes/java/test}.
     */
    static final String TEST_CLASSES = "keystoneqa.guard.test-classes";

    /** Java test sources read by the source-based checks. Default {@code src/test/java}. */
    static final String TEST_SOURCES = "keystoneqa.guard.test-sources";

    /** Test resources holding payloads, schemas and data. Default {@code src/test/resources}. */
    static final String TEST_RESOURCES = "keystoneqa.guard.test-resources";

    /** Directory of the {@code <environment>.properties} files. Default {@code src/test/resources/environments}. */
    static final String ENVIRONMENTS_DIR = "keystoneqa.guard.environments-dir";

    /** Ratchet baseline file. Default {@code src/test/resources/keystoneqa-guards-baseline.yml}. */
    static final String BASELINE = "keystoneqa.guard.baseline";

    /** {@code true} regenerates the baseline instead of enforcing it. Default {@code false}. */
    static final String BASELINE_UPDATE = "keystoneqa.guard.baseline.update";

    /**
     * {@code true} reports a failing check as aborted (skipped) instead of failed, so the build goes on to the project's
     * tests; the report still shows it as failed. Default {@code false}.
     */
    static final String CONTINUE_ON_FAILURE = "keystoneqa.guard.continue-on-failure";

    /**
     * Directory of the guard report. Default {@code target/keystoneqa-guards}, in Gradle projects
     * {@code build/keystoneqa-guards}.
     */
    static final String REPORT_DIR = "keystoneqa.guard.report-dir";

    /** Cucumber glue packages, shared with the Cucumber engine. */
    static final String GLUE = "cucumber.glue";

    private final Function<String, Optional<String>> parameters;
    private final Path projectDir;
    private GuardConfig config;
    private ProjectScan scan;

    GuardSettings(Function<String, Optional<String>> parameters) {
        this.parameters = key -> parameters.apply(key).map(String::trim).filter(v -> !v.isEmpty());
        this.projectDir = this.parameters
                .apply(PROJECT_DIR)
                .or(() -> Optional.ofNullable(System.getProperty("basedir")))
                .map(Path::of)
                .orElseGet(() -> Path.of(""))
                .toAbsolutePath()
                .normalize();
    }

    static GuardSettings from(ConfigurationParameters parameters) {
        return new GuardSettings(parameters::get);
    }

    boolean enabled() {
        return parameters.apply(ENABLED).map(Boolean::parseBoolean).orElse(true);
    }

    String configResource() {
        return parameters.apply(CONFIG).orElse(GuardConfig.PROJECT_RESOURCE);
    }

    /** Loads the project's guard configuration layered over keystoneqa-guard defaults, once per run. */
    synchronized GuardConfig config() {
        if (config == null) {
            config = GuardConfig.load(configResource());
        }
        return config;
    }

    /** Returns the project files read by the checks, read lazily and once per run. */
    synchronized ProjectScan scan() {
        if (scan == null) {
            scan = new ProjectScan(this);
        }
        return scan;
    }

    Path projectDir() {
        return projectDir;
    }

    Path featuresDir() {
        return path(FEATURES_DIR, "src/test/resources/features");
    }

    String featuresLocation() {
        return parameters.apply(FEATURES).orElse("classpath:features");
    }

    Path testClasses() {
        return path(TEST_CLASSES, gradle() ? "build/classes/java/test" : "target/test-classes");
    }

    Path testSources() {
        return path(TEST_SOURCES, "src/test/java");
    }

    Path testResources() {
        return path(TEST_RESOURCES, "src/test/resources");
    }

    Path environmentsDir() {
        return path(ENVIRONMENTS_DIR, "src/test/resources/environments");
    }

    Path baselineFile() {
        return path(BASELINE, "src/test/resources/" + Baseline.FILE_NAME);
    }

    boolean updateBaseline() {
        return parameters.apply(BASELINE_UPDATE).map(Boolean::parseBoolean).orElse(false);
    }

    boolean continueOnFailure() {
        return parameters.apply(CONTINUE_ON_FAILURE).map(Boolean::parseBoolean).orElse(false);
    }

    Path reportDir() {
        return path(REPORT_DIR, (gradle() ? "build" : "target") + "/keystoneqa-guards");
    }

    /** Returns the Cucumber glue packages, or empty when the project declares none. */
    Optional<List<String>> glue() {
        return parameters.apply(GLUE).map(g -> Arrays.stream(g.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList());
    }

    /** Tells whether the project set a parameter itself, instead of relying on the convention. */
    boolean isSet(String key) {
        return parameters.apply(key).isPresent();
    }

    private Path path(String key, String defaultValue) {
        return projectDir.resolve(parameters.apply(key).orElse(defaultValue)).normalize();
    }

    private boolean gradle() {
        return !Files.exists(projectDir.resolve("pom.xml"))
                && (Files.exists(projectDir.resolve("build.gradle"))
                        || Files.exists(projectDir.resolve("build.gradle.kts")));
    }
}
