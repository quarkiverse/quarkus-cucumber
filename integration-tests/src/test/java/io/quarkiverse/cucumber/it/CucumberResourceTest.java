package io.quarkiverse.cucumber.it;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;

// runs all features on the classpath, except the ones for the packaged application (CucumberResourceIT)
@CucumberOptions(features = "classpath:/", tags = "not @packaged")
public class CucumberResourceTest extends CucumberQuarkusTest {
    public static void main(String[] args) {
        runMain(CucumberResourceTest.class, args);
    }
}
