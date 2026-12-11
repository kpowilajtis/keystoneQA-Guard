package eu.keystoneqa.guard.config;

import java.util.List;
import java.util.Map;

/**
 * The {@code code} section: configurable code conventions checked on the compiled test classes and the test sources.
 *
 * @param forbiddenApis check {@code code.forbidden-apis}: no use of the APIs in {@code forbiddenApiList}
 * @param forbiddenApiList banned classes, methods, constructors or packages, each with its replacement
 * @param naming check {@code code.naming}: classes with a configured suffix live in the configured package
 * @param namingRules class name suffix to ArchUnit package pattern, or to a layer of {@code architecture.packages}
 *     ({@code steps}, {@code domain}, {@code perf}); a {@code null} value removes a default rule
 * @param todoHasIssue check {@code code.todo-has-issue}: {@code TODO} and {@code FIXME} comments carry an issue key
 * @param issuePattern Java regex of an issue key, for example {@code [A-Z][A-Z0-9]+-\d+}
 * @param noHardcodedUrls check {@code code.no-hardcoded-urls}: no {@code http(s)://} literals in Java sources
 * @param allowedUrls regexes of URLs that are not environment specific, for example XML namespaces
 * @param urlsAllowedIn ArchUnit package patterns where URL literals are allowed, for example {@code ..config..}
 * @param noHardcodedCredentials check {@code code.no-hardcoded-credentials}: no string literal assigned to a
 *     credential-like name
 * @param credentialNamePattern Java regex of field and variable names that hold credentials
 * @param noTestOrderDependency check {@code code.no-test-order-dependency}: no ordered tests, no static mutable
 *     state
 * @param assertionsLibrary check {@code code.assertions-library}: one assertion library
 * @param assertionLibrary the project's assertion library, shown in violations, for example
 *     {@code AssertJ (Assertions.assertThat)}
 * @param bannedAssertions assertion classes ({@code pkg.Class}) or packages ({@code pkg..}) banned everywhere
 * @param bannedAssertionsInSteps assertion classes or packages banned in step definitions only
 */
public record CodeConfig(
        Severity forbiddenApis,
        List<ForbiddenApi> forbiddenApiList,
        Severity naming,
        Map<String, String> namingRules,
        Severity todoHasIssue,
        String issuePattern,
        Severity noHardcodedUrls,
        List<String> allowedUrls,
        List<String> urlsAllowedIn,
        Severity noHardcodedCredentials,
        String credentialNamePattern,
        Severity noTestOrderDependency,
        Severity assertionsLibrary,
        String assertionLibrary,
        List<String> bannedAssertions,
        List<String> bannedAssertionsInSteps) {

    /**
     * One banned API.
     *
     * @param api {@code pkg.Class} (any use), {@code pkg.Class#method} (calls, any overload), {@code pkg.Class#new}
     *     (constructor calls) or {@code pkg..} (any class of the package)
     * @param use what to use instead, shown in the violation
     * @param reason why the API is banned (optional)
     * @param allowedIn ArchUnit package patterns where the API stays allowed, for example the configuration package
     */
    public record ForbiddenApi(String api, String use, String reason, List<String> allowedIn) {}
}
