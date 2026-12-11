package eu.keystoneqa.guard.enforcement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import eu.keystoneqa.guard.config.Severity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit-tests the baseline file and the guard report on disk.
 */
class BaselineAndReportTest {

    /** The baseline survives a round trip sorted, carries a "generated" header and disappears when empty. */
    @Test
    void baselineRoundTrip(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(Baseline.FILE_NAME);
        assertThat(Baseline.load(file).size()).as("missing file").isZero();

        Baseline.empty()
                .with("steps.coverage", List.of("b: step \"x\"", "a: step \"y\""))
                .with("architecture.no-thread-sleep", List.of("Method <A.b()> calls <Thread.sleep(long)>"))
                .save(file);

        String yaml = Files.readString(file);
        assertThat(yaml).startsWith("# keystoneQA Guard baseline").contains("GENERATED");
        assertThat(yaml.indexOf("architecture.no-thread-sleep")).isLessThan(yaml.indexOf("steps.coverage"));
        Baseline loaded = Baseline.load(file);
        assertThat(loaded.checks()).containsExactly("architecture.no-thread-sleep", "steps.coverage");
        assertThat(loaded.entries("steps.coverage")).containsExactly("a: step \"y\"", "b: step \"x\"");

        loaded.with("steps.coverage", List.of())
                .with("architecture.no-thread-sleep", List.of())
                .save(file);
        assertThat(file).doesNotExist();
    }

    /** A hand-broken baseline fails with the file name and how to regenerate it. */
    @Test
    void invalidBaselineFails(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve(Baseline.FILE_NAME), "steps.coverage: { not: a list }");

