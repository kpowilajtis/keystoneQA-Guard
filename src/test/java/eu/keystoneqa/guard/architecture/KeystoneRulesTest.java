package eu.keystoneqa.guard.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeborne.selenide.Selenide;
import com.microsoft.playwright.Page;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.WebDriver;

class KeystoneRulesTest {

    private static final String STEPS = "eu.keystoneqa.guard.architecture..";

    @ParameterizedTest
    @ValueSource(classes = {PlaywrightSteps.class, SeleniumSteps.class, SelenideSteps.class})
    void stepsDoNotUseUiDriverReportsEachDriver(Class<?> steps) {
        var result = KeystoneRules.stepsDoNotUseUiDriver(STEPS).evaluate(new ClassFileImporter().importClasses(steps));

        assertThat(result.hasViolation()).isTrue();
        assertThat(result.getFailureReport().getDetails()).allMatch(d -> d.contains(steps.getName()));
    }

    @ParameterizedTest
    @ValueSource(classes = {PlaywrightSteps.class, SeleniumSteps.class, SelenideSteps.class})
    void stepsDoNotUseUiDriverIgnoresClassesOutsideTheStepsPackage(Class<?> steps) {
        var result = KeystoneRules.stepsDoNotUseUiDriver("..steps..")
                .allowEmptyShould(true)
                .evaluate(new ClassFileImporter().importClasses(steps));

        assertThat(result.hasViolation()).isFalse();
    }

    static class PlaywrightSteps {
        void open(Page page) {
            page.navigate("/");
        }
    }

    static class SeleniumSteps {
        void open(WebDriver driver) {
            driver.get("/");
        }
    }

    static class SelenideSteps {
        void open() {
            Selenide.open("/");
        }
    }
}
