---
name: spring-boot-backend
description: Enforces Java 21 and Spring Boot backend engineering standards, including modular architecture, SOLID principles, REST API design, persistence, transaction management, concurrency, security, performance, and testing. Use when creating, modifying, reviewing, or refactoring backend code, including controllers, services, repositories, DTOs, entities, database migrations, and integrations.
---

# Spring Boot Backend Engineering Standards

Follow these standards whenever creating, modifying, reviewing, or refactoring backend code in this project.

The goal is to produce maintainable, secure, reliable, and production-ready backend applications rather than simply generating code that compiles.

Always inspect the existing project structure, dependencies, conventions, and business requirements before making implementation decisions. Prefer consistency with established project conventions unless there is a clear technical reason to improve them.

# 1. Architecture & Modular Design

## Layered Architecture

Follow a clear separation of responsibilities:

`Controller → Service → Repository`

- **Controller:** Handles HTTP requests, input validation, response status codes, and delegates business operations to services.
- **Service:** Implements business logic, coordinates operations, and defines transaction boundaries.
- **Repository:** Handles database access and persistence operations.
- **Mapper:** Converts between entities, DTOs, and other representations when necessary.

Rules:

- Controllers must never inject or directly access repositories.
- Business logic must not live inside controllers or repositories.
- Repositories must not contain business workflows.
- Avoid exposing persistence entities outside their intended domain boundaries.
- Keep services focused on specific business capabilities.
- Avoid circular dependencies between layers or modules.
- Do not introduce unnecessary abstraction layers.

## Modular Design

Organize the application around business domains and capabilities rather than creating one large package for every technical layer.

For example:

```text
com.example.application
├── user
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
├── product
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
├── order
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
└── shared
    ├── exception
    ├── configuration
    └── security
```

- Keep domain-specific components inside their respective modules.
- Avoid making repositories and internal implementation details public APIs between modules.
- Expose module functionality through services or clearly defined interfaces.
- Use package-private visibility for internal classes and mappers where practical.
- Avoid coupling unrelated domains through direct entity manipulation.
- Do not split a modular monolith into microservices without a justified business or technical requirement.

# 2. Java 21 Coding Standards

Use Java 21 features appropriately while prioritizing readability and maintainability.

- Prefer immutable objects where practical.
- Use Java records for simple immutable DTOs and data carriers.
- Use `var` only when the inferred type is obvious.
- Use enums instead of string constants for fixed sets of values.
- Use `Optional` primarily for return values where absence is a meaningful result. Avoid using it indiscriminately for fields and method parameters.
- Prefer `List.of()`, `Map.of()`, and other immutable collections when appropriate.
- Use the Stream API when it improves readability, not simply to avoid loops.
- Use `BigDecimal` for monetary values and decimal calculations requiring precision.
- Avoid unnecessary inheritance. Prefer composition when appropriate.
- Use meaningful names that communicate business intent.
- Avoid magic numbers and unexplained string literals.
- Avoid duplicated business logic.
- Handle exceptions explicitly and avoid swallowing errors.
- Do not create unnecessary utility classes or generic abstractions.

## Dependency Injection

- Always prefer constructor-based dependency injection.
- Never use field injection with `@Autowired`.
- Use explicit constructors or Lombok's `@RequiredArgsConstructor` when Lombok is already part of the project.
- Inject only the dependencies actually required by a component.
- Avoid service-to-service circular dependencies.
- Do not introduce Lombok solely for convenience without considering existing project conventions.

# 3. SOLID & Clean Code Principles

Apply SOLID principles when designing and modifying backend components.

- **Single Responsibility Principle:** Each class should have one clear responsibility.
- **Open/Closed Principle:** Extend behavior through suitable abstractions and composition rather than repeatedly modifying stable code.
- **Liskov Substitution Principle:** Subtypes must preserve the expected behavior of their parent abstractions.
- **Interface Segregation Principle:** Prefer small, focused interfaces over large interfaces with unrelated operations.
- **Dependency Inversion Principle:** High-level business logic should not depend directly on low-level implementation details when meaningful abstractions are needed.

Additional guidelines:

