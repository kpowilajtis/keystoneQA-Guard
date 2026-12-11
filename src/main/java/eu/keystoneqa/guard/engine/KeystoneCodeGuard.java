package eu.keystoneqa.guard.engine;

import eu.keystoneqa.guard.code.CodeRules;
import eu.keystoneqa.guard.code.SourceChecks;
import eu.keystoneqa.guard.config.CodeConfig;
import eu.keystoneqa.guard.config.GuardConfig;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;

/**
 * keystoneQA Guard: code conventions of the test code, on the compiled test classes and the test sources.
 *
 * <p>Checks the {@code code.*} rules of {@code keystoneqa-guards.yml}: forbidden APIs, naming per layer, issue keys on
 * {@code TODO}/{@code FIXME}, no hard-coded URLs or credentials, no test-order dependency and one assertion library.
 * Contributed exactly when the architecture guard is.
 */
final class KeystoneCodeGuard implements GuardGroup {

    private record Rule(Check check, BiFunction<ProjectScan, GuardConfig, Collection<String>> violations) {}

    private static final List<Rule> RULES = List.of(
            rule(
                    "forbidden-apis",
                    "no forbidden APIs",
                    (s, c) -> CodeRules.forbiddenApis(s.classes(), c.code().forbiddenApiList())),
            rule(
                    "naming",
                    "classes follow the naming of their layer",
                    (s, c) -> CodeRules.naming(
                            s.classes(),
                            c.code().namingRules(),
                            c.architecture().packages())),
            rule(
                    "todo-has-issue",
                    "every TODO and FIXME names an issue",
                    (s, c) -> SourceChecks.todoHasIssue(s.sources(), c.code().issuePattern())),
            rule("no-hardcoded-urls", "no hard-coded URLs", (s, c) -> {
                CodeConfig code = c.code();
                return SourceChecks.noHardcodedUrls(s.sources(), code.allowedUrls(), code.urlsAllowedIn());
            }),
            rule(
                    "no-hardcoded-credentials",
                    "no hard-coded credentials",
                    (s, c) -> SourceChecks.noHardcodedCredentials(
                            s.sources(), c.code().credentialNamePattern())),
            rule(
                    "no-test-order-dependency",
                    "tests do not depend on their order",
                    (s, c) -> CodeRules.noTestOrderDependency(s.classes())),
            rule(
                    "assertions-library",
                    "assertions use the project's assertion library",
                    (s, c) -> CodeRules.assertionsLibrary(
                            s.classes(),
                            c.architecture().packages().steps(),
                            c.code().assertionLibrary(),
                            nonNull(c.code().bannedAssertions()),
                            nonNull(c.code().bannedAssertionsInSteps()))));

    private final GuardSettings settings;

    KeystoneCodeGuard(GuardSettings settings) {
        this.settings = settings;
    }

    private static Rule rule(
            String name, String description, BiFunction<ProjectScan, GuardConfig, Collection<String>> violations) {
        return new Rule(new Check("code." + name, description), violations);
    }

    @Override
    public String id() {
        return "code";
    }

    @Override
    public String displayName() {
        return "keystoneQA Guard: code";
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
        Enforcement.enforce(settings, checkId, () -> rule.violations().apply(settings.scan(), settings.config()));
    }

    private static List<String> nonNull(List<String> values) {
        return values == null ? List.of() : values;
    }
}
