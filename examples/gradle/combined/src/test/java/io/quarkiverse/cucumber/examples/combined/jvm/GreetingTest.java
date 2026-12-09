package io.quarkiverse.cucumber.examples.combined.jvm;

import io.quarkiverse.cucumber.CucumberQuarkusTest;

/**
 * Runs the features inside the test JVM with {@code ./gradlew test}.
 * <p>
 * The integration tests are in their own source set ({@code src/integrationTest}), so their features and step classes
 * are not on the classpath of this test.
 */
public class GreetingTest extends CucumberQuarkusTest {

    // allows running single feature files from IntelliJ
    public static void main(String[] args) {
        runMain(GreetingTest.class, args);
    }
}
