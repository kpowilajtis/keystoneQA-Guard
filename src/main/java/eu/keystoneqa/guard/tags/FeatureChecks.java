package eu.keystoneqa.guard.tags;

import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;

/**
 * Ready-made JUnit checks that keep the feature files of a test project consistent.
 *
 * <p>Every keystoneQA project already runs them, with severities, baseline and suppressions, through
 * the keystoneQA Guard engine ({@link eu.keystoneqa.guard.engine.KeystoneGuardEngine}). Use them directly only for extra checks, for example on
 * a second feature directory:
 *
 * <pre>{@code
 * class LegacyFeaturesTest {
 *
 *     private static final Path FEATURES = Path.of("src", "test", "resources", "legacy-features");
 *
 *     @TestFactory
 *     Stream<DynamicTest> everyFeatureFollowsTheTagTaxonomy() {
 *         TagTaxonomy taxonomy = TagTaxonomy.from(GuardConfig.load("legacy-guards.yml").tags());
 *         return FeatureChecks.tagTaxonomyTests(FEATURES, taxonomy);
 *     }
 *
 *     @Test
 *     void featurePathsAreKebabCase() {
 *         FeatureChecks.assertKebabCasePaths(FEATURES);
 *     }
 * }
 * }</pre>
 *
 * <p>Feature files are read from the file system (relative to the Maven module directory), so the reported locations
 * point at the source files a developer edits rather than at copies in {@code target}.
 */
public final class FeatureChecks {

    private static final Pattern KEBAB_CASE = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private FeatureChecks() {}

    /**
     * Creates one dynamic test per feature file that validates its tags against a taxonomy.
     *
     * @param featuresDir directory that contains the feature files, searched recursively
     * @param taxonomy validated taxonomy, usually built from the {@code tags} section of {@code keystoneqa-guards.yml}
     * @return one test per feature file, named by its path relative to {@code featuresDir}
     * @throws AssertionError when {@code featuresDir} contains no feature files
     */
    public static Stream<DynamicTest> tagTaxonomyTests(Path featuresDir, TagTaxonomy taxonomy) {
        List<Path> files = featureFiles(featuresDir);
        if (files.isEmpty()) {
            throw new AssertionError("No feature files under " + featuresDir.toAbsolutePath());
        }

        return files.stream().map(file -> {
            String name = relativeName(featuresDir, file);
            return dynamicTest(name, () -> {
                List<String> violations =
                        taxonomy.validate(GherkinTags.read(file, featuresDir.getFileName() + "/" + name));
                assertNoViolations(
                        "Tag taxonomy violations (rules: tags section of keystoneqa-guards.yml)", violations);
            });
        });
    }

    /**
     * Validates every feature file against a taxonomy and collects all violations.
     *
     * @param featuresDir directory that contains the feature files, searched recursively
     * @param taxonomy validated taxonomy
     * @return violations of all files, each prefixed with {@code <dir>/<file>:<line>}; empty when all files comply
     */
    public static List<String> tagViolations(Path featuresDir, TagTaxonomy taxonomy) {
        List<String> violations = new ArrayList<>();
        for (Path file : featureFiles(featuresDir)) {
            violations.addAll(taxonomy.validate(
                    GherkinTags.read(file, featuresDir.getFileName() + "/" + relativeName(featuresDir, file))));
        }
        return violations;
    }

    /**
     * Asserts that every feature file name and every folder below {@code featuresDir} is kebab-case.
     *
     * @param featuresDir directory that contains the feature files, searched recursively
     * @throws AssertionError listing every path that is not kebab-case
     */
    public static void assertKebabCasePaths(Path featuresDir) {
        assertNoViolations("Feature paths must be kebab-case", kebabCaseViolations(featuresDir));
    }

    /**
     * Lists the feature files whose name or folders are not kebab-case.
     *
     * @param featuresDir directory that contains the feature files, searched recursively
     * @return one entry per offending path segment, for example {@code api/Mime_Types.feature (Mime_Types.feature)}
     */
    public static List<String> kebabCaseViolations(Path featuresDir) {
        List<String> violations = new ArrayList<>();
        for (Path file : featureFiles(featuresDir)) {
            for (Path part : featuresDir.relativize(file)) {
                String name = part.toString().replaceFirst("\\.feature$", "");
                if (!KEBAB_CASE.matcher(name).matches()) {
                    violations.add(relativeName(featuresDir, file) + " (" + part + ") is not kebab-case");
                }
            }
        }
        return violations;
    }

    /**
     * Lists the feature files below a directory in a stable order.
     *
     * @param featuresDir directory to search recursively
     * @return sorted {@code .feature} files
     * @throws UncheckedIOException when the directory cannot be read
     */
    public static List<Path> featureFiles(Path featuresDir) {
        try (Stream<Path> files = Files.walk(featuresDir)) {
            return files.filter(p -> p.toString().endsWith(".feature")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list feature files under " + featuresDir.toAbsolutePath(), e);
        }
    }

    private static void assertNoViolations(String title, List<String> violations) {
        if (!violations.isEmpty()) {
            throw new AssertionError(title + ":\n  " + String.join("\n  ", violations));
        }
    }

    private static String relativeName(Path featuresDir, Path file) {
        return featuresDir.relativize(file).toString().replace('\\', '/');
    }
}