        assertThatThrownBy(() -> Baseline.load(file))
                .hasMessageContaining(file.toString())
                .hasMessageContaining("baseline.update=true");
    }

    /** Every written check lands in the summary table; details list each bucket. */
    @Test
    void reportSummarisesAllChecks(@TempDir Path dir) throws IOException {
        GuardReport report = new GuardReport(dir);
        report.write(CheckResult.off("steps.coverage", "2026-01-15T10:00Z"));
        report.write(new CheckResult(
                "architecture.no-thread-sleep",
                Severity.FAIL,
                CheckResult.Status.FAIL,
                "2026-01-15T10:00Z",
                List.of("Method <A.b()> calls `Thread.sleep`"),
                List.of("old debt"),
                List.of(),
                List.of("fixed long ago"),
                List.of(),
                List.of(),
                false));

        String md = Files.readString(dir.resolve(GuardReport.SUMMARY));
        assertThat(md)
                .contains("| `architecture.no-thread-sleep` | fail | **FAIL** | 1 | 1 | 0 | 1 | 0 / 0 |")
                .contains("| `steps.coverage` | off | **OFF** |")
                .contains("### New violations (1)")
                .contains("- `Method <A.b()> calls 'Thread.sleep'`")
                .contains("### Stale baseline entries (remove them) (1)")
                .contains("### Baselined (existing debt) (1)");
        assertThat(dir.resolve("checks").resolve("steps.coverage.json")).exists();
    }

    /** The HTML page states the verdict, escapes violation text and links located violations to their files. */
    @Test
    void reportWritesHtml(@TempDir Path dir) throws IOException {
        Path project = dir.resolve("project");
        GuardReport report = new GuardReport(
                project.resolve("target/keystoneqa-guards"),
                project,
                v -> v.startsWith("features/")
                        ? Optional.of(new SarifReport.Location("src/test/resources/features/pay order.feature", 12))
                        : Optional.empty());
        report.write(CheckResult.off("steps.coverage", "2026-01-15T10:00Z"));
        report.write(CheckResult.off("myteam.custom-rule", "2026-01-15T10:00Z"));
        report.write(new CheckResult(
                "gherkin.single-when",
                Severity.FAIL,
                CheckResult.Status.FAIL,
                "2026-01-15T10:00:00+01:00",
                List.of("features/pay.feature:12 Scenario <Pay> & 'refund': 2 When steps"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                false));

        String html =
                Files.readString(project.resolve("target/keystoneqa-guards").resolve(HtmlReport.FILE));
        assertThat(html)
                .startsWith("<!doctype html>\n<html lang=\"en\" data-theme=\"dark\">")
                .contains("<button type=\"button\" class=\"theme-toggle\" id=\"theme-toggle\"")
                .contains("<h1 id=\"verdict\">1 of 1 check fails</h1>")
                .contains("<details class=\"check s-fail\" id=\"check-gherkin.single-when\" data-status=\"fail\" open>")
                .contains("<a href=\"#guard-gherkin\">")
                .contains("Scenario &lt;Pay&gt; &amp; &#39;refund&#39;: 2 When steps")
                .doesNotContain("<Pay>")
                .contains("<a class=\"loc\" href=\"../../src/test/resources/features/pay%20order.feature\">"
                        + "src/test/resources/features/pay order.feature:12</a>")
                .contains("2026-01-15 10:00:00</time>")
                .contains("<section class=\"panel guard\" id=\"guard-custom-myteam\"")
                .contains("<svg class=\"logo\" aria-label=\"keystoneQA Guard\"")
                .contains("<path class=\"logo-product\"")
                .contains("<link rel=\"icon\" type=\"image/svg+xml\" href=\"data:image/svg+xml;base64,")
                .contains("--kqa-brand-cobalt: #2856C8")
                .doesNotContain("src=\"")
                .doesNotContainPattern("(?<!xmlns)=\"http://")
                .doesNotContainPattern("<link(?![^>]*href=\"data:)");
        assertThat(html.indexOf("\">Feature guard</h2>"))
                .as("built-in guards in documentation order, then custom prefixes")
                .isPositive()
                .isLessThan(html.indexOf("\">Gherkin guard</h2>"));
        assertThat(html.indexOf("\">Gherkin guard</h2>")).isLessThan(html.indexOf("\">Myteam checks</h2>"));
    }

    /** New violations become SARIF results with the check as rule, a stable fingerprint and their location. */
    @Test
    void reportWritesSarif(@TempDir Path dir) throws IOException {
        GuardReport report = new GuardReport(
                dir,
                v -> v.startsWith("features/")
                        ? Optional.of(new SarifReport.Location("src/test/resources/features/pay.feature", 12))
                        : Optional.empty());
        report.write(CheckResult.off("steps.coverage", "2026-01-15T10:00Z"));
        report.write(new CheckResult(
                "gherkin.single-when",
                Severity.WARN,
                CheckResult.Status.WARN,
                "2026-01-15T10:00Z",
                List.of("features/pay.feature:12 Scenario 'Pay': 2 When steps", "no file"),
                List.of("old debt"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                false));

        JsonNode run = JsonMapper.builder()
                .build()
                .readTree(dir.resolve(SarifReport.FILE).toFile())
                .path("runs")
                .get(0);
        assertThat(run.path("tool").path("driver").path("rules"))
                .singleElement()
                .satisfies(rule -> assertThat(rule.path("helpUri").asText()).endsWith("checks.md#gherkinsingle-when"));
        JsonNode results = run.path("results");
        assertThat(results).hasSize(2);
        JsonNode first = results.get(0);
        assertThat(first.path("level").asText()).isEqualTo("warning");
        assertThat(first.at("/locations/0/physicalLocation/artifactLocation/uri")
                        .asText())
                .isEqualTo("src/test/resources/features/pay.feature");
        assertThat(first.at("/locations/0/physicalLocation/region/startLine").asInt())
                .isEqualTo(12);
        assertThat(first.at("/partialFingerprints/keystoneqaGuard~1v1").asText())
                .as("the fingerprint ignores line numbers, like the baseline")
                .isEqualTo("gherkin.single-when:features/pay.feature Scenario 'Pay': 2 When steps");
        assertThat(results.get(1).has("locations")).isFalse();
    }
}
