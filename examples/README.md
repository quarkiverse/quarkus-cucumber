# Quarkus Cucumber Examples

Working examples of Cucumber tests for a small Quarkus application. Each example has the same application: a
`GreetingService` returning a `Uni`, and a `GreetingResource` serving it at `GET /hello/{name}`.

| Example | Shows | Run with |
|---|---|---|
| [`jvm`](jvm) | Cucumber tests inside the test JVM (`CucumberQuarkusTest`). Step classes are CDI beans and use the beans of the application. | `mvn test` |
| [`integration-test`](integration-test) | Cucumber tests against the packaged application (`CucumberQuarkusIntegrationTest`), run by the Failsafe plugin. | `mvn verify` |
| [`native`](native) | The integration test setup with a `native` profile, to run the same tests against a native executable. | `mvn verify -Dnative` |
| [`combined`](combined) | All of the above in one project: JVM tests and integration tests next to each other, with native tests through the `native` profile. | `mvn verify`, `mvn verify -Dnative` |

Every example consists of:

* `pom.xml`: the dependencies and plugins the setup needs. `quarkus-cucumber` is a test dependency.
* `src/main/java`: the application.
* `src/test/java`: the test class and the step classes.
* `src/test/resources`: the feature files, in the same package as the test class.

## Where to look

* **JVM tests** (`jvm`): `GreetingSteps` injects the `GreetingService` of the application and tests its `Uni`. Step
  classes of a `CucumberQuarkusTest` can use everything the application provides through CDI.
* **Integration tests** (`integration-test`): the application runs as a separate process, so `GreetingSteps` is a plain
  class and calls the application over HTTP. REST Assured is configured to call the started application. The
  `maven-failsafe-plugin` in the `pom.xml` runs the classes ending in `IT`.
* **Native tests** (`native`): the `native` profile in the `pom.xml` enables `quarkus.native.enabled`, the tests stay
  the same. Building a native executable needs Mandrel or GraalVM, see the
  [Quarkus native guide](https://quarkus.io/guides/building-native-image). A container build
  (`-Dquarkus.native.container-build=true`) produces a Linux executable, which can only be tested on Linux.
* **Combined** (`combined`): the JVM test and the integration test live in their own packages (`jvm`, `packaged`).
  `GreetingTest` has an empty `@CucumberOptions`, so it only uses the features and step classes of its package. The
  integration test does that by default.

## Building the examples

The examples are not part of the default build. Build them together with the extension from the root of the
repository:

```shell
mvn install -Dexamples
```

Once the extension is installed, an example can also be built on its own, e.g. `mvn verify` in `examples/combined`.

These examples are built with the extension itself. In your project, use the released version of
`io.quarkiverse.cucumber:quarkus-cucumber` and the Quarkus platform BOM instead of the parent `pom.xml`.
