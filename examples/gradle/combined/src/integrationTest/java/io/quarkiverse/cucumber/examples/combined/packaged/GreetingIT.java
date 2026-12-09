package io.quarkiverse.cucumber.examples.combined.packaged;

import io.quarkiverse.cucumber.CucumberQuarkusIntegrationTest;

/**
 * Runs the features of this package against the packaged application: the jar with {@code ./gradlew quarkusIntTest},
 * the native executable with {@code ./gradlew testNative}.
 */
public class GreetingIT extends CucumberQuarkusIntegrationTest {
}
