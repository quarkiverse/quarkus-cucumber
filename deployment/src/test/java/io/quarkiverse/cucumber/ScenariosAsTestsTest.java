package io.quarkiverse.cucumber;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;

import io.cucumber.core.backend.DefaultObjectFactory;
import io.cucumber.core.backend.ObjectFactory;
import io.cucumber.core.options.RuntimeOptions;
import io.quarkiverse.cucumber.hooks.RecordingHooks;

/**
 * Only scenarios are reported as tests, see https://github.com/quarkiverse/quarkus-cucumber/issues/123.
 */
class ScenariosAsTestsTest {

    @AfterEach
    void resetHooks() {
        RecordingHooks.reset(false);
    }

    @Test
    void onlyScenariosAreTests() {
        try (Stream<DynamicNode> nodes = new SimpleFeatureTest().getTests()) {
            List<DynamicNode> features = nodes.toList();

            assertEquals(1, features.size());
            DynamicContainer feature = assertInstanceOf(DynamicContainer.class, features.get(0));
            assertEquals("Test feature", feature.getDisplayName());
            List<? extends DynamicNode> scenarios = feature.getChildren().toList();
            assertEquals(List.of("Test scenario"), scenarios.stream().map(DynamicNode::getDisplayName).toList());
            assertInstanceOf(DynamicTest.class, scenarios.get(0));
        }
    }

    @Test
    void featuresWithoutScenariosToRunAreLeftOut() {
        try (Stream<DynamicNode> nodes = new FilteredFeatureTest().getTests()) {
            assertEquals(0, nodes.count());
        }
    }

    @Test
    void afterAllHooksRunWhenTheTestsAreFinished() {
        Stream<DynamicNode> nodes = new SimpleFeatureTest().getTests();
        assertTrue(RecordingHooks.beforeAllRan());
        assertFalse(RecordingHooks.afterAllRan());

        nodes.close();
        assertTrue(RecordingHooks.afterAllRan());
    }

    @Test
    void failingBeforeAllHookFailsTheTestsAndRunsAfterAllHooks() {
        RecordingHooks.reset(true);

        IllegalStateException failure = assertThrows(IllegalStateException.class, () -> new SimpleFeatureTest().getTests());
        assertEquals("before all failed", failure.getMessage());
        assertTrue(RecordingHooks.afterAllRan());
    }

    @CucumberOptions(features = "classpath:simple.feature", glue = "io.quarkiverse.cucumber.hooks")
    static class SimpleFeatureTest extends PlainCucumberTest {
    }

    @CucumberOptions(features = "classpath:simple.feature", glue = "io.quarkiverse.cucumber.hooks", tags = "@not-used")
    static class FilteredFeatureTest extends PlainCucumberTest {
    }

    /**
     * Runs without Quarkus, the scenarios are not executed by these tests.
     */
    abstract static class PlainCucumberTest extends CucumberQuarkusBase {

        @Override
        ObjectFactory createObjectFactory(RuntimeOptions runtimeOptions) {
            return new DefaultObjectFactory();
        }
    }
}
