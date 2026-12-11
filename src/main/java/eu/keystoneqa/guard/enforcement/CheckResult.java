package eu.keystoneqa.guard.enforcement;

import eu.keystoneqa.guard.config.Severity;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Outcome of one guard check after severity, suppressions and baseline have been applied.
 *
 * <p>Written as JSON to {@code target/keystoneqa-guards/checks/<check>.json} and rendered into the guard report.
 *
 * @param check check id, for example {@code architecture.no-thread-sleep}
 * @param severity configured severity
 * @param status overall result
 * @param evaluatedAt ISO timestamp of the evaluation
 * @param violations new violations: neither suppressed nor in the baseline
 * @param baselined violations accepted by the baseline (existing debt)
 * @param suppressed violations accepted by a suppression, with the suppression that matched
 * @param staleBaseline baseline entries that no longer occur; they must be removed so the baseline only shrinks
 * @param expiredSuppressions suppressions of this check whose {@code until} date has passed
 * @param unusedSuppressions active suppressions of this check that matched no violation
 * @param baselineUpdated {@code true} when this run rewrote the check's baseline section
 */
public record CheckResult(
        String check,
        Severity severity,
        Status status,
        String evaluatedAt,
        List<String> violations,
        List<String> baselined,
        List<String> suppressed,
        List<String> staleBaseline,
        List<String> expiredSuppressions,
        List<String> unusedSuppressions,
        boolean baselineUpdated) {

    /** Overall result of a check. */
    public enum Status {
        /** No new violation and nothing stale, expired or unused. */
        PASS,
        /** Problems found, but the check's severity is {@code warn}. */
        WARN,
        /** Problems found and the check's severity is {@code fail}: the build fails. */
        FAIL,
        /** The check's severity is {@code off}; it did not run. */
        OFF
    }

    /**
     * Creates the result of a check that is switched off.
     *
     * @param check check id
     * @param evaluatedAt ISO timestamp
     * @return result with status {@link Status#OFF}
     */
    public static CheckResult off(String check, String evaluatedAt) {
        return new CheckResult(
                check,
                Severity.OFF,
                Status.OFF,
                evaluatedAt,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                false);
    }

    /**
     * Returns a copy marked as produced by a baseline regeneration run.
     *
     * @return same result with {@code baselineUpdated = true}
     */
    public CheckResult withBaselineUpdated() {
        return new CheckResult(
                check,
                severity,
                status,
                evaluatedAt,
                violations,
                baselined,
                suppressed,
                staleBaseline,
                expiredSuppressions,
                unusedSuppressions,
                true);
    }

    /**
     * Counts everything that fails the check (under {@code fail}) or makes it warn (under {@code warn}).
     *
     * @return new violations + stale baseline entries + expired and unused suppressions
     */
    public int problems() {
        return violations.size() + staleBaseline.size() + expiredSuppressions.size() + unusedSuppressions.size();
    }

    /**
     * Counts the violations found, whether new, baselined or suppressed.
     *
     * @return total violations
     */
    public int found() {
        return Stream.of(violations, baselined, suppressed).mapToInt(List::size).sum();
    }

    /**
     * Explains every problem and how to resolve it; used as assertion message and in the log.
     *
     * @return multi-line description, empty when there is no problem
     */
    public String describeProblems() {
        List<String> lines = new ArrayList<>();
        section(
                lines,
                "%d new violation(s) - fix them, or accept them with a suppression in keystoneqa-guards.yml",
                violations);
        section(
                lines,
                "%d baseline entr(ies) no longer occur - remove them from " + Baseline.FILE_NAME
                        + " (or rerun with -Dkeystoneqa.guard.baseline.update=true)",
                staleBaseline);
        section(
                lines,
                "%d suppression(s) expired - fix the violation, or renew the suppression with a new until date",
                expiredSuppressions);
        section(lines, "%d suppression(s) match nothing - remove them from keystoneqa-guards.yml", unusedSuppressions);
        return String.join(System.lineSeparator(), lines);
    }

    private static void section(List<String> lines, String title, List<String> items) {
        if (!items.isEmpty()) {
            lines.add(title.formatted(items.size()) + ":");
            items.forEach(item -> lines.add("  - " + item));
        }
    }
}
