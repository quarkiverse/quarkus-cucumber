package io.quarkiverse.cucumber.it.packaged;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.response.ValidatableResponse;

public class PackagedSteps {

    private ValidatableResponse result;
    private String state;

    @Given("I call {string} on the packaged application")
    public void call(String path) {
        result = given().when().get(path).then();
    }

    @Then("the packaged application answers {int} with {string}")
    public void answers(int status, String body) {
        result.statusCode(status).body(is(body));
    }

    @Given("the packaged state {string}")
    public void setState(String state) {
        this.state = state;
    }

    @Then("the packaged state is {string}")
    public void stateIs(String expected) {
        assertEquals(expected, state);
    }

    @Then("the packaged state is not initialized")
    public void stateNotInitialized() {
        assertNull(state);
    }
}
