package io.quarkiverse.cucumber.examples.combined.jvm;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;

/**
 * Runs the features of this package inside the test JVM.
 * <p>
 * Without {@link CucumberOptions}, all features and step classes on the test classpath would be used, including the
 * ones of the integration test. An empty {@link CucumberOptions} restricts them to this package.
 */
@CucumberOptions
public class GreetingTest extends CucumberQuarkusTest {

    // allows running single feature files from IntelliJ
    public static void main(String[] args) {
        runMain(GreetingTest.class, args);
    }
}
