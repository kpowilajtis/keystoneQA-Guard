package eu.keystoneqa.guard.fixtures.compliant.steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;

/** Glue of the compliant fixture project. */
public class LoginSteps {

    private static final String CREDENTIALS = "payloads/login/credentials.json";

    private String payload;

    @Given("a registered user")
    public void aRegisteredUser() {
        payload = CREDENTIALS;
    }

    @When("the user logs in")
    public void theUserLogsIn() {
        payload = payload.trim();
    }
}
