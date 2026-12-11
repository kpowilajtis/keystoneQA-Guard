package eu.keystoneqa.guard.enforcement;

import eu.keystoneqa.guard.config.Severity;
import eu.keystoneqa.guard.config.SuppressionConfig;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Applies severity, suppressions and baseline to the raw violations of a check. Pure logic, no I/O.
 *
 * <p>Each violation ends up in exactly one bucket, in this order of precedence:
 *
 * <ol>
 *   <li><b>suppressed</b> - matched by an active suppression of the check;
 *   <li><b>baselined</b> - its {@linkplain #key(String) key} is in the baseline;
 *   <li><b>new</b> - everything else.
 * </ol>
 *
 * <p>Besides new violations, the following are problems: baseline entries that no longer occur (the ratchet), expired
 * suppressions and active suppressions that match nothing. Problems fail a check with severity {@code fail} and are
 * only reported under {@code warn}.
 *
 * <pre>{@code
 * GuardEnforcer enforcer = new GuardEnforcer(config.suppressions(), Baseline.load(baselineFile), LocalDate.now());
 * CheckResult result = enforcer.evaluate("features.tag-taxonomy", Severity.FAIL, violations);
 * }</pre>
 */
public final class GuardEnforcer {

    private static final Pattern LINE_NUMBER = Pattern.compile("(\\.(?:feature|java|kt|groovy|scala)):\\d+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final List<SuppressionConfig> suppressions;
    private final Baseline baseline;
    private final LocalDate today;

    /**
     * Creates an enforcer for one guard run.
     *
     * @param suppressions all suppressions of {@code keystoneqa-guards.yml}, already validated
     * @param baseline accepted existing violations
     * @param today date that decides whether a suppression has expired
     */
    public GuardEnforcer(List<SuppressionConfig> suppressions, Baseline baseline, LocalDate today) {
        this.suppressions = List.copyOf(suppressions);
        this.baseline = baseline;
        this.today = today;
    }

    /**
     * Returns the stable identity of a violation: its text without line numbers and with collapsed whitespace.
     *
     * <p>{@code features/a.feature:12 Scenario 'x': ...} and {@code (Steps.java:118)} lose their line numbers, so
     * baseline entries and suppressions survive edits elsewhere in the file.
     *
     * @param violation violation text as reported by a check
     * @return key used by the baseline and matched by suppressions
     */
    public static String key(String violation) {
        String withoutLines = LINE_NUMBER.matcher(violation).replaceAll("$1");
        return WHITESPACE.matcher(withoutLines).replaceAll(" ").strip();
    }

    /**
     * Classifies the violations of one check.
     *
     * @param check check id
     * @param severity configured severity; {@link Severity#OFF} returns an {@link CheckResult.Status#OFF} result
     * @param violations raw violations; duplicates (same key) are counted once
     * @return classified result with its status
     */
    public CheckResult evaluate(String check, Severity severity, Collection<String> violations) {
        String evaluatedAt = OffsetDateTime.now().withNano(0).toString();
        if (severity == Severity.OFF) {
            return CheckResult.off(check, evaluatedAt);
        }
        Map<String, String> byKey = new LinkedHashMap<>();
        violations.forEach(violation -> byKey.putIfAbsent(key(violation), violation));

        List<SuppressionConfig> active = new ArrayList<>();
        List<String> expired = new ArrayList<>();
        for (SuppressionConfig suppression : suppressions) {
            if (suppression.check().equals(check)) {
                if (suppression.untilDate().isBefore(today)) {
                    expired.add(suppression.describe());
                } else {
                    active.add(suppression);
                }
            }
        }

        Set<SuppressionConfig> used = new LinkedHashSet<>();
        List<String> fresh = new ArrayList<>();
        List<String> baselined = new ArrayList<>();
        List<String> suppressed = new ArrayList<>();
        Set<String> baselineKeys = baseline.entries(check);
        byKey.forEach((key, violation) -> {
            Optional<SuppressionConfig> suppression = active.stream()
                    .filter(s -> s.matchPattern().matcher(key).find())
                    .findFirst();
            if (suppression.isPresent()) {
                used.add(suppression.get());
                suppressed.add(
                        violation + " <- suppressed by " + suppression.get().describe());
            } else if (baselineKeys.contains(key)) {
                baselined.add(violation);
            } else {
                fresh.add(violation);
            }
        });
        List<String> stale =
                baselineKeys.stream().filter(key -> !byKey.containsKey(key)).toList();
        List<String> unused = active.stream()
                .filter(s -> !used.contains(s))
                .map(SuppressionConfig::describe)
                .toList();

        int problems = fresh.size() + stale.size() + expired.size() + unused.size();
        CheckResult.Status status = problems == 0
                ? CheckResult.Status.PASS
                : severity == Severity.FAIL ? CheckResult.Status.FAIL : CheckResult.Status.WARN;
        return new CheckResult(
                check,
                severity,
                status,
                evaluatedAt,
                List.copyOf(fresh),
                List.copyOf(baselined),
                List.copyOf(suppressed),
                stale,
                List.copyOf(expired),
                unused,
                false);
    }

    /**
     * Returns the keys a regenerated baseline of the check must contain: every violation that is not suppressed.
     *
     * @param result result of {@link #evaluate}
     * @return keys of new and baselined violations
     */
    public static List<String> baselineKeys(CheckResult result) {
        List<String> keys = new ArrayList<>();
        result.violations().forEach(v -> keys.add(key(v)));
        result.baselined().forEach(v -> keys.add(key(v)));
        return keys;
    }
}
