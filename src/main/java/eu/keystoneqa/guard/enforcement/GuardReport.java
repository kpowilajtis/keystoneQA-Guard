package eu.keystoneqa.guard.enforcement;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes the guard report: one JSON file per check, an HTML page, a Markdown summary and a SARIF log of all checks.
 *
 * <pre>
 * target/keystoneqa-guards/
 *   report.html                     every check with its violations, for people (open it in a browser)
 *   report.md                       summary table + details per check (attach it to merge requests)
 *   report.sarif                    new violations as SARIF 2.1.0 (GitHub code scanning, IDEs)
 *   checks/&lt;check-id&gt;.json          machine-readable {@link CheckResult}, e.g. for trend dashboards
 * </pre>
 *
 * <p>Every {@link #write(CheckResult)} rewrites {@code report.html}, {@code report.md} and {@code report.sarif} from all
 * JSON files, whether the check passed or failed, so the summary is complete after
 * the last check, whatever the execution order. A check that did not run in this build keeps its previous result and
 * timestamp until {@code mvn clean}.
 */
public final class GuardReport {

    /** Name of the Markdown summary. */
    public static final String SUMMARY = "report.md";

    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    // Guards may run in parallel JUnit threads; the summary is rebuilt under this lock.
    private static final Object LOCK = new Object();

    private final Path dir;
    private final Path projectDir;
    private final Function<String, Optional<SarifReport.Location>> locator;

    /**
     * Creates a report in a directory whose SARIF results have no locations.
     *
     * @param dir report directory, created on first write
     */
    public GuardReport(Path dir) {
        this(dir, violation -> Optional.empty());
    }

    /**
     * Creates a report in a directory.
     *
     * @param dir report directory, created on first write
     * @param locator finds the file (and line) a violation is about, for the SARIF report
     */
    public GuardReport(Path dir, Function<String, Optional<SarifReport.Location>> locator) {
        this(dir, null, locator);
    }

    /**
     * Creates a report in a directory whose HTML page links violations to their files.
     *
     * @param dir report directory, created on first write
     * @param projectDir directory the locations of {@code locator} are relative to, or {@code null} for no links
     * @param locator finds the file (and line) a violation is about, for the SARIF and HTML reports
     */
    public GuardReport(Path dir, Path projectDir, Function<String, Optional<SarifReport.Location>> locator) {
        this.dir = dir;
        this.projectDir = projectDir;
        this.locator = locator;
    }

    /**
     * Records the result of one check and rewrites the summary.
     *
     * @param result result to record
     * @throws UncheckedIOException when the report cannot be written
     */
    public void write(CheckResult result) {
        synchronized (LOCK) {
            try {
                Path checks = Files.createDirectories(dir.resolve("checks"));
                JSON.writeValue(checks.resolve(result.check() + ".json").toFile(), result);
                List<CheckResult> all = readAll(checks);
                Files.writeString(dir.resolve(SUMMARY), render(all), StandardCharsets.UTF_8);
                Files.writeString(
                        dir.resolve(SarifReport.FILE), SarifReport.render(all, locator), StandardCharsets.UTF_8);
                Files.writeString(
                        dir.resolve(HtmlReport.FILE),
                        HtmlReport.render(all, locator, this::link),
                        StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot write the KeystoneQA guard report to " + dir, e);
            }
        }
    }

    /**
     * Renders results as Markdown: a summary table, then the details of every check that found something.
     *
     * @param results results in any order; rendered sorted by check id
     * @return Markdown document
     */
    public static String render(List<CheckResult> results) {
        List<CheckResult> sorted = results.stream()
                .sorted(Comparator.comparing(CheckResult::check))
                .toList();
        StringBuilder md = new StringBuilder("# KeystoneQA guard report\n\n");
        Map<CheckResult.Status, Long> byStatus = sorted.stream()
                .collect(Collectors.groupingBy(CheckResult::status, TreeMap::new, Collectors.counting()));
        md.append("Checks: ")
                .append(sorted.size())
                .append(" - ")
                .append(byStatus)
                .append("\n\n");
        md.append("| Check | Severity | Status | New | Baselined | Suppressed | Stale baseline | Expired / unused"
                + " suppressions | Evaluated |\n");
        md.append("|---|---|---|---:|---:|---:|---:|---:|---|\n");
        for (CheckResult r : sorted) {
            md.append("| `%s` | %s | **%s** | %d | %d | %d | %d | %d / %d | %s |\n"
                    .formatted(
                            r.check(),
                            r.severity().yamlValue(),
                            r.status(),
                            r.violations().size(),
                            r.baselined().size(),
                            r.suppressed().size(),
                            r.staleBaseline().size(),
                            r.expiredSuppressions().size(),
                            r.unusedSuppressions().size(),
                            r.evaluatedAt()));
        }
        for (CheckResult r : sorted) {
            if (r.found() + r.problems() == 0) {
                continue;
            }
            md.append("\n## `").append(r.check()).append("` - ").append(r.status());
            if (r.baselineUpdated()) {
                md.append(" (baseline regenerated in this run)");
            }
            md.append('\n');
            list(md, "New violations", r.violations());
            list(md, "Stale baseline entries (remove them)", r.staleBaseline());
            list(md, "Expired suppressions", r.expiredSuppressions());
            list(md, "Unused suppressions", r.unusedSuppressions());
            list(md, "Suppressed", r.suppressed());
            list(md, "Baselined (existing debt)", r.baselined());
        }
        return md.toString();
    }

    // Links a location relative to the report directory, so the links survive moving the whole project.
    private Optional<String> link(SarifReport.Location location) {
        if (projectDir == null) {
            return Optional.empty();
        }
        Path target =
                projectDir.toAbsolutePath().normalize().resolve(location.uri()).normalize();
        try {
            String relative = dir.toAbsolutePath()
                    .normalize()
                    .relativize(target)
                    .toString()
                    .replace('\\', '/');
            return Optional.of(new URI(null, null, relative, null).toASCIIString());
        } catch (IllegalArgumentException | URISyntaxException e) {
            return Optional.of(target.toUri().toString());
        }
    }

    private static void list(StringBuilder md, String title, List<String> items) {
        if (items.isEmpty()) {
            return;
        }
        md.append("\n### ").append(title).append(" (").append(items.size()).append(")\n\n");
        // Code spans keep ArchUnit's <generic> and <class> names visible in Markdown renderers.
        items.forEach(item -> md.append("- `").append(item.replace('`', '\'')).append("`\n"));
    }

    private static List<CheckResult> readAll(Path checks) throws IOException {
        List<CheckResult> results = new ArrayList<>();
        try (Stream<Path> files = Files.list(checks)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                results.add(JSON.readValue(file.toFile(), CheckResult.class));
            }
        }
        return results;
    }
}
