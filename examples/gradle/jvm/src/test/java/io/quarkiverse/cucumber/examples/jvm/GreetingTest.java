package io.quarkiverse.cucumber.examples.jvm;

import io.quarkiverse.cucumber.CucumberQuarkusTest;

/**
 * Runs all features on the test classpath inside the test JVM, like a {@code @QuarkusTest}.
 */
public class GreetingTest extends CucumberQuarkusTest {

    // allows running single feature files from IntelliJ
    public static void main(String[] args) {
        runMain(GreetingTest.class, args);
    }
}