- Avoid god classes and excessively large service methods.
- Separate business rules from infrastructure concerns.
- Prefer composition over inheritance.
- Use design patterns when they solve an actual problem.
- Do not apply design patterns merely for the sake of using them.
- Avoid interfaces for every service automatically. Introduce interfaces when they provide useful abstraction, multiple implementations, or meaningful boundaries.
- Keep methods small enough to understand and test.
- Make invalid states difficult to represent where practical.

# 4. Spring Boot & Application Configuration

- Follow the Spring Boot version and dependency conventions already established by the project.
- Do not upgrade Spring Boot or major dependencies without an explicit requirement or a justified compatibility reason.
- Use Spring-managed components appropriately (`@Service`, `@Repository`, `@Component`, `@Configuration`).
- Keep configuration separate from business logic.
- Use `@ConfigurationProperties` for structured application configuration.
- Never hardcode credentials, API keys, tokens, or environment-specific configuration.
- Use environment variables or an appropriate secrets-management mechanism.
- Maintain separate configuration profiles when necessary, such as `dev`, `test`, and `prod`.
- Avoid unnecessary `@SpringBootApplication` component scanning across unrelated packages.
- Avoid creating application-wide singleton state that can be modified unpredictably.
- Use application events only when they provide meaningful decoupling.
- Avoid hiding important business workflows inside Spring event listeners.

# 5. REST API Design & Error Handling

## REST API Design

- Design APIs around resources and business capabilities.
- Use appropriate HTTP methods:
  - `GET` for retrieving resources.
  - `POST` for creating resources or executing operations where appropriate.
  - `PUT` for replacing resources.
  - `PATCH` for partial updates.
  - `DELETE` for removing resources.
- Use meaningful and consistent endpoint names.
- Use appropriate HTTP status codes.
- Return `201 Created` when successfully creating a resource, preferably with a `Location` header.
- Return `204 No Content` when an operation succeeds without requiring a response body.
- Return `404 Not Found` when a requested resource does not exist.
- Return `400 Bad Request` for invalid request data.
- Return `401 Unauthorized` for missing or invalid authentication.
- Return `403 Forbidden` when the caller lacks permission.
- Return `409 Conflict` when an operation conflicts with existing resource state.
- Use `ResponseEntity<T>` when explicit response status codes or headers are needed. Do not wrap every response in `ResponseEntity` unnecessarily.
- Use consistent response formats across the API.

## DTOs & Validation

- Never expose JPA entities directly through REST endpoints.
- Use Java records for immutable request and response DTOs where appropriate.
- Map DTOs to entities and entities to DTOs explicitly.
- Validate incoming requests using `@Valid` and Jakarta Bean Validation.
- Use appropriate constraints such as:
  - `@NotNull`
  - `@NotBlank`
  - `@NotEmpty`
  - `@Positive`
  - `@PositiveOrZero`
  - `@Size`
  - `@Email`
  - `@DecimalMin`
- Apply class-level custom validation when validation rules involve multiple fields.
- Never rely exclusively on frontend validation.
- Do not expose internal database identifiers or sensitive entity fields unless the API requires them.

## Pagination, Sorting & Filtering

- Use pagination for endpoints that return potentially large collections.
- Prefer Spring Data `Pageable` where appropriate.
- Validate page sizes and sorting fields.
- Avoid unbounded database queries.
- Use filtering and sorting parameters consistently.
- Consider `Slice` instead of `Page` when total-count information is unnecessary.
- For large datasets or high-volume APIs, consider cursor-based pagination when offset pagination becomes inefficient.

## Centralized Error Handling

- Use `@RestControllerAdvice` for centralized exception handling.
- Represent API errors using Spring's `ProblemDetail`, following RFC 9457.
- Create meaningful custom exceptions for expected business failures.
- Avoid exposing stack traces, internal SQL errors, implementation details, or sensitive information in API responses.
- Log unexpected exceptions with sufficient diagnostic context.
- Do not use exceptions as the normal mechanism for controlling expected application workflows.
- Distinguish between validation errors, business rule violations, missing resources, and unexpected system failures.

# 6. Database Engineering & JPA

