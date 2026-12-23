# Auto-Pokemon

## Overview

Auto-Pokemon is a Java API testing project for practicing automated tests against
the [PokeAPI](https://pokeapi.co/). It includes service-level tests, REST Assured
HTTP tests, and WireMock-based CRUD examples.

## Technology Stack

- Java 26 and Maven
- TestNG 7 for test execution
- Retrofit 3 and OkHttp 5 for the application API client
- REST Assured 7 and JsonPath for HTTP testing and JSON assertions
- WireMock 3 for local HTTP stubs
- AssertJ for fluent assertions
- SLF4J for logging

## Requirements

- JDK 26
- Maven
- Git
- Internet access to run tests that call the live PokeAPI

## Getting Started

Clone the repository and run the test suite from the project directory:

```bash
git clone https://github.com/rogervalo/Auto-Pokemon.git
cd Auto-Pokemon
mvn test
```

Maven downloads the dependencies and runs the TestNG suite configured in
[`testng.xml`](./testng.xml).

## Tests

The configured suite includes:

- [`Tests.java`](./src/test/java/com/rogelio/mx/test/Tests.java): service-level
  checks for the Pokemon list, the first Pokemon (`spearow`), and contest types.
- [`TestResstAssured.java`](./src/test/java/com/rogelio/mx/test/TestResstAssured.java):
  the same three live API scenarios implemented with REST Assured, plus local
  WireMock examples for:
  - Listing Pokemon and looking them up by ID or name
  - Handling a missing Pokemon (`404 Not Found`)
  - Creating (`POST`), replacing (`PUT`), and partially updating (`PATCH`)
    resources
  - Deleting a resource (`DELETE`) and verifying it cannot be found afterward

The live PokeAPI tests require an internet connection. The WireMock CRUD tests
run against a local server and do not call the external API.

[`WireMockTestBase.java`](./src/test/java/com/rogelio/mx/test/WireMockTestBase.java)
starts WireMock on an available port, clears stubs before each test, and shuts
the server down after the test class completes.
[`mock-pokemon-data.json`](./src/test/resources/mock-pokemon-data.json) provides
the detailed Pokemon catalog used by the mock tests.
