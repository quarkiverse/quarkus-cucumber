# Quarkus Cucumber Examples

Working examples of Cucumber tests for a small Quarkus application, each as a Maven and as a Gradle project. Every
example has the same application: a `GreetingService` returning a `Uni`, and a `GreetingResource` serving it at
`GET /hello/{name}`.

| Example | Shows |
|---|---|
| `jvm` | Cucumber tests inside the test JVM (`CucumberQuarkusTest`). Step classes are CDI beans and use the beans of the application. |
| `integration-test` | Cucumber tests against the packaged application (`CucumberQuarkusIntegrationTest`). |
| `native` | The integration test setup, run against a native executable. |
| `combined` | All of the above in one project: JVM tests, integration tests and native tests. |

## Maven

The examples are in [`maven`](maven).

| Example | Run with |
|---|---|
| `jvm` | `mvn test` |
| `integration-test` | `mvn verify` |
| `native` | `mvn verify -Dnative` |
| `combined` | `mvn verify`, `mvn verify -Dnative` |

* Feature files, step classes and test classes are in `src/test`.
* The `maven-failsafe-plugin` in the `pom.xml` runs the integration tests (classes ending in `IT`) after the
  application is packaged.
* The `native` profile enables `quarkus.native.enabled` and disables the jar, the tests stay the same.
* In `combined`, the JVM test and the integration test share `src/test`, so they live in their own packages (`jvm`,
  `packaged`). `GreetingTest` has an empty `@CucumberOptions`, so it only uses the features and step classes of its
  package. The integration test does that by default.

The Maven examples are not part of the default build. Build them together with the extension from the root of the
repository with `mvn install -Dexamples`, or build a single example in its directory once the extension is installed.

## Gradle

The examples are in [`gradle`](gradle), as one Gradle build with a project for each example. They use the Quarkus
Gradle plugin, which has its own source sets for integration and native tests.

| Example | Tests in | Run with |
|---|---|---|
| `jvm` | `src/test` | `./gradlew :jvm:test` |
| `integration-test` | `src/integrationTest` | `./gradlew :integration-test:quarkusIntTest` |
| `native` | `src/native-test` | `./gradlew :native:testNative -Dquarkus.native.enabled=true -Dquarkus.package.jar.enabled=false` |
| `combined` | `src/test`, `src/integrationTest` | `./gradlew :combined:test :combined:quarkusIntTest`, native as above with `:combined:testNative` |

* `quarkusIntTest` packages the application and runs the tests of `src/integrationTest` against it.
* `testNative` runs the tests of `src/native-test` and `src/integrationTest`. Enable the native build with
  `-Dquarkus.native.enabled=true -Dquarkus.package.jar.enabled=false`, otherwise the tests run against the jar.
* In `combined`, the JVM tests and the integration tests are in separate source sets, so `GreetingTest` needs no
  `@CucumberOptions`.
* Gradle does not pass system properties to the tests. The `build.gradle` files forward all `cucumber.*` properties,
  so Cucumber options work on the command line, e.g.
  `./gradlew :jvm:test --rerun-tasks -Dcucumber.filter.name="^The greeting endpoint greets by name$"`.

The Gradle examples use the extension from the local Maven repository: run `mvn install` in the root of the repository
first.

## Native executables

Building a native executable needs Mandrel or GraalVM in the version required by Quarkus, see the
[Quarkus native guide](https://quarkus.io/guides/building-native-image). A container build
(`-Dquarkus.native.container-build=true`) produces a Linux executable, which can only be tested on Linux.

## Using the examples in your project

The examples are built with the extension from this repository. In your project, use the released version of
`io.quarkiverse.cucumber:quarkus-cucumber`: with Maven, together with the Quarkus platform BOM instead of the parent
`pom.xml`, with Gradle by changing `quarkusCucumberVersion` in `gradle.properties` and removing `mavenLocal()`.
