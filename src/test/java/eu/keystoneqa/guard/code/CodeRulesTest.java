package eu.keystoneqa.guard.code;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import eu.keystoneqa.guard.config.ArchitectureConfig.Packages;
import eu.keystoneqa.guard.config.CodeConfig.ForbiddenApi;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/** Unit-tests of the bytecode-based {@code code.*} rules on sample classes. */
class CodeRulesTest {

    private static final JavaClasses SAMPLES = new ClassFileImporter()
            .importClasses(Legacy.class, OrderedTest.class, PaySteps.class, Immutable.class, Asserting.class);

    @Test
    void forbiddenApisNameTheReplacement() {
        List<ForbiddenApi> apis = List.of(
                new ForbiddenApi("java.util.Date#new", "java.time", null, null),
                new ForbiddenApi("java.lang.System#getenv", "the configuration", "one source of truth", null));

        assertThat(CodeRules.forbiddenApis(SAMPLES, apis))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v).contains("Legacy.now()").contains("- use java.time"))
                .anySatisfy(v -> assertThat(v).contains("getenv").contains("(one source of truth)"));
        assertThat(CodeRules.forbiddenApis(
                        SAMPLES,
                        List.of(new ForbiddenApi("java.util.Date#new", "java.time", null, List.of("..code..")))))
                .as("allowed-in exempts packages")
                .isEmpty();
    }

    @Test
    void namingKeepsClassesInTheirLayer() {
        Map<String, String> rules = new HashMap<>();
        rules.put("Steps", "steps");
        rules.put("Client", null);

        assertThat(CodeRules.naming(SAMPLES, rules, new Packages("..steps..", "..domain..", "..perf..")))
                .singleElement(STRING)
                .contains("PaySteps")
                .contains("'..steps..'");
        assertThat(CodeRules.naming(SAMPLES, rules, new Packages("..code..", "..domain..", "..perf..")))
                .isEmpty();
    }

    @Test
    void noOrderedTestsOrStaticMutableState() {
        assertThat(CodeRules.noTestOrderDependency(SAMPLES))
                .anySatisfy(v -> assertThat(v).contains("OrderedTest").contains("@TestMethodOrder"))
                .anySatisfy(v -> assertThat(v).contains("first()").contains("@Order"))
                .anySatisfy(v -> assertThat(v).contains("Legacy.CACHE").contains("static mutable state"))
                .noneSatisfy(v -> assertThat(v).contains("Immutable"));
    }

    @Test
    void assertionsUseAssertJ() {
        List<String> banned = List.of("org.junit.Assert", "org.testng.Assert");
        List<String> bannedInSteps = List.of("org.junit.jupiter.api.Assertions");
        assertThat(CodeRules.assertionsLibrary(SAMPLES, "..code..", "AssertJ", banned, bannedInSteps))
                .anySatisfy(v -> assertThat(v).contains("Asserting.check").contains("assert keyword"))
                .anySatisfy(v -> assertThat(v).contains("Assertions.assertTrue").endsWith("- use AssertJ"));
        assertThat(CodeRules.assertionsLibrary(SAMPLES, "..steps..", "AssertJ", banned, bannedInSteps))
                .as("JUnit assertions are only banned in step definitions")
                .noneSatisfy(v -> assertThat(v).contains("Assertions.assertTrue"));
        assertThat(CodeRules.assertionsLibrary(
                        SAMPLES, "..steps..", "Truth (assertThat)", List.of("org.junit.jupiter.."), List.of()))
                .as("a project may ban a whole package and name its own library")
                .anySatisfy(v -> assertThat(v).contains("Assertions.assertTrue").endsWith("- use Truth (assertThat)"));
    }

    @SuppressWarnings("unused")
    static class Legacy {
        static final List<String> CACHE = new ArrayList<>();

        Date now() {
            return new Date();
        }

        String home() {
            return System.getenv("HOME");
        }
    }

    @SuppressWarnings("unused")
    static class Immutable {
        static final List<String> NAMES = List.of("a");
        static final String NAME = "b";
    }

    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class OrderedTest {
        @Order(1)
        void first() {}
    }

    static class PaySteps {}

    static class Asserting {
        void check(int amount) {
            assert amount > 0;
            Assertions.assertTrue(amount > 0);
        }
    }
}
