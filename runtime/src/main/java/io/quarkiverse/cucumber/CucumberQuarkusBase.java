package io.quarkiverse.cucumber;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

import org.jboss.logging.Logger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import io.cucumber.core.backend.ObjectFactory;
import io.cucumber.core.eventbus.EventBus;
import io.cucumber.core.feature.FeatureParser;
import io.cucumber.core.filter.Filters;
import io.cucumber.core.gherkin.Pickle;
import io.cucumber.core.options.CucumberOptionsAnnotationParser;
import io.cucumber.core.options.CucumberProperties;
import io.cucumber.core.options.CucumberPropertiesParser;
import io.cucumber.core.options.RuntimeOptions;
import io.cucumber.core.options.RuntimeOptionsBuilder;
import io.cucumber.core.plugin.PluginFactory;
import io.cucumber.core.plugin.Plugins;
import io.cucumber.core.plugin.PrettyFormatter;
import io.cucumber.core.runner.Runner;
import io.cucumber.core.runtime.CucumberExecutionContext;
import io.cucumber.core.runtime.ExitStatus;
import io.cucumber.core.runtime.FeaturePathFeatureSupplier;
import io.cucumber.core.runtime.FeatureSupplier;
import io.cucumber.core.runtime.ObjectFactorySupplier;
import io.cucumber.core.runtime.TimeServiceEventBus;
import io.cucumber.java.JavaBackendProviderService;
import io.cucumber.plugin.event.EventHandler;
import io.cucumber.plugin.event.Location;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestCaseFinished;
import io.cucumber.plugin.event.TestCaseStarted;
import io.cucumber.plugin.event.TestStep;
import io.cucumber.plugin.event.TestStepFinished;

/**
 * Runs Cucumber features as JUnit dynamic tests. Subclasses decide how glue instances are created and what happens
 * around each scenario.
 */
abstract class CucumberQuarkusBase {

    private static final Logger LOG = Logger.getLogger(CucumberQuarkusBase.class);

    @TestFactory
    List<DynamicNode> getTests() {
        EventBus eventBus = new TimeServiceEventBus(Clock.systemUTC(), UUID::randomUUID);
        final FeatureParser parser = new FeatureParser(eventBus::generateId);

        RuntimeOptions propertiesFileOptions = new CucumberPropertiesParser()
                .parse(CucumberProperties.fromPropertiesFile())
                .build();

        RuntimeOptions environmentOptions = new CucumberPropertiesParser()
                .parse(CucumberProperties.fromEnvironment())
                .build(propertiesFileOptions);

        RuntimeOptions systemOptions = new CucumberPropertiesParser()
                .parse(CucumberProperties.fromSystemProperties())
                .build(environmentOptions);

        RuntimeOptions runtimeOptions;
        RuntimeOptionsBuilder runtimeOptionsBuilder = new RuntimeOptionsBuilder()
                .addDefaultFeaturePathIfAbsent()
                .addDefaultGlueIfAbsent()
                .addDefaultSummaryPrinterIfNotDisabled();

        QuarkusCucumberOptionsProvider optionsProvider = new QuarkusCucumberOptionsProvider();
        final Class<? extends CucumberQuarkusBase> testClassWithCucumberOptions = findCucumberOptionAnnotatedClassSkippingProxies();
        if (testClassWithCucumberOptions != null) {
            CucumberOptionsAnnotationParser annotationParser = new CucumberOptionsAnnotationParser()
                    .withOptionsProvider(optionsProvider);
            RuntimeOptions annotationOptions = annotationParser
                    .parse(testClassWithCucumberOptions)
                    .build(systemOptions);
            runtimeOptions = runtimeOptionsBuilder.build(annotationOptions);
        } else {
            addDefaultsWithoutCucumberOptions(runtimeOptionsBuilder, systemOptions);
            runtimeOptions = runtimeOptionsBuilder.build(systemOptions);
        }

        FeatureSupplier featureSupplier = new FeaturePathFeatureSupplier(
                () -> Thread.currentThread().getContextClassLoader(),
                runtimeOptions, parser);

        final Plugins plugins = new Plugins(new PluginFactory(), runtimeOptions);
        if (isPrettyFormatterEnabled(testClassWithCucumberOptions)) {
            plugins.addPlugin(new PrettyFormatter(System.out));
        }

        final ExitStatus exitStatus = new ExitStatus(runtimeOptions);
        plugins.addPlugin(exitStatus);
        if (runtimeOptions.isMultiThreaded()) {
            plugins.setSerialEventBusOnEventListenerPlugins(eventBus);
        } else {
            plugins.setEventBusOnEventListenerPlugins(eventBus);
        }
        CucumberExecutionContext context = cucumberExecutionContext(eventBus, runtimeOptions, exitStatus);

        List<DynamicNode> features = new LinkedList<>();
        features.add(DynamicTest.dynamicTest("Start Cucumber", context::startTestRun));
        features.add(DynamicTest.dynamicTest("Before All Features", context::runBeforeAllHooks));

        Predicate<Pickle> filters = new Filters(runtimeOptions);

        EventHandler<TestCaseStarted> scenarioStartedHandler = this::beforeScenario;

        EventHandler<TestCaseFinished> scenarioFinishedHandler = this::afterScenario;

        featureSupplier.get().forEach(f -> {
            List<DynamicTest> tests = new LinkedList<>();
            tests.add(DynamicTest.dynamicTest("Start Feature",
                    getTestSourceUri(f.getUri(), f.getLocation()), () -> context.beforeFeature(f)));
            f.getPickles()
                    .stream()
                    .filter(filters)
                    .forEach(p -> tests.add(DynamicTest.dynamicTest(p.getName(),
                            getTestSourceUri(p.getUri(), p.getLocation()), () -> {
                                AtomicReference<TestStepFinished> resultAtomicReference = new AtomicReference<>();
                                EventHandler<TestStepFinished> handler = event -> {
                                    if (event.getResult().getStatus() != Status.PASSED) {
                                        // save the first failed test step, so that we can get the line number of the
                                        // cucumber file
                                        resultAtomicReference.compareAndSet(null, event);
                                    }
                                };

                                eventBus.registerHandlerFor(TestCaseStarted.class, scenarioStartedHandler);
                                eventBus.registerHandlerFor(TestCaseFinished.class, scenarioFinishedHandler);
                                eventBus.registerHandlerFor(TestStepFinished.class, handler);
                                context.runTestCase(r -> r.runPickle(p));
                                eventBus.removeHandlerFor(TestStepFinished.class, handler);
                                eventBus.removeHandlerFor(TestCaseFinished.class, scenarioFinishedHandler);
                                eventBus.removeHandlerFor(TestCaseStarted.class, scenarioStartedHandler);

                                // if we have no main arguments, we are running as part of a junit test suite,
                                // we need to fail the junit test explicitly
                                if (resultAtomicReference.get() != null) {
                                    TestStep testStep = resultAtomicReference.get().getTestStep();
                                    if (testStep instanceof PickleStepTestStep) {
                                        // failed in step, we have a line in the feature file
                                        Assertions.fail(
                                                "failed in " + f.getUri() + " at line "
                                                        + ((PickleStepTestStep) testStep).getStep()
                                                                .getLocation()
                                                                .getLine(),
                                                resultAtomicReference.get().getResult().getError());
                                    } else {
                                        // failed somewhere in hooks
                                        Assertions.fail(
                                                "failed in " + f.getUri() + " at "
                                                        + testStep.getCodeLocation(),
                                                resultAtomicReference.get().getResult().getError());
                                    }
                                }
                            })));

            if (tests.size() > 1) {
                features.add(DynamicContainer.dynamicContainer(f.getName().orElse(f.getSource()), tests.stream()));
            }
        });
        features.add(DynamicTest.dynamicTest("After All Features", context::runAfterAllHooks));
        features.add(DynamicTest.dynamicTest("Finish Cucumber", context::finishTestRun));

        return features;
    }

