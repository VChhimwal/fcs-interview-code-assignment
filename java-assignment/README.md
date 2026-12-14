# Java Code Assignment

This is a short code assignment that explores various aspects of software development, including API implementation, documentation, persistence layer handling, and testing.

## About the assignment

You will find the tasks of this assignment on [CODE_ASSIGNMENT](CODE_ASSIGNMENT.md) file

## About the code base

This is based on https://github.com/quarkusio/quarkus-quickstarts

### Requirements

To compile and run this demo you will need:

- JDK 17+

In addition, you will need either a PostgreSQL database, or Docker to run one.

### Configuring JDK 17+

Make sure that `JAVA_HOME` environment variables has been set, and that a JDK 17+ `java` command is on the path.

## Considerations and assumptions

1. **Store deletions are not sent to the legacy system.** `LegacyStoreManagerGateway` only supports create and update, so I would first confirm the expected behaviour with the owners of that system. If needed, a `StoreDeletedEvent` handled in `LegacyStoreSynchronizer` would fit the current design.
2. **Mapping between the API and the domain.** `WarehouseMapper` only covers a few fields, so I have mapped the fields manually. For larger domains, I would consider a library such as MapStruct.
3. **Only a replacement can reuse a business unit code.** The [briefing](../case-study/BRIEFING.md) uses the code to track the history of a business unit, so creating a warehouse with the code of an archived one is rejected. If reopening an archived business unit is needed, I would make it an explicit operation, so that unrelated histories are not mixed by accident.
4. **A replacement must stay in the same location.** The [briefing](../case-study/BRIEFING.md) describes "replace" as a new warehouse "in the same area", which keeps the history of that area consistent. Moving to another location means creating a warehouse with a new business unit code.
5. **A failed call to the legacy system is not retried.** For now, I have kept it simple: `LegacyStoreSynchronizer` listens for store events and calls the legacy system once the store is saved. If that call fails, the legacy system misses the change. Depending on how critical and failure-prone this call is, I would consider storing the events and retrying them (outbox pattern).
6. **Warehouse limits are not protected against simultaneous requests.** Two requests at the same moment could both pass the checks and together exceed the limits of a location. In production, I would consider a locking mechanism when creating or replacing warehouses.

## Building the demo

Execute the Maven build on the root of the project:

```sh
./mvnw package
```

**Docker 29 or newer:** add `-Dapi.version=1.44` to the Maven commands in this file, for example `./mvnw package -Dapi.version=1.44`. Docker 29 no longer accepts the older API version that Testcontainers asks for by default.

## Testing

Docker must be running, as the tests start their own PostgreSQL. To run all tests and check the coverage:

```sh
./mvnw verify
```

| Type | What it covers | Example |
|---|---|---|
| Unit tests (JUnit, Mockito) | Business rules, without a database | `ReplaceWarehouseUseCaseTest` |
| `@QuarkusTest` | Endpoints and queries with a real database, the legacy system is mocked | `WarehouseEndpointTest` |
| `@QuarkusIntegrationTest` | The packaged application | `WarehouseEndpointIT` |

The build fails if the line coverage (JaCoCo) is below 80%, without counting the generated API code. The report is in `target/site/jacoco/index.html`. GitHub Actions runs the same command for every pull request and every push to `main`.

## Running the demo

### Live coding with Quarkus

The Maven Quarkus plugin provides a development mode that supports
live coding. To try this out:

```sh
./mvnw quarkus:dev
```

In this mode you can make changes to the code and have the changes immediately applied, by just refreshing your browser.

    Hot reload works even when modifying your JPA entities.
    Try it! Even the database schema will be updated on the fly.

## (Optional) Run Quarkus in JVM mode

When you're done iterating in developer mode, you can run the application as a conventional jar file.

First compile it:

```sh
./mvnw package
```

Next we need to make sure you have a PostgreSQL instance running (Quarkus automatically starts one for dev and test mode). To set up a PostgreSQL database with Docker:

```sh
docker run -it --rm=true --name quarkus_test -e POSTGRES_USER=quarkus_test -e POSTGRES_PASSWORD=quarkus_test -e POSTGRES_DB=quarkus_test -p 15432:5432 postgres:13.3
```

Connection properties for the Agroal datasource are defined in the standard Quarkus configuration file,
`src/main/resources/application.properties`.

Then run it:

```sh
java -jar ./target/quarkus-app/quarkus-run.jar
```
    Have a look at how fast it boots.
    Or measure total native memory consumption...


## See the demo in your browser

Navigate to:

<http://localhost:8080/index.html>

Have fun, and join the team of contributors!

## Possible next steps

- Build and publish a Docker image after each merge to `main` (continuous delivery).
- Add GitHub Copilot reviews to the pull requests, next to the CI checks.
- Add a health check endpoint with `quarkus-smallrye-health`.

## Troubleshooting

Using **IntelliJ**, in case the generated code is not recognized and you have compilation failures, you may need to add `target/.../jaxrs` folder as "generated sources".