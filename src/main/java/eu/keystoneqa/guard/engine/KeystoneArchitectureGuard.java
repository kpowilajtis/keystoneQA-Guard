package eu.keystoneqa.guard.engine;

import com.tngtech.archunit.lang.ArchRule;
import eu.keystoneqa.guard.architecture.KeystoneRules;
import eu.keystoneqa.guard.config.ArchitectureConfig.Packages;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Function;

/**
 * keystoneQA Guard: applies the keystoneQA design rules to the compiled test code of a project.
 *
 * <p>Configured by the {@code architecture} section of {@code keystoneqa-guards.yml}: package patterns (default
 * {@code ..steps..}, {@code ..domain..}, {@code ..perf..}) and one severity per rule (check id
 * {@code architecture.<rule>}, all {@code fail} by default). Each ArchUnit violation is an individual entry for the
 * baseline and suppressions. A rule whose packages do not exist in the project passes. Not contributed when the
 * project has no compiled test classes.
 */
final class KeystoneArchitectureGuard implements GuardGroup {

    private record Rule(Check check, Function<Packages, ArchRule> rule) {}

    private static final List<Rule> RULES = List.of(
            rule("static-fields-are-final", "static fields are final", p -> KeystoneRules.staticFieldsAreFinal()),
            rule("no-standard-streams", "no System.out or System.err", p -> KeystoneRules.noStandardStreams()),
            rule("no-java-util-logging", "no java.util.logging", p -> KeystoneRules.noJavaUtilLogging()),
            rule("no-thread-sleep", "no Thread.sleep", p -> KeystoneRules.noThreadSleep()),
            rule(
                    "steps-do-not-call-http",
                    "step definitions do not call HTTP directly",
                    p -> KeystoneRules.stepsDoNotCallHttpDirectly(p.steps())),
            rule(
                    "steps-do-not-use-playwright",
                    "step definitions do not use Playwright",
                    p -> KeystoneRules.stepsDoNotUsePlaywright(p.steps())),
            rule(
                    "domain-does-not-depend-on-steps",
                    "domain code does not depend on step definitions",
                    p -> KeystoneRules.domainDoesNotDependOnSteps(p.domain(), p.steps())),
            rule(
                    "perf-does-not-depend-on-cucumber",
                    "performance code does not depend on steps or Cucumber",
                    p -> KeystoneRules.packageDoesNotDependOn(p.perf(), p.steps(), "io.cucumber..")));

    private final GuardSettings settings;

    KeystoneArchitectureGuard(GuardSettings settings) {
        this.settings = settings;
    }

    private static Rule rule(String name, String description, Function<Packages, ArchRule> rule) {
        return new Rule(new Check("architecture." + name, description), rule);
    }

    @Override
    public String id() {
        return "architecture";
    }

    @Override
    public String displayName() {
        return "keystoneQA Guard: architecture";
    }

    @Override
    public List<Check> checks() {
        return RULES.stream().map(Rule::check).toList();
    }

    @Override
    public boolean applies() {
        return settings.isSet(GuardSettings.TEST_CLASSES) || Files.isDirectory(settings.testClasses());
    }

    @Override
    public void run(String checkId) {
        Rule rule = RULES.stream()
                .filter(r -> r.check().id().equals(checkId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown check " + checkId));
        Enforcement.enforce(settings, checkId, () -> rule.rule()
                .apply(settings.config().architecture().packages())
                .allowEmptyShould(true)
                .evaluate(settings.scan().classes())
                .getFailureReport()
                .getDetails());
    }
}
