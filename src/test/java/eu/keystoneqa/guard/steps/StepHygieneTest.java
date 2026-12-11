package eu.keystoneqa.guard.steps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import eu.keystoneqa.guard.code.JavaSource;
import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit-tests of the {@code steps.*} hygiene checks on sample step definitions. */
class StepHygieneTest {

    private static final JavaClasses SAMPLES =
            new ClassFileImporter().importClasses(SampleSteps.class, OtherSteps.class);

    @Test
    void findsStepDefinitionsIncludingRepeatedAnnotations() {
        assertThat(StepHygiene.stepDefinitions(SAMPLES))
                .extracting(StepHygiene.StepDefinition::expression)
                .contains("a registered customer", "a registered customers", "^the order (\\d+) is paid$", "it works")
                .contains("it still works");
    }

    @Test
    void reportsNearDuplicates() {
        assertThat(StepHygiene.noNearDuplicates(SAMPLES, 0.1))
                .singleElement(STRING)
                .contains("\"a registered customer\"")
                .contains("\"a registered customers\"");
        assertThat(StepHygiene.noNearDuplicates(SAMPLES, 0.0)).isEmpty();
    }

    @Test
    void reportsRegularExpressions() {
        assertThat(StepHygiene.cucumberExpressionsOnly(SAMPLES))
                .singleElement(STRING)
                .contains("theOrderIsPaid")
                .contains("regular expression");
    }

    @Test
    void parameterTypesLiveInOnePackageOnce() {
        assertThat(StepHygiene.parameterTypesRegistered(SAMPLES, "..steps.."))
                .singleElement(STRING)
                .contains("{amount} again");
        assertThat(StepHygiene.parameterTypesRegistered(SAMPLES, "..parameters.."))
                .anySatisfy(v -> assertThat(v).contains("outside the parameter types package"));
    }

    @Test
    void reportsLongStepDefinitions() {
        Path root = Path.of("src/test/java");
        List<JavaSource> sources =
                List.of(JavaSource.read(root, root.resolve("eu/keystoneqa/guard/steps/StepHygieneTest.java")));

        assertThat(StepHygiene.maxLength(SAMPLES, sources, 3))
                .singleElement(STRING)
                .contains("aRegisteredCustomer")
                .contains("more than 3 statements");
    }

    @Test
    void reportsUnusedDefinitionsOfTheProjectOnly() {
        StepDryRun dryRun = new StepDryRun(
                List.of(),
                List.of(
                        new StepDryRun.Definition(SampleSteps.class.getName() + ".itWorks()", "it works", false),
                        new StepDryRun.Definition("com.library.Steps.shared()", "shared", false),
                        new StepDryRun.Definition(
                                SampleSteps.class.getName() + ".aRegisteredCustomer()",
                                "a registered customer",
                                true)));

        assertThat(StepHygiene.noUnused(dryRun, SAMPLES)).singleElement(STRING).contains("itWorks()");
    }

    @SuppressWarnings("unused")
    static class SampleSteps {
        private int count;

        @Given("a registered customer")
        public void aRegisteredCustomer() {
            count++;
            count++;
            count++;
            if (count > 3) {
                count = 0;
            }
        }

        @Then("^the order (\\d+) is paid$")
        public void theOrderIsPaid(int order) {}

        @When("it works")
        @When("it still works")
        public void itWorks() {}

        @ParameterType("\\d+ EUR")
        public int amount(String text) {
            return 0;
        }
    }

    @SuppressWarnings("unused")
    static class OtherSteps {
        @Given("a registered customers")
        public void customers() {}

        @ParameterType(value = "\\d+", name = "amount")
        public int parse(String text) {
            return 0;
        }
    }
}
