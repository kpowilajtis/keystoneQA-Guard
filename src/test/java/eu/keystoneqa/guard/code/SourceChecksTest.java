package eu.keystoneqa.guard.code;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit-tests of the Java lexer and the source-based {@code code.*} checks. */
class SourceChecksTest {

    private static final String SOURCE =
            """
            package eu.example.steps;

            // TODO handle declined cards
            // TODO PROJ-12 retry on timeout
            /* FIXME
               flaky */
            class PaySteps {
                private static final String URL = "https://pay.example.eu/api";
                private static final String SCHEMA = "https://json-schema.org/draft/2020-12/schema";
                private static final String ADMIN_PASSWORD = "s3cret!";
                private static final String PASSWORD_KEY = "persona.admin.password";
                private final String token = System.getProperty("token");
                private final String comment = "// TODO not a comment";
                private final String block = \"""
                    http://in.a.text.block
                    \""";

                void pay(int amount) {
                    if (amount > 0) {
                        send(amount);
                    }
                    log("paid");
                }
            }
            """;

    private final JavaSource source = JavaSource.parse("eu/example/steps/PaySteps.java", SOURCE);

    @Test
    void lexesPackageAndCountsStatements() {
        assertThat(source.packageName()).isEqualTo("eu.example.steps");
        assertThat(source.fileName()).isEqualTo("PaySteps.java");
        assertThat(source.statementCount("pay", 1)).contains(3);
        assertThat(source.statementCount("pay", 2)).isEmpty();
    }

    @Test
    void todosNeedAnIssueKey() {
        assertThat(SourceChecks.todoHasIssue(List.of(source), "[A-Z][A-Z0-9]+-\\d+"))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v).contains("PaySteps.java:3").contains("TODO"))
                .anySatisfy(v -> assertThat(v).contains("PaySteps.java:5").contains("FIXME"));
    }

    @Test
    void urlsComeFromConfiguration() {
        assertThat(SourceChecks.noHardcodedUrls(List.of(source), List.of("https?://json-schema\\.org/.*"), List.of()))
                .hasSize(2)
                .anySatisfy(v -> assertThat(v).contains("PaySteps.java:8").contains("pay.example.eu"))
                .anySatisfy(v -> assertThat(v).contains("in.a.text.block"));
        assertThat(SourceChecks.noHardcodedUrls(List.of(source), List.of(), List.of("..steps..")))
                .isEmpty();
    }

    @Test
    void credentialsAreReportedWithoutTheirValue() {
        String pattern = "(?i)(?!.*(key|name|property|prop|param|header|field|label|path|env|var|url|uri)$)"
                + ".*(password|passwd|secret|token).*";

        assertThat(SourceChecks.noHardcodedCredentials(List.of(source), pattern))
                .singleElement(STRING)
                .contains("PaySteps.java:10")
                .contains("ADMIN_PASSWORD")
                .doesNotContain("s3cret");
    }
}
