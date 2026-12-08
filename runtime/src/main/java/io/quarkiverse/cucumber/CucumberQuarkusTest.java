package io.quarkiverse.cucumber;

import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.spi.CDI;

import org.junit.platform.console.ConsoleLauncher;

import io.cucumber.core.backend.ObjectFactory;
import io.cucumber.core.backend.discovery.UriGlueDiscoverySelector;
import io.cucumber.core.options.CommandlineOptionsParser;
import io.cucumber.core.options.Constants;
import io.cucumber.core.options.CucumberProperties;
import io.cucumber.core.options.CucumberPropertiesParser;
import io.cucumber.core.options.RuntimeOptions;
import io.cucumber.core.plugin.Options;
import io.cucumber.plugin.event.TestCaseFinished;
import io.cucumber.plugin.event.TestCaseStarted;
import io.quarkus.arc.Arc;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
public abstract class CucumberQuarkusTest extends CucumberQuarkusBase {

    @Override
    ObjectFactory createObjectFactory(RuntimeOptions runtimeOptions) {
        return new CdiObjectFactory();
    }

    @Override
    void beforeScenario(TestCaseStarted event) {
        fireScenarioEvent(new ScenarioEvent(event.getTestCase()), BeforeScenario.Literal.INSTANCE);
    }

    @Override
    void afterScenario(TestCaseFinished event) {
        fireScenarioEvent(
                new ScenarioEvent(event.getTestCase(), event.getResult().getStatus()),
                AfterScenario.Literal.INSTANCE);
        var scenarioContext = Arc.container().getActiveContext(ScenarioScope.class);
        if (scenarioContext != null) {
            scenarioContext.destroy();
        }
    }

    /**
     * Fires a CDI event for scenario lifecycle hooks.
     *
     * @param event the scenario event payload
     * @param qualifier the qualifier annotation (BeforeScenario or AfterScenario)
     */
    private static void fireScenarioEvent(ScenarioEvent event, java.lang.annotation.Annotation qualifier) {
        Arc.container().beanManager().getEvent()
                .select(ScenarioEvent.class, qualifier)
                .fire(event);
    }

    public static class CdiObjectFactory implements ObjectFactory {
        public CdiObjectFactory() {
        }

        public void start() {

        }

        public void stop() {

        }

        public boolean addClass(Class<?> clazz) {
            return true;
        }

        public <T> T getInstance(Class<T> type) {
            var old = Thread.currentThread().getContextClassLoader();
            try {
                Thread.currentThread().setContextClassLoader(type.getClassLoader());
                Instance<T> selected = CDI.current().select(type);
                if (selected.isUnsatisfied()) {
                    throw new IllegalArgumentException(type.getName() + " is no CDI bean.");
                } else {
                    return selected.get();
                }
            } finally {
                Thread.currentThread().setContextClassLoader(old);
            }
        }
    }

