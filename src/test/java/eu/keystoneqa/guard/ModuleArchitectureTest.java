package eu.keystoneqa.guard;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import eu.keystoneqa.guard.architecture.KeystoneRules;

/** Applies the keystoneQA design rules to the production code of {@code keystoneqa-guard}. */
@AnalyzeClasses(packages = "eu.keystoneqa.guard", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleArchitectureTest {

    @ArchTest
    static final ArchRule static_fields_are_final = KeystoneRules.staticFieldsAreFinal();

    @ArchTest
    static final ArchRule no_standard_streams = KeystoneRules.noStandardStreams();

    @ArchTest
    static final ArchRule no_java_util_logging = KeystoneRules.noJavaUtilLogging();

    @ArchTest
    static final ArchRule no_thread_sleep = KeystoneRules.noThreadSleep();

    // Internal JUnit packages change without notice and would tie consumers to one JUnit version.
    @ArchTest
    static final ArchRule no_internal_junit_api = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAPackage("org.junit.platform.commons.util..")
            .because("it is internal JUnit API");

    // Cucumber is an optional dependency: only the step coverage, loaded after a presence check, may use it.
    @ArchTest
    static final ArchRule cucumber_only_in_steps = noClasses()
            .that()
            .resideOutsideOfPackage("eu.keystoneqa.guard.steps..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("io.cucumber..")
            .because("io.cucumber:cucumber-core is an optional dependency");

    // Test-scoped dependencies are not on the consumer's classpath.
    @ArchTest
    static final ArchRule no_test_only_libraries = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.assertj..", "com.tngtech.archunit.junit..", "ch.qos.logback..")
            .because("these are test-scoped dependencies of keystoneqa-guard");
}
