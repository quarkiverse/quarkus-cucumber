package io.quarkiverse.cucumber;

import java.util.function.Supplier;

import io.cucumber.core.backend.ObjectFactory;
import io.cucumber.core.backend.discovery.GlueDiscoverySelector;
import io.cucumber.core.feature.FeatureWithLines;
import io.cucumber.core.feature.GluePath;
import io.cucumber.core.options.RuntimeOptions;
import io.cucumber.core.options.RuntimeOptionsBuilder;
import io.cucumber.core.runtime.ObjectFactoryServiceLoader;
import io.cucumber.core.runtime.SingletonObjectFactorySupplier;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Runs Cucumber features against the packaged application (jar, native executable or container), like
 * {@link QuarkusIntegrationTest}.
 * <p>
 * The application runs in a separate process, so glue classes are not CDI beans: they are created by the object
 * factory Cucumber would pick by itself ({@code objectFactory} option, a single factory found on the class path such
 * as {@code cucumber-picocontainer}, or no-arg constructors). {@link ScenarioScope}, {@link BeforeScenario} and
 * {@link AfterScenario} are not available.
 * <p>
 * Without {@link CucumberOptions}, only the features and glue in the package of the test class are used, like with
 * an empty {@link CucumberOptions}.
 */
@QuarkusIntegrationTest
public abstract class CucumberQuarkusIntegrationTest extends CucumberQuarkusBase {

    @Override
    ObjectFactory createObjectFactory(RuntimeOptions runtimeOptions) {
        Supplier<ClassLoader> classLoader = () -> Thread.currentThread().getContextClassLoader();
        return new SingletonObjectFactorySupplier(new ObjectFactoryServiceLoader(classLoader, runtimeOptions)).get();
    }

    /**
     * Uses the package of the test class instead of the whole classpath, so the glue of {@link CucumberQuarkusTest}
     * classes, which needs CDI, is not picked up.
     */
    @Override
    void addDefaultsWithoutCucumberOptions(RuntimeOptionsBuilder builder, RuntimeOptions options) {
        String packageName = getClass().getPackageName();
        if (options.getGlueDiscoveryRequest().getSelectorsByType(GlueDiscoverySelector.class).isEmpty()) {
            builder.addGlue(GluePath.parse(packageName));
        }
        if (options.getFeaturePaths().isEmpty()) {
            builder.addFeature(FeatureWithLines.parse("classpath:/" + packageName.replace('.', '/')));
        }
    }
}
