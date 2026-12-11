package eu.keystoneqa.guard.engine;

import eu.keystoneqa.guard.config.GuardConfig;
import eu.keystoneqa.guard.config.Severity;
import eu.keystoneqa.guard.enforcement.Baseline;
import eu.keystoneqa.guard.enforcement.CheckResult;
import eu.keystoneqa.guard.enforcement.GuardEnforcer;
import eu.keystoneqa.guard.enforcement.GuardReport;
import eu.keystoneqa.guard.enforcement.HtmlReport;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import org.opentest4j.TestAbortedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs one guard check the keystoneQA way: severity from {@code keystoneqa-guards.yml}, suppressions, baseline (or
 * baseline regeneration), guard report, and finally pass, abort (skip) or fail the calling guard test.
 */
final class Enforcement {

    private static final Logger LOG = LoggerFactory.getLogger(Enforcement.class);

    private Enforcement() {}

    /**
     * Enforces one check.
     *
     * @param settings base properties of this run
     * @param check check id as listed by {@link GuardConfig#checks()}
     * @param violations computes the raw violations; not called when the check is off
     * @throws TestAbortedException when the check is off, or when it fails and
     *     {@code keystoneqa.guard.continue-on-failure} is {@code true} (reported as skipped)
     * @throws AssertionError when the check has severity {@code fail} and problems remain
     */
    static void enforce(GuardSettings settings, String check, Supplier<? extends Collection<String>> violations) {
        GuardConfig config = settings.config();
        Severity severity = config.severity(check);
        GuardReport report =
                new GuardReport(settings.reportDir(), settings.projectDir(), new ViolationLocator(settings));
        if (severity == Severity.OFF) {
            report.write(CheckResult.off(check, OffsetDateTime.now().withNano(0).toString()));
            throw new TestAbortedException(check + " is off in " + settings.configResource());
        }

        Path baselineFile = settings.baselineFile();
        boolean update = settings.updateBaseline();
        Baseline baseline = loadBaseline(baselineFile, config, update);
        Collection<String> found = violations.get();
        CheckResult result = enforcer(config, baseline).evaluate(check, severity, found);

        if (update) {
            // Re-read: other checks of this run may have rewritten their sections meanwhile.
            baseline = loadBaseline(baselineFile, config, true).with(check, GuardEnforcer.baselineKeys(result));
            baseline.save(baselineFile);
            CheckResult updated = enforcer(config, baseline).evaluate(check, severity, found);
            result = updated.withBaselineUpdated();
            LOG.info(
                    "{}: baseline regenerated with {} entr(ies) in {}",
                    check,
                    updated.baselined().size(),
                    baselineFile.toAbsolutePath());
        }

        report.write(result);
        log(result);
        if (result.status() == CheckResult.Status.FAIL) {
            String failure = check + " (severity fail in " + settings.configResource() + ", report: "
                    + settings.reportDir().resolve(HtmlReport.FILE).toAbsolutePath() + ")"
                    + System.lineSeparator() + result.describeProblems();
            if (settings.continueOnFailure()) {
                LOG.error("{}", failure);
                throw new TestAbortedException("FAILED, not failing the build because "
                        + GuardSettings.CONTINUE_ON_FAILURE + "=true: " + failure);
            }
            throw new AssertionError(failure);
        }
    }

    private static GuardEnforcer enforcer(GuardConfig config, Baseline baseline) {
        return new GuardEnforcer(config.suppressions(), baseline, LocalDate.now());
    }

    // A section for an unknown check is a renamed or removed check: its debt would silently disappear, so it fails
    // unless the baseline is being regenerated, which drops the section and shows the removal in the diff.
    private static Baseline loadBaseline(Path file, GuardConfig config, boolean dropUnknown) {
        Baseline baseline = Baseline.load(file);
        Set<String> unknown = new TreeSet<>(baseline.checks());
        unknown.removeAll(config.checks().keySet());
        if (unknown.isEmpty()) {
            return baseline;
        }
        if (!dropUnknown) {
            throw new IllegalStateException("Invalid " + file + ": unknown check(s) " + unknown + " (known: "
                    + config.checks().keySet() + ") - regenerate it with -Dkeystoneqa.guard.baseline.update=true");
        }
        LOG.warn("{}: dropping the baseline sections of unknown check(s) {}", file.toAbsolutePath(), unknown);
        for (String check : unknown) {
            baseline = baseline.with(check, Set.of());
        }
        return baseline;
    }

    private static void log(CheckResult result) {
        String summary = "{}: {} (severity {}) - {} new, {} baselined, {} suppressed, {} stale baseline,"
                + " {} expired / {} unused suppressions";
        Object[] args = {
            result.check(),
            result.status(),
            result.severity().yamlValue(),
            result.violations().size(),
            result.baselined().size(),
            result.suppressed().size(),
            result.staleBaseline().size(),
            result.expiredSuppressions().size(),
            result.unusedSuppressions().size()
        };
        if (result.status() == CheckResult.Status.WARN) {
            LOG.warn(summary + "{}{}", append(args, System.lineSeparator(), result.describeProblems()));
        } else {
            LOG.info(summary, args);
        }
    }

    private static Object[] append(Object[] args, Object... more) {
        Object[] all = new Object[args.length + more.length];
        System.arraycopy(args, 0, all, 0, args.length);
        System.arraycopy(more, 0, all, args.length, more.length);
        return all;
    }
}
