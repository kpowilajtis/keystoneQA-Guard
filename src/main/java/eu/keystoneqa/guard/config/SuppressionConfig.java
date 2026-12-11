package eu.keystoneqa.guard.config;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * One entry of the {@code suppressions} section: a known, accepted violation with an owner ticket and an end date.
 *
 * <p>Unlike the baseline (generated, "do not make it worse"), a suppression is a reviewed decision. It is therefore
 * fully documented and temporary: once {@code until} has passed, or when it no longer matches anything, the check
 * fails until the suppression is removed or renewed.
 *
 * <pre>{@code
 * suppressions:
 *   - check: architecture.no-thread-sleep
 *     match: 'LegacyPollingSteps'
 *     reason: legacy polling, replaced by Waiter in PROJ-1234
 *     issue: PROJ-1234
 *     until: 2026-06-30
 * }</pre>
 *
 * @param check id of the check, for example {@code features.tag-taxonomy} or {@code architecture.no-thread-sleep}
 * @param match Java regex searched in the violation text (line numbers removed)
 * @param reason why the violation is accepted
 * @param issue ticket that removes the suppression
 * @param until last day the suppression applies, ISO {@code yyyy-mm-dd}
 */
public record SuppressionConfig(String check, String match, String reason, String issue, String until) {

    /**
     * Returns {@link #until()} as a date; valid after {@link GuardConfig} has loaded the configuration.
     *
     * @return last day the suppression applies
     */
    public LocalDate untilDate() {
        return LocalDate.parse(until);
    }

    /**
     * Returns {@link #match()} compiled; valid after {@link GuardConfig} has loaded the configuration.
     *
     * @return pattern searched in violation keys
     */
    public Pattern matchPattern() {
        return Pattern.compile(match);
    }

    /**
     * Short human-readable description used in reports.
     *
     * @return for example {@code 'LegacyPollingSteps' (PROJ-1234, until 2026-06-30): legacy polling}
     */
    public String describe() {
        return "'%s' (%s, until %s): %s".formatted(match, issue, until, reason);
    }
}
