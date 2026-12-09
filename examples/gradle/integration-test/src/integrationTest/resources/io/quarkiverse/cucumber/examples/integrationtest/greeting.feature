Feature: Greeting of the packaged application

  Scenario Outline: The greeting endpoint greets by name
    Given my name is "<name>"
    When I call the greeting endpoint
    Then the endpoint answers "<greeting>"

    Examples:
      | name  | greeting    |
      | Erika | Hello Erika |
      | Max   | Hello Max   |