    private Class<? extends CucumberQuarkusBase> findCucumberOptionAnnotatedClassSkippingProxies() {
        for (Class<?> candidate = this.getClass(); candidate != CucumberQuarkusBase.class; candidate = candidate
                .getSuperclass()) {
            if (candidate.getAnnotation(CucumberOptions.class) != null) {
                @SuppressWarnings("unchecked")
                final var castCheckedInALoop = (Class<? extends CucumberQuarkusBase>) candidate;
                return castCheckedInALoop;
            }
        }
        return null;
    }

    /**
     * Returns precise position of Feature or Scenario executed
     *
     * @param uri uri of feature or scenario; {@code classpath:} uris are resolved to their location, others are used as is
     * @param location location in a file, specifically the line
     * @return URI compatible with Junit
     */
    static URI getTestSourceUri(URI uri, Location location) {
        return Optional.of(uri)
                .map(CucumberQuarkusBase::resolveClasspathUri)
                .map(sourceUri -> URI.create(sourceUri + "?line=" + location.getLine()))
                .orElse(null);
    }

    private static URI resolveClasspathUri(URI uri) {
        if (!"classpath".equals(uri.getScheme())) {
            return uri;
        }
        return Optional.ofNullable(Thread.currentThread().getContextClassLoader()
                .getResource(uri.getSchemeSpecificPart()))
                .map(url -> {
                    try {
                        return url.toURI();
                    } catch (URISyntaxException e) {
                        LOG.debugf(e, "Could not convert resource URL %s of %s to a URI, test source will not be linked",
                                url, uri);
                        return null;
                    }
                })
                .orElse(null);
    }

    static boolean isPrettyFormatterEnabled(Class<?> testClassWithCucumberOptions) {
        return testClassWithCucumberOptions == null
                || testClassWithCucumberOptions.getAnnotation(CucumberOptions.class).pretty();
    }

    /**
     * @return the object factory creating instances of the glue classes
     */
    abstract ObjectFactory createObjectFactory(RuntimeOptions runtimeOptions);

    /**
     * Adds defaults for test classes without {@link CucumberOptions}. Cucumber's own defaults (the whole classpath)
     * only apply to the features and glue left unconfigured.
     *
     * @param options the options configured by properties
     */
    void addDefaultsWithoutCucumberOptions(RuntimeOptionsBuilder builder, RuntimeOptions options) {
    }

    /**
     * Called before each scenario.
     */
    void beforeScenario(TestCaseStarted event) {
    }

    /**
     * Called after each scenario.
     */
    void afterScenario(TestCaseFinished event) {
    }

    private CucumberExecutionContext cucumberExecutionContext(EventBus eventBus, RuntimeOptions runtimeOptions,
            ExitStatus exitStatus) {
        ObjectFactory objectFactory = createObjectFactory(runtimeOptions);

        ObjectFactorySupplier objectFactorySupplier = () -> objectFactory;

        Runner runner = new Runner(eventBus,
                Collections.singleton(new JavaBackendProviderService().create(objectFactorySupplier.get(),
                        objectFactorySupplier.get(),
                        () -> Thread.currentThread()
                                .getContextClassLoader())),
                objectFactorySupplier.get(),
                runtimeOptions);

        return new CucumberExecutionContext(eventBus, exitStatus, () -> runner);
    }
}
