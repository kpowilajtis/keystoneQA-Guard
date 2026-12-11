package eu.keystoneqa.guard.enforcement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import eu.keystoneqa.guard.config.Severity;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Renders guard results as SARIF 2.1.0, the format of GitHub code scanning, GitLab, Azure DevOps and most IDEs.
 *
 * <p>Every check that ran is a rule; every new violation (neither suppressed nor baselined) is a result with level
 * {@code error} (severity {@code fail}) or {@code warning} (severity {@code warn}). The fingerprint of a result is
 * its baseline key, so a violation that only moves to another line keeps its identity.
 */
public final class SarifReport {

    /** File name of the SARIF report in the report directory. */
    public static final String FILE = "report.sarif";

    /** Documentation of the checks; each rule links to its section. */
    public static final String CHECKS_DOC = "https://github.com/keystoneqa/keystoneqa-guard/blob/main/docs/checks.md";

    private static final String SCHEMA = "https://json.schemastore.org/sarif-2.1.0.json";
    private static final ObjectMapper JSON =
            JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    /**
     * Where a violation is, relative to the project directory.
     *
     * @param uri file path with forward slashes, for example {@code src/test/resources/features/pay.feature}
     * @param line 1-based line, or {@code 0} when unknown
     */
    public record Location(String uri, int line) {}

    private SarifReport() {}

    /**
     * Renders results as a SARIF log.
     *
     * @param results results in any order; checks that are off are left out
     * @param locator finds the file (and line) a violation is about, if any
     * @return SARIF 2.1.0 JSON document
     */
    public static String render(List<CheckResult> results, Function<String, Optional<Location>> locator) {
        List<CheckResult> ran = results.stream()
                .filter(r -> r.status() != CheckResult.Status.OFF)
                .sorted(Comparator.comparing(CheckResult::check))
                .toList();
        ObjectNode log = JSON.createObjectNode();
        log.put("$schema", SCHEMA);
        log.put("version", "2.1.0");
        ObjectNode run = log.putArray("runs").addObject();
        ObjectNode driver = run.putObject("tool").putObject("driver");
        driver.put("name", "KeystoneQA Guard");
        driver.put("informationUri", "https://github.com/keystoneqa/keystoneqa-guard");
        String version = SarifReport.class.getPackage().getImplementationVersion();
        if (version != null) {
            driver.put("version", version);
        }
        ArrayNode rules = driver.putArray("rules");
        ArrayNode out = run.putArray("results");
        for (int i = 0; i < ran.size(); i++) {
            CheckResult result = ran.get(i);
            String level = result.severity() == Severity.FAIL ? "error" : "warning";
            ObjectNode rule = rules.addObject();
            rule.put("id", result.check());
            rule.put("name", result.check());
            rule.putObject("shortDescription").put("text", result.check());
            rule.put("helpUri", CHECKS_DOC + "#" + result.check().replace(".", ""));
            rule.putObject("defaultConfiguration").put("level", level);
            for (String violation : result.violations()) {
                ObjectNode item = out.addObject();
                item.put("ruleId", result.check());
                item.put("ruleIndex", i);
                item.put("level", level);
                item.putObject("message").put("text", violation);
                locator.apply(violation).ifPresent(location -> {
                    ObjectNode physical = item.putArray("locations").addObject().putObject("physicalLocation");
                    physical.putObject("artifactLocation").put("uri", location.uri());
                    if (location.line() > 0) {
                        physical.putObject("region").put("startLine", location.line());
                    }
                });
                item.putObject("partialFingerprints")
                        .put("keystoneqaGuard/v1", result.check() + ":" + GuardEnforcer.key(violation));
            }
        }
        try {
            return JSON.writeValueAsString(log);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Cannot render the SARIF report", e);
        }
    }
}
