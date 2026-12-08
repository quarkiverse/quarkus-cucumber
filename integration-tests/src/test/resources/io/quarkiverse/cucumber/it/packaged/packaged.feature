@packaged
Feature: Packaged application

  Scenario: Call the packaged application
    Given I call "/cucumber" on the packaged application
    Then the packaged application answers 200 with "Hello cucumber"

  Scenario: Glue instances are created per scenario
    Given the packaged state "ok"
    Then the packaged state is "ok"

  Scenario: State does not leak into the next scenario
    Then the packaged state is not initialized
