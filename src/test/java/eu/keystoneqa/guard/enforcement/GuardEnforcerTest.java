package eu.keystoneqa.guard.enforcement;

import static org.assertj.core.api.Assertions.assertThat;

import eu.keystoneqa.guard.config.Severity;
import eu.keystoneqa.guard.config.SuppressionConfig;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit-tests the adoption mechanics: severity, ratchet baseline and expiring suppressions.
 */
class GuardEnforcerTest {

    private static final String CHECK = "features.tag-taxonomy";
    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);
    private static final String A = "features/a.feature:12 Scenario 'a': group 'endpoint' requires 1 tag(s), found 0";
    private static final String B = "features/b.feature:3 Scenario 'b': unknown tag @smok";

    /** Line numbers and repeated whitespace are not part of a violation's identity. */
    @Test
    void keysIgnoreLineNumbers() {
        assertThat(GuardEnforcer.key(A))
                .isEqualTo("features/a.feature Scenario 'a': group 'endpoint' requires 1 tag(s), found 0");
        assertThat(GuardEnforcer.key("Method <X.y()> calls <Thread.sleep(long)> in  (Steps.java:118)"))
                .isEqualTo("Method <X.y()> calls <Thread.sleep(long)> in (Steps.java)");
    }

    /** Without baseline and suppressions every violation is new and fails a check with severity fail. */
    @Test
    void newViolationsFail() {
        CheckResult result = enforcer(List.of(), Baseline.empty()).evaluate(CHECK, Severity.FAIL, List.of(A, B));

        assertThat(result.status()).isEqualTo(CheckResult.Status.FAIL);
        assertThat(result.violations()).containsExactly(A, B);
        assertThat(result.describeProblems()).contains("2 new violation(s)").contains(A);
    }

    /** Under warn the same violations are reported but do not fail; without violations a check passes. */
    @Test
    void warnReportsWithoutFailing() {
        GuardEnforcer enforcer = enforcer(List.of(), Baseline.empty());

        assertThat(enforcer.evaluate(CHECK, Severity.WARN, List.of(A)).status()).isEqualTo(CheckResult.Status.WARN);
        assertThat(enforcer.evaluate(CHECK, Severity.FAIL, List.of()).status()).isEqualTo(CheckResult.Status.PASS);
        assertThat(enforcer.evaluate(CHECK, Severity.OFF, List.of(A)).status()).isEqualTo(CheckResult.Status.OFF);
    }

    /** Baselined violations pass even after their line moved; only violations not in the baseline fail. */
    @Test
    void baselinedViolationsPass() {
        Baseline baseline = Baseline.empty().with(CHECK, List.of(GuardEnforcer.key(A)));
        String movedA = A.replace(":12", ":40");

        CheckResult result = enforcer(List.of(), baseline).evaluate(CHECK, Severity.FAIL, List.of(movedA, B));

        assertThat(result.baselined()).containsExactly(movedA);
        assertThat(result.violations()).containsExactly(B);
        assertThat(result.status()).isEqualTo(CheckResult.Status.FAIL);
        assertThat(enforcer(List.of(), baseline)
                        .evaluate(CHECK, Severity.FAIL, List.of(movedA))
                        .status())
                .isEqualTo(CheckResult.Status.PASS);
    }

    /** The ratchet: a fixed violation must leave the baseline, otherwise it could come back unnoticed. */
    @Test
    void staleBaselineEntriesFail() {
        Baseline baseline = Baseline.empty().with(CHECK, List.of(GuardEnforcer.key(A), GuardEnforcer.key(B)));

        CheckResult result = enforcer(List.of(), baseline).evaluate(CHECK, Severity.FAIL, List.of(B));

        assertThat(result.staleBaseline()).containsExactly(GuardEnforcer.key(A));
        assertThat(result.status()).isEqualTo(CheckResult.Status.FAIL);
        assertThat(result.describeProblems()).contains("no longer occur");
        assertThat(GuardEnforcer.baselineKeys(result)).containsExactly(GuardEnforcer.key(B));
    }

    /** An active suppression accepts the violations it matches, wins over the baseline, and is reported. */
    @Test
    void activeSuppressionsAcceptMatchingViolations() {
        SuppressionConfig suppression = suppression(CHECK, "unknown tag @smok", "2026-01-15");
        Baseline baseline = Baseline.empty().with(CHECK, List.of(GuardEnforcer.key(B)));

        CheckResult result = enforcer(List.of(suppression), baseline).evaluate(CHECK, Severity.FAIL, List.of(B));

        assertThat(result.suppressed()).singleElement().asString().contains(B).contains("PROJ-1");
        assertThat(result.staleBaseline())
                .as("a suppressed violation still occurs, so its baseline entry is not stale")
                .isEmpty();
        assertThat(result.status()).isEqualTo(CheckResult.Status.PASS);
    }

    /** After {@code until} a suppression stops matching and fails the check; so does a suppression matching nothing. */
    @Test
    void expiredAndUnusedSuppressionsFail() {
        SuppressionConfig expired = suppression(CHECK, "@smok", "2026-01-14");
        SuppressionConfig unused = suppression(CHECK, "nothing matches this", "2027-01-01");
        SuppressionConfig otherCheck = suppression("steps.coverage", "anything", "2027-01-01");

        CheckResult result = enforcer(List.of(expired, unused, otherCheck), Baseline.empty())
                .evaluate(CHECK, Severity.FAIL, List.of(B));

        assertThat(result.violations()).containsExactly(B);
        assertThat(result.expiredSuppressions()).singleElement().asString().contains("@smok");
        assertThat(result.unusedSuppressions()).singleElement().asString().contains("nothing matches this");
        assertThat(result.problems()).isEqualTo(3);
    }

    /** The same violation reported twice (e.g. per example row) counts once. */
    @Test
    void duplicateViolationsCountOnce() {
        CheckResult result = enforcer(List.of(), Baseline.empty())
                .evaluate(CHECK, Severity.FAIL, List.of(A, A.replace(":12", ":13")));

        assertThat(result.violations()).containsExactly(A);
    }

    private static GuardEnforcer enforcer(List<SuppressionConfig> suppressions, Baseline baseline) {
        return new GuardEnforcer(suppressions, baseline, TODAY);
    }

    private static SuppressionConfig suppression(String check, String match, String until) {
        return new SuppressionConfig(check, match, "accepted for the test", "PROJ-1", until);
    }
}
