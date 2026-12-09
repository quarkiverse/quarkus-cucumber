package io.quarkiverse.cucumber.examples.nativetest;

import io.quarkiverse.cucumber.CucumberQuarkusIntegrationTest;

/**
 * Runs the features of this package against the native executable when built with {@code mvn verify -Dnative},
 * and against the jar otherwise.
 */
public class GreetingIT extends CucumberQuarkusIntegrationTest {
}
