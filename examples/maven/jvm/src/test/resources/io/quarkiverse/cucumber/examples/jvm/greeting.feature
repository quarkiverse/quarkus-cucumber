Feature: Greeting

  Scenario Outline: The greeting service greets by name
    Given my name is "<name>"
    When the greeting service greets me
    Then the greeting is "<greeting>"

    Examples:
      | name  | greeting    |
      | Erika | Hello Erika |
      | Max   | Hello Max   |

  Scenario: The greeting endpoint greets by name
    Given my name is "Erika"
    When I call the greeting endpoint
    Then the endpoint answers "Hello Erika"
