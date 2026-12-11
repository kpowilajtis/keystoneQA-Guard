package eu.keystoneqa.guard.config;

/**
 * The {@code architecture} section: package conventions and rule severities of the architecture guard.
 *
 * @param packages ArchUnit package patterns of the project's layers
 * @param rules how each design rule is enforced
 */
public record ArchitectureConfig(Packages packages, Rules rules) {

    /**
     * ArchUnit package patterns, for example {@code ..steps..}.
     *
     * @param steps step definitions
     * @param domain API clients, page objects' domain types and payload records
     * @param perf Gatling simulations
     */
    public record Packages(String steps, String domain, String perf) {}

    /**
     * Severities of the design rules, check ids {@code architecture.<rule>}; all {@code fail} by default.
     *
     * @param staticFieldsAreFinal no static mutable state (breaks parallel runs)
     * @param noStandardStreams no {@code System.out} / {@code System.err}; use a logger
     * @param noJavaUtilLogging no {@code java.util.logging}; use SLF4J
     * @param noThreadSleep no {@code Thread.sleep}; poll with a waiter
     * @param stepsDoNotCallHttp step definitions do not use RestAssured directly
     * @param stepsDoNotUseUiDriver step definitions do not use Playwright, Selenium or Selenide directly
     * @param domainDoesNotDependOnSteps the domain layer does not depend on step definitions
     * @param perfDoesNotDependOnCucumber simulations depend neither on step definitions nor on Cucumber
     */
    public record Rules(
            Severity staticFieldsAreFinal,
            Severity noStandardStreams,
            Severity noJavaUtilLogging,
            Severity noThreadSleep,
            Severity stepsDoNotCallHttp,
            Severity stepsDoNotUseUiDriver,
            Severity domainDoesNotDependOnSteps,
            Severity perfDoesNotDependOnCucumber) {}
}
