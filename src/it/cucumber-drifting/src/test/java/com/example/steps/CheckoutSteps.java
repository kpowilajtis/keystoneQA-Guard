package com.example.steps;

import io.cucumber.java.en.Given;

public class CheckoutSteps {

    @Given("a registered user")
    public void aRegisteredUser() throws InterruptedException {
        Thread.sleep(1);
    }
}