## Entity Design

- Use JPA entities strictly for persistence.
- Define appropriate primary keys and relationships.
- Use `FetchType.LAZY` for relationships unless eager loading is explicitly justified.
- Remember that `@ManyToOne` and `@OneToOne` default to eager fetching in JPA.
- Avoid unnecessary bidirectional relationships.
- Avoid blindly using `CascadeType.ALL`.
- Define cascade operations based on actual ownership and lifecycle requirements.
- Use appropriate `orphanRemoval` behavior only when it matches the domain model.
- Avoid exposing entity relationships directly through API responses.
- Be careful with Lombok `@Data` on entities because generated `equals`, `hashCode`, and `toString` methods can cause relationship recursion and unintended lazy loading.
- Use explicit column definitions and constraints when necessary.

## Query Optimization

- Avoid N+1 query problems.
- Use `JOIN FETCH`, `@EntityGraph`, projections, or dedicated queries when appropriate.
- Do not fetch entire entities when only a subset of fields is required.
- Avoid executing database queries inside loops when a bulk query can accomplish the same operation.
- Use pagination when retrieving large datasets.
- Monitor generated SQL when investigating performance issues.
- Avoid unnecessary eager loading and over-fetching.
- Do not assume that a single SQL query is always better than multiple queries. Consider the size and cardinality of the returned data.

## Database Integrity

- Enforce data integrity at the database level, not only in Java.
- Use appropriate constraints:
  - `NOT NULL`
  - `UNIQUE`
  - `CHECK`
  - `FOREIGN KEY`
- Add indexes based on actual query patterns and access paths.
- Consider composite indexes when queries filter or sort using multiple columns.
- Pay attention to column order in composite indexes.
- Avoid creating indexes without considering write overhead and storage costs.
- Use database-level constraints to protect against concurrent operations and application-level race conditions.

## Schema Management

- Manage all schema changes through versioned Flyway migrations.
- Store migrations under:

`src/main/resources/db/migration/V{N}__{description}.sql`

- Never rely on Hibernate schema auto-update in production.
- Do not manually alter production schemas outside the migration process.
- Ensure migrations are repeatable in the intended deployment workflow.
- Consider backward compatibility when changing schemas in applications that may have multiple deployed versions.
- Do not modify previously applied migrations in production environments. Create new migrations instead.

# 7. Transactions & Concurrency

## Transaction Management

- Define transaction boundaries primarily at the service layer.
- Use `@Transactional` for operations that require atomic database changes.
- Use `@Transactional(readOnly = true)` for read-only operations where appropriate.
- Avoid unnecessarily long-running transactions.
- Do not keep database transactions open while performing slow external API calls.
- Understand Spring's transaction proxy behavior, including the limitations of self-invocation.
- Avoid unexpected transaction boundaries between methods.
- Understand rollback behavior for checked and unchecked exceptions before customizing it.
- Ensure multiple database operations that form one business operation are handled within the appropriate transaction.

## Concurrency & Data Consistency

- Identify operations that can be executed concurrently and evaluate their consistency requirements.
- Use optimistic locking with `@Version` when concurrent updates may conflict.
- Use pessimistic locking only when justified by the business operation and contention characteristics.
- Do not assume that checking whether a record exists before inserting it prevents concurrent duplicate inserts.
- Use database constraints such as `UNIQUE` to enforce critical uniqueness requirements.
- Handle optimistic locking failures and constraint violations explicitly.
- Understand transaction isolation levels and their effects on concurrent transactions.
- Consider race conditions, lost updates, dirty reads, non-repeatable reads, and phantom reads when designing critical workflows.
- Use atomic database operations when they provide a safer alternative to read-modify-write logic.
- Ensure retryable operations are designed to handle duplicate execution safely.

## Idempotency

- Design operations that may be retried by clients, gateways, or message brokers to be idempotent where required.
- Use idempotency keys for operations where duplicate execution could cause significant business consequences, such as payment or order creation.
- Enforce uniqueness at the database level when appropriate.
- Do not assume that network requests or message delivery happen exactly once.

# 8. Monetary Precision & Business Calculations

