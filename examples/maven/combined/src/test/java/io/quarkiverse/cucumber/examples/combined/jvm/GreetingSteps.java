package io.quarkiverse.cucumber.examples.combined.jvm;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.quarkiverse.cucumber.examples.combined.GreetingService;
import io.restassured.response.ValidatableResponse;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;

/**
 * Step classes of a {@code CucumberQuarkusTest} are CDI beans, so they can use the beans of the application.
 */
public class GreetingSteps {

    @Inject
    GreetingService greetingService;

    private String name;
    private String greeting;
    private ValidatableResponse response;

    @Given("my name is {string}")
    public void myNameIs(String name) {
        this.name = name;
    }

    @When("the greeting service greets me")
    public void theGreetingServiceGreetsMe() {
        greeting = greetingService.greet(name)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .awaitItem()
                .getItem();
    }

    @Then("the greeting is {string}")
    public void theGreetingIs(String expected) {
        assertEquals(expected, greeting);
    }

    @When("I call the greeting endpoint")
    public void iCallTheGreetingEndpoint() {
        response = given().pathParam("name", name).when().get("/hello/{name}").then();
    }

    @Then("the endpoint answers {string}")
    public void theEndpointAnswers(String expected) {
        response.statusCode(200).body(is(expected));
    }
}