    protected static <T extends CucumberQuarkusTest> void runMain(Class<T> testClass, String[] args) {
        RuntimeOptions propertiesFileOptions = new CucumberPropertiesParser()
                .parse(CucumberProperties.fromPropertiesFile())
                .build();

        RuntimeOptions environmentOptions = new CucumberPropertiesParser()
                .parse(CucumberProperties.fromEnvironment())
                .build(propertiesFileOptions);

        RuntimeOptions systemOptions = new CucumberPropertiesParser()
                .parse(CucumberProperties.fromSystemProperties())
                .build(environmentOptions);

        CommandlineOptionsParser commandlineOptionsParser = new CommandlineOptionsParser(System.out);
        RuntimeOptions runtimeOptions = commandlineOptionsParser.parse(args).build(systemOptions);

        commandlineOptionsParser.exitStatus().ifPresent(System::exit);

        System.setProperty(Constants.ANSI_COLORS_DISABLED_PROPERTY_NAME, String.valueOf(runtimeOptions.isMonochrome()));
        // TODO: CUCUMBER_PROPERTIES_FILE_NAME
        System.setProperty(Constants.EXECUTION_DRY_RUN_PROPERTY_NAME, String.valueOf(runtimeOptions.isDryRun()));
        System.setProperty(Constants.EXECUTION_LIMIT_PROPERTY_NAME, String.valueOf(runtimeOptions.getLimitCount()));
        // TODO: EXECUTION_ORDER_PROPERTY_NAME runtimeOptions.getPickleOrder(); (how can
        // we convert this?)
        // --strict/--no-strict is already handled by the CommandlineOptionsParser
        // EXECUTION_STRICT_PROPERTY_NAME
        System.setProperty(Constants.WIP_PROPERTY_NAME, String.valueOf(runtimeOptions.isWip()));
        System.setProperty(Constants.FEATURES_PROPERTY_NAME,
                runtimeOptions.getFeaturePaths().stream().map(Paths::get).map(Path::toString).collect(Collectors.joining(",")));
        System.setProperty(Constants.FILTER_NAME_PROPERTY_NAME,
                runtimeOptions.getNameFilters().stream().map(Pattern::toString).collect(Collectors.joining(",")));
        System.setProperty(Constants.FILTER_TAGS_PROPERTY_NAME,
                runtimeOptions.getTagExpressions().stream().map(Object::toString).collect(Collectors.joining(",")));
        System.setProperty(Constants.GLUE_PROPERTY_NAME,
                runtimeOptions.getGlueDiscoveryRequest().getSelectorsByType(UriGlueDiscoverySelector.class).stream()
                        .map(UriGlueDiscoverySelector::uri).map(URI::toString).collect(Collectors.joining(",")));
        Optional.ofNullable(runtimeOptions.getObjectFactoryClass())
                .ifPresent(s -> System.setProperty(Constants.OBJECT_FACTORY_PROPERTY_NAME, s.getName()));
        System.setProperty(Constants.PLUGIN_PROPERTY_NAME,
                runtimeOptions.plugins().stream().map(Options.Plugin::pluginString).collect(Collectors.joining(",")));
        // Not supported via CLI argument: PLUGIN_PUBLISH_ENABLED_PROPERTY_NAME
        // Not supported via CLI argument: PLUGIN_PUBLISH_TOKEN_PROPERTY_NAME
        // Not supported via CLI argument: PLUGIN_PUBLISH_URL_PROPERTY_NAME
        // Not supported via CLI argument: PLUGIN_PUBLISH_QUIET_PROPERTY_NAME
        System.setProperty(Constants.SNIPPET_TYPE_PROPERTY_NAME,
                runtimeOptions.getSnippetType().toString().toLowerCase());

        ConsoleLauncher.main(consoleLauncherArgs(testClass.getName()));
    }

    /**
     * Builds the {@link ConsoleLauncher} arguments for the given test class, accounting for the
     * JUnit Platform CLI change: JUnit Platform 6 (shipped with Quarkus 3.31+) requires the explicit
     * {@code execute} subcommand, whereas JUnit Platform 1.x (JUnit 5) does not accept it. See #298.
     */
    static String[] consoleLauncherArgs(String testClassName) {
        return isJUnitPlatform6OrLater()
                ? new String[] { "execute", "-c", testClassName }
                : new String[] { "-c", testClassName };
    }

    /**
     * @return {@code true} when the JUnit Platform on the classpath is version 6 or later. Falls back
     *         to {@code true} (the default since Quarkus 3.31) when the version cannot be determined.
     */
    static boolean isJUnitPlatform6OrLater() {
        String version = ConsoleLauncher.class.getPackage().getImplementationVersion();
        if (version == null || version.isBlank()) {
            return true;
        }
        try {
            return Integer.parseInt(version.split("\\.")[0]) >= 6;
        } catch (NumberFormatException e) {
            return true;
        }
    }
}
