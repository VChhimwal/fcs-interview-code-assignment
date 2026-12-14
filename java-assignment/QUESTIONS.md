# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
I would not refactor working code only to follow a more elegant architecture. Different styles in
one code base are fine, as long as there is a clear rule for when to use which: hexagonal for
modules with business rules, and a plain repository for simple CRUD.

Before refactoring, I would look for real pain points:
- Does the structure cause bugs? In Store it did: the endpoint contained the queries, the
  transaction and the call to the legacy system, which ran before the commit. I fixed this by moving
  that call out with events.
- Can the rules be tested without a database or other resources? In Warehouse they can, because the
  repository is behind an interface (port), so each rule has a fast unit test. In Store even a
  simple check, such as a missing name, needs the application and a database.
- Is the code hard to change or to follow, especially for new team members? Product and Store are
  still small enough to read in a few minutes.

So my choice would be:
- Product (repository used by the endpoint): leave it. It is simple CRUD, and extra layers would
  only add code.
- Store (active record): move it to a repository like Product when someone works on it next, so that
  there are two styles instead of three. The legacy system is already kept out of the endpoint. I
  would also put it behind an interface (port), so that it can be replaced without touching the
  rest.
- Warehouse (repository behind a port): keep it, and use this style for new modules with business
  rules. For example, the limits on which warehouses can supply a product to a store (bonus
  assignment) belong to neither Product nor Store, but to the link between them, so I would build
  that as a new fulfilment module.

I would also compare the benefits with the effort, and check that there are enough tests to refactor
safely.

The structure also needs to be protected. This is a monolith that can grow to more modules. Having
worked with hexagonal architecture in a similar setup, I have seen that when several teams work in
the same repository, you cannot rely only on every developer to keep the dependencies correct. I
would add guardrails with ArchUnit: tests that fail the build when the architecture guidelines are
not followed, for example when the domain depends on an adapter, or when a module uses the internal
classes of another module. This protects the architecture over time.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
OpenAPI first (Warehouse):
Pros:
- The contract is agreed before the code, so other teams can review it and start building against
  it.
- The documentation and the code stay in line, because the interface is generated from the spec.
- Breaking changes are easy to spot in a review of the yaml file.
Cons:
- More setup, and less control over the generated code. For example, the generated method returns a
  Warehouse instead of a Response, so I had to set the 201 status in a separate way.
- The generated classes need to be mapped to the domain.

Code first (Product and Store):
Pros:
- Quick to write and easy to follow, with full control over the endpoint.
- No generated code and fewer tools to learn.
- The spec can be generated from the code (Swagger), so the documentation follows every change.
Cons:
- The contract follows the implementation, so consumers only see it once the code is written.
- It is easier to break consumers by accident, for example by renaming a field. Product and Store
  also return the database entity in the examples here, so a change in the table can change the API.

I have worked with both. My choice would be OpenAPI first for APIs that are used by other teams or
systems, because there the contract matters most. Code first with a generated spec is fine for small
or internal APIs. In this code base, I would keep Product and Store code first, with a spec
generated from the code, because the extra setup and mapping are not worth it for such small APIs. I
would move them to OpenAPI first once other teams start using them.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
I would put the most tests where a mistake costs the most, which here is the business rules:

1. Unit tests for the rules, such as the warehouse limits, stock matching and location lookup. They
   run in milliseconds without a database, so every rule can have positive, negative and edge cases.
2. Endpoint tests (@QuarkusTest) with a real PostgreSQL. They cover what unit tests cannot: status
   codes, queries, unique constraints, and that the legacy system is only called after the commit.
   The legacy system is mocked.
3. A few integration tests (@QuarkusIntegrationTest) that only check that the packaged application
   starts and works.

With limited time, I would cover the rules and the main success and error case of each endpoint
first. I would not spend time on getters or generated code.

To keep the tests effective over time:
- All tests run in CI on every pull request, and the build fails if the coverage drops below a
  predefined threshold.
- Every bug fix starts with a test that reproduces the bug.
- Coverage only shows which lines ran, not whether the results were checked, so I would also look at
  the assertions in code reviews.

In production, I would strengthen the CI/CD quality gates with architecture rules (ArchUnit), Snyk
and SonarQube checks, and mutation testing (PIT). Mutation testing is slow, and integration tests
are slower and need more resources, as they start the whole application and a database. So I would
keep the integration tests few, and run mutation testing on a schedule or only for the business
rules.
```