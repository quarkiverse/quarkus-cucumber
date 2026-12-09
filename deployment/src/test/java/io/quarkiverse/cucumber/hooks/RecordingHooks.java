package io.quarkiverse.cucumber.hooks;

import io.cucumber.java.AfterAll;
import io.cucumber.java.BeforeAll;

/**
 * Records the before and after all hooks for {@code ScenariosAsTestsTest}.
 */
public class RecordingHooks {

    static boolean failBeforeAll;
    static boolean beforeAllRan;
    static boolean afterAllRan;

    @BeforeAll
    public static void beforeAll() {
        beforeAllRan = true;
        if (failBeforeAll) {
            throw new IllegalStateException("before all failed");
        }
    }

    @AfterAll
    public static void afterAll() {
        afterAllRan = true;
    }

    public static void reset(boolean failBeforeAll) {
        RecordingHooks.failBeforeAll = failBeforeAll;
        beforeAllRan = false;
        afterAllRan = false;
    }

    public static boolean beforeAllRan() {
        return beforeAllRan;
    }

    public static boolean afterAllRan() {
        return afterAllRan;
    }
}
