package eu.keystoneqa.guard.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

import com.tngtech.archunit.lang.ArchRule;
import java.util.List;

/**
 * ArchUnit rules that encode the keystoneQA design principles, for use in the {@code ArchitectureTest} of a test
 * project and of the framework itself.
 *
 * <pre>{@code
 * @AnalyzeClasses(packages = "com.example.qa", importOptions = ImportOption.DoNotIncludeJars.class)
 * class ArchitectureTest {
 *     @ArchTest static final ArchRule noStaticState = KeystoneRules.staticFieldsAreFinal();
 *     @ArchTest static final ArchRule stepsAreThin = KeystoneRules.stepsDoNotCallHttpDirectly("..steps..");
 * }
 * }</pre>
 *
 * <p>Every rule carries a {@code because} text, so a violation explains what to do instead.
 */
public final class KeystoneRules {

    private KeystoneRules() {}

    /**
     * Static fields must be final: static mutable state leaks between parallel scenarios.
     *
     * @return rule over all imported classes
     */
    public static ArchRule staticFieldsAreFinal() {
        return fields().that()
                .areStatic()
                .should()
                .beFinal()
                .because("static mutable state leaks between parallel scenarios - use scenario-scoped objects");
    }

    /**
     * No {@code System.out}/{@code System.err}: parallel output becomes unreadable and is lost in reports.
     *
     * @return rule over all imported classes
     */
    public static ArchRule noStandardStreams() {
        return NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.because("use SLF4J");
    }

    /**
     * No {@code java.util.logging}: everything logs through SLF4J so one configuration controls all output.
     *
     * @return rule over all imported classes
     */
    public static ArchRule noJavaUtilLogging() {
        return NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
    }

    /**
     * No {@code Thread.sleep}: fixed sleeps make tests slow and flaky.
     *
     * @return rule over all imported classes
     */
    public static ArchRule noThreadSleep() {
        return noClasses()
                .should()
                .callMethod(Thread.class, "sleep", long.class)
                .because("wait for a condition (Awaitility, the UI driver's auto-waiting or explicit waits) instead of"
                        + " fixed sleeps");
    }

    /**
     * Step definitions express intent; HTTP requests are built by domain API clients.
     *
     * @param stepsPackage ArchUnit package pattern of the step definitions, for example {@code ..steps..}
     * @return rule over classes in {@code stepsPackage}
     */
    public static ArchRule stepsDoNotCallHttpDirectly(String stepsPackage) {
        return noClasses()
                .that()
                .resideInAPackage(stepsPackage)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("io.restassured.specification..", "io.restassured.builder..")
                .orShould()
                .dependOnClassesThat()
                .haveFullyQualifiedName("io.restassured.RestAssured")
                .because("HTTP calls belong to domain API clients - steps only express intent");
    }

    /**
     * ArchUnit package patterns of the UI drivers kept out of step definitions: Playwright, Selenium WebDriver and
     * Selenide.
     */
    public static final List<String> UI_DRIVER_PACKAGES =
            List.of("com.microsoft.playwright..", "org.openqa.selenium..", "com.codeborne.selenide..");

    /**
     * Step definitions never touch a UI driver (Playwright, Selenium WebDriver or Selenide); locators, interactions
     * and UI assertions live in page objects.
     *
     * @param stepsPackage ArchUnit package pattern of the step definitions, for example {@code ..steps..}
     * @return rule over classes in {@code stepsPackage}
     */
    public static ArchRule stepsDoNotUseUiDriver(String stepsPackage) {
        return noClasses()
                .that()
                .resideInAPackage(stepsPackage)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(UI_DRIVER_PACKAGES.toArray(String[]::new))
                .because("locators, UI interactions and UI assertions belong to page objects");
    }

    /**
     * Domain API clients and models do not depend on step definitions or Cucumber, so they can be reused by other
     * kinds of tests (for example data setup for performance tests).
     *
     * @param domainPackage ArchUnit package pattern of the domain layer, for example {@code com.example.qa.domain..}
     * @param stepsPackage ArchUnit package pattern of the step definitions, for example {@code com.example.qa.steps..}
     * @return rule over classes in {@code domainPackage}
     */
    public static ArchRule domainDoesNotDependOnSteps(String domainPackage, String stepsPackage) {
        return noClasses()
                .that()
                .resideInAPackage(domainPackage)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(stepsPackage, "io.cucumber..")
                .because("the domain layer is reusable outside Cucumber");
    }

    /**
     * One package must not depend on others, for example a module on a higher layer.
     *
     * @param packagePattern ArchUnit package pattern of the classes to check
     * @param forbiddenPackages ArchUnit package patterns they must not use
     * @return rule over classes in {@code packagePattern}
     */
    public static ArchRule packageDoesNotDependOn(String packagePattern, String... forbiddenPackages) {
        return noClasses()
                .that()
                .resideInAPackage(packagePattern)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(forbiddenPackages);
    }
}