- Always use `BigDecimal` for prices, rates, monetary amounts, and precision-sensitive decimal calculations.
- Never use `double` or `float` for financial calculations.
- Avoid constructing monetary values from floating-point numbers.
- Prefer `BigDecimal.valueOf()` or string-based construction.
- Define the required scale and rounding mode explicitly when performing calculations that require rounding.
- Do not introduce arbitrary rounding at intermediate calculation steps.
- Define monetary precision and rounding rules based on business requirements.
- Map monetary values to appropriate database `NUMERIC` or `DECIMAL` columns with suitable precision and scale.
- Keep financial business rules separate from persistence and presentation logic.
- Validate currency and monetary constraints where relevant.

Example:

```java
BigDecimal price = new BigDecimal("125.50");
BigDecimal taxRate = new BigDecimal("0.14");

BigDecimal tax = price.multiply(taxRate);

BigDecimal total = price.add(tax)
        .setScale(2, RoundingMode.HALF_UP);
```

Never assume a rounding policy without understanding the business requirement.

# 9. Security & Authentication

- Use Spring Security for authentication and authorization.
- Prefer established security mechanisms rather than implementing authentication manually.
- Use appropriate password-hashing mechanisms such as BCrypt or Argon2 through Spring Security's `PasswordEncoder`.
- Never store plaintext passwords.
- Never hardcode secrets, credentials, private keys, or tokens.
- Never log passwords, access tokens, refresh tokens, or sensitive personal information.
- Enforce authorization independently of frontend restrictions.
- Validate resource ownership and permissions before allowing access to protected resources.
- Use method-level authorization such as `@PreAuthorize` where appropriate.
- Configure CORS explicitly according to the application's requirements.
- Apply appropriate CSRF protection based on the authentication mechanism and client architecture.
- Validate and sanitize untrusted inputs according to their intended use.
- Avoid exposing sensitive internal information through exceptions or API responses.
- Follow secure defaults for authentication, session management, and token handling.
- Use HTTPS in production environments.

For JWT and OAuth2 implementations, follow the established Spring Security mechanisms and avoid writing custom token-validation logic unless there is a clear requirement.

# 10. Testing Strategy

Write tests that verify actual application behavior and business requirements.

## Unit Testing

- Use JUnit 5 for unit tests.
- Use Mockito when isolation from external dependencies is necessary.
- Use `@ExtendWith(MockitoExtension.class)` for Mockito-based unit tests.
- Unit test business logic independently of the Spring application context.
- Test important success cases, validation failures, edge cases, and exception scenarios.
- Avoid mocking the functionality being tested.
- Avoid excessive mocking that makes tests tightly coupled to implementation details.
- Prefer testing observable behavior and business outcomes.

## Repository & Persistence Testing

- Use `@DataJpaTest` for focused JPA and repository tests.
- Verify custom queries, entity relationships, constraints, and persistence behavior.
- Use Testcontainers when integration tests require a real database or infrastructure dependency.
- Prefer testing with the same database engine used in production when database-specific behavior matters.
- Test transaction-sensitive and concurrency-sensitive operations where relevant.

## Integration Testing

- Use `@SpringBootTest` for integration tests that require the complete Spring application context.
- Use `MockMvc` or `WebTestClient` according to the application's web stack.
- Verify HTTP status codes, response bodies, validation behavior, and error handling.
- Test authentication and authorization boundaries.
- Avoid relying exclusively on mocked repositories for tests that need to validate actual persistence behavior.

## General Testing Rules

- Follow the Arrange, Act, Assert pattern.
- Use descriptive test names that explain the expected behavior.
- Keep tests independent and repeatable.
- Avoid sharing mutable state between tests.
- Do not weaken application behavior simply to make tests pass.
- Run the relevant tests after every meaningful implementation change.

# 11. Performance & Scalability

