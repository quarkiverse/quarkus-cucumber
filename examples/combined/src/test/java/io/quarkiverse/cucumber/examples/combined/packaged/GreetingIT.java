package io.quarkiverse.cucumber.examples.combined.packaged;

import io.quarkiverse.cucumber.CucumberQuarkusIntegrationTest;

/**
 * Runs the features of this package against the packaged application: the jar with {@code mvn verify}, the native
 * executable with {@code mvn verify -Dnative}. Integration tests only use the features and step classes of their
 * own package by default.
 */
public class GreetingIT extends CucumberQuarkusIntegrationTest {
}
