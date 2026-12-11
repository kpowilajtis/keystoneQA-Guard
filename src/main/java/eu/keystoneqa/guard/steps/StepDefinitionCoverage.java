package eu.keystoneqa.guard.steps;

import io.cucumber.core.cli.Main;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Proves, without any environment, that every Gherkin step has exactly one step definition.
 *
 * <p>Runs Cucumber in dry-run mode: steps are matched but not executed. Undefined and ambiguous steps are printed to
 * the console and make the result non-zero.
 *
 * <pre>{@code
 * @Test
 * void everyStepHasExactlyOneDefinition() {
 *     assertThat(StepDefinitionCoverage.dryRun("classpath:features",
 *                     "eu.keystoneqa.cucumber.glue", "eu.keystoneqa.api.glue", "com.example.steps"))
 *             .as("Cucumber dry-run exit status - see the console for undefined/ambiguous steps")
 *             .isZero();
 * }
 * }</pre>
 */
public final class StepDefinitionCoverage {

    private static final String TAG_FILTER = "cucumber.filter.tags";

    private StepDefinitionCoverage() {}

    /**
     * Runs a Cucumber dry-run over all features, ignoring any tag filter of the current run.
     *
     * <p>A {@code -Dcucumber.filter.tags} given for the acceptance run would otherwise narrow this check; it is
     * cleared for the dry-run and restored afterwards.
     *
     * @param features feature location, for example {@code classpath:features}
     * @param gluePackages packages with step definitions, hooks and parameter types, including the keystoneQA glue
     *     packages the project uses
     * @return Cucumber exit status: {@code 0} when every step has exactly one definition
     */
    public static byte dryRun(String features, String... gluePackages) {
        return run(List.of(), features, gluePackages);
    }

    /**
     * Runs a Cucumber dry-run over all features and lists every undefined or ambiguous step.
     *
     * <p>Same run as {@link #dryRun}, but the result can be baselined and suppressed per step.
     *
     * @param features feature location, for example {@code classpath:features}
     * @param gluePackages packages with step definitions, hooks and parameter types
     * @return one entry per offending step, for example
     *     {@code features/api/a.feature:12 Scenario 'x': undefined step "When I do it"}; empty when every step has
     *     exactly one definition
     */
    public static List<String> violations(String features, String... gluePackages) {
        return analyse(features, gluePackages).issues();
    }

    /**
     * Runs one Cucumber dry-run over all features and returns both the coverage problems and the usage of every
     * step definition, for {@code steps.coverage} and {@code steps.no-unused}.
     *
     * @param features feature location, for example {@code classpath:features}
     * @param gluePackages packages with step definitions, hooks and parameter types
     * @return undefined and ambiguous steps as {@link #violations} lists them, and every loaded step definition
     */
    public static StepDryRun analyse(String features, String... gluePackages) {
        Path issuesFile = null;
        Path usageFile = null;
        try {
            issuesFile = Files.createTempFile("keystoneqa-step-coverage", ".txt");
            usageFile = Files.createTempFile("keystoneqa-step-usage", ".txt");
            byte exitStatus = run(
                    List.of(
                            "--plugin",
                            StepIssueCollector.class.getName() + ":" + issuesFile,
                            "--plugin",
                            StepUsageCollector.class.getName() + ":" + usageFile),
                    features,
                    gluePackages);
            List<String> violations = Files.readAllLines(issuesFile, StandardCharsets.UTF_8);
            if (exitStatus != 0 && violations.isEmpty()) {
                violations = List.of("Cucumber dry-run failed with exit status " + exitStatus
                        + " (no undefined or ambiguous step reported) - see the console");
            }
            List<StepDryRun.Definition> definitions = new ArrayList<>();
            for (String line : Files.readAllLines(usageFile, StandardCharsets.UTF_8)) {
                String[] parts = line.split("\t", 3);
                if (parts.length == 3) {
                    definitions.add(new StepDryRun.Definition(parts[1], parts[2], parts[0].equals("used")));
                }
            }
            return new StepDryRun(List.copyOf(violations), List.copyOf(definitions));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot collect the step coverage of " + features, e);
        } finally {
            deleteQuietly(issuesFile);
            deleteQuietly(usageFile);
        }
    }

    private static byte run(List<String> extraArgs, String features, String... gluePackages) {
        String tagFilter = System.clearProperty(TAG_FILTER);
        try {
            List<String> args = new ArrayList<>(List.of("--dry-run", "--monochrome", "--plugin", "summary"));
            args.addAll(extraArgs);
            for (String glue : gluePackages) {
                args.add("--glue");
                args.add(glue);
            }
            args.add(features);
            return Main.run(args.toArray(String[]::new), Thread.currentThread().getContextClassLoader());
        } finally {
            if (tagFilter != null) {
                System.setProperty(TAG_FILTER, tagFilter);
            }
        }
    }

    private static void deleteQuietly(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException e) {
                file.toFile().deleteOnExit();
            }
        }
    }
}