- Avoid premature optimization, but consider performance implications during design.
- Identify expensive database operations and unnecessary network calls.
- Avoid N+1 queries and excessive entity loading.
- Use pagination and projections where appropriate.
- Use caching only when there is a clear benefit and a defined invalidation strategy.
- Consider Redis for appropriate caching, distributed coordination, or other justified use cases.
- Avoid caching frequently changing data without a consistency strategy.
- Use asynchronous processing for operations that do not need to block the original request.
- Use message brokers when asynchronous communication or decoupling is justified.
- Avoid creating threads manually when managed execution facilities are more appropriate.
- Consider connection pool sizing and database connection usage under load.
- Avoid unbounded collections, large payloads, and unnecessary object creation.
- Monitor application behavior before making significant performance changes.

# 12. Logging & Observability

- Use SLF4J with an appropriate logging implementation.
- Prefer structured and meaningful log messages.
- Use appropriate log levels:
  - `ERROR` for failures requiring attention.
  - `WARN` for unexpected but recoverable situations.
  - `INFO` for important application events.
  - `DEBUG` for diagnostic information.
- Avoid excessive logging inside frequently executed loops.
- Never log secrets, passwords, authentication tokens, or sensitive personal data.
- Include useful context such as correlation IDs when available.
- Avoid logging the same exception repeatedly across multiple layers.
- Prefer centralized exception logging instead of scattering duplicate logs.
- Use Spring Boot Actuator and health indicators where appropriate.
- Consider metrics and distributed tracing when the application requires operational visibility.

# 13. External Integrations & Messaging

- Keep external API integrations behind dedicated client or adapter components.
- Avoid placing HTTP client logic directly inside controllers or core business logic.
- Configure connection and response timeouts explicitly.
- Handle external service failures gracefully.
- Do not assume that remote services are always available.
- Implement retry mechanisms only for operations that are safe to retry.
- Use exponential backoff and sensible retry limits when appropriate.
- Avoid retrying non-idempotent operations without a safe deduplication mechanism.
- Use message brokers such as RabbitMQ or Kafka when asynchronous processing is justified.
- Handle duplicate message delivery and failed message processing.
- Keep message consumers idempotent where possible.
- Consider transactional outbox patterns when reliable database-to-message publication is required.

# 14. Development & Implementation Workflow

Before implementing any feature or modifying existing functionality:

1. Inspect the existing project structure and conventions.
2. Read the relevant classes, configurations, tests, and database migrations.
3. Understand the business requirements and expected behavior.
4. Identify affected modules and their dependencies.
5. Check whether existing components or utilities can be reused.
6. Identify potential database, transaction, security, and performance implications.
7. For complex changes, outline a short implementation plan before modifying code.

During implementation:

- Follow existing project conventions.
- Make focused changes rather than rewriting unrelated code.
- Avoid unnecessary dependencies.
- Avoid introducing abstractions without a clear benefit.
- Preserve existing functionality unless the requirement explicitly changes it.
- Do not assume unspecified business requirements.
- Do not silently change API contracts or database behavior.
- Do not generate placeholder implementations or empty methods when real functionality is required.
- Do not claim functionality is implemented unless the corresponding code exists.

After implementation:

1. Run the relevant unit and integration tests.
2. Run the project build using its existing Maven or Gradle configuration.
3. Check compilation errors and test failures.
4. Review transaction boundaries and database implications.
5. Review security and validation requirements.
6. Check for unnecessary code, duplicated logic, and unrelated modifications.
7. Report the files changed and summarize important implementation decisions.
8. Explicitly mention tests that could not be executed and any remaining limitations.

# 15. General Decision-Making Principles

When multiple implementations are possible:

- Prefer the simplest design that satisfies the actual requirements.
- Prefer established Java and Spring Boot conventions over unnecessary custom frameworks.
- Prefer maintainability and correctness over clever or overly abstract solutions.
- Prioritize data integrity and business correctness over convenience.
- Consider failure scenarios, retries, and concurrent requests.
- Avoid premature microservice architecture, excessive design patterns, and unnecessary infrastructure.
- Do not introduce technologies such as Redis, Kafka, or additional frameworks unless there is a justified requirement.
- Explain significant architectural decisions when they affect maintainability, scalability, or data consistency.

**Primary objective:** Generate backend code that is understandable, testable, secure, transactionally correct, and maintainable by another software engineer. Never prioritize generating more code over generating correct code.