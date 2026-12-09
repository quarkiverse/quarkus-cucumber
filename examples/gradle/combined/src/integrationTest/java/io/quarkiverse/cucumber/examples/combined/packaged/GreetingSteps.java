package io.quarkiverse.cucumber.examples.combined.packaged;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.ValidatableResponse;

/**
 * The application runs in a separate process, so step classes are no CDI beans and talk to it over HTTP.
 */
public class GreetingSteps {

    private String name;
    private ValidatableResponse response;

    @Given("my name is {string}")
    public void myNameIs(String name) {
        this.name = name;
    }

    @When("I call the greeting endpoint")
    public void iCallTheGreetingEndpoint() {
        // REST Assured is configured to call the started application
        response = given().pathParam("name", name).when().get("/hello/{name}").then();
    }

    @Then("the endpoint answers {string}")
    public void theEndpointAnswers(String expected) {
        response.statusCode(200).body(is(expected));
    }
}
