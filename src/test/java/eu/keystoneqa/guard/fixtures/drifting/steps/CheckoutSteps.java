package eu.keystoneqa.guard.fixtures.drifting.steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;

/** Glue of the drifting fixture project: waits with Thread.sleep, lacks the payment step, keeps an unused one. */
public class CheckoutSteps {

    @Given("a registered user")
    public void aRegisteredUser() throws InterruptedException {
        // TODO poll the user service instead
        Thread.sleep(1);
    }

    @When("the customer cancels the order")
    public void theCustomerCancelsTheOrder() {}
}
