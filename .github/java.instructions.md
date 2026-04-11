---
applyTo: "**/*.java"
---

# Java / Spring Boot Coding Standards

## Package Structure

```
src/main/java/com/corpinsight
├── adapter/              # Inbound traffic (external → app)
│   ├── controller/       # HTTP request handlers
│   ├── jobs/             # Scheduled tasks
│   ├── listener/         # Event listeners
│   └── websocket/        # WebSocket handlers
├── common/               # Shared utilities, configs, constants
├── model/                # Data models / DTOs
├── service/              # Core business logic
└── infra/                # Outbound traffic & infrastructure (app → external)
    ├── cache/            # Caching (Redis, etc.)
    └── dal/              # Data access layer (DAO, Mapper, Repository)
```

## Naming Conventions

| Category      | Rule              | Example                    |
|---------------|-------------------|----------------------------|
| Class         | PascalCase + role suffix | `CompanyController`, `AIService` |
| Method / Var  | camelCase         | `generateSnapshot`, `companyName` |
| Constant      | UPPER_SNAKE_CASE  | `MAX_RETRY_COUNT`          |
| Package       | all lowercase     | `com.corpinsight.service`  |
| Controller    | `*Controller`     | `CompanyController`        |
| Service       | `*Service`        | `AIService`                |
| Model / DTO   | Noun, no suffix   | `CompanySnapshot`          |
| Exception     | `*Exception`      | `AIServiceException`       |

## API Response Format

- File downloads: return binary stream with `Content-Type` and `Content-Disposition` headers.
- Error responses: unified JSON `{ "code": <httpStatus>, "message": "<description>" }`.
- HTTP status codes: `400` for validation errors, `500` for server errors.
- Use `@RestControllerAdvice` + `@ExceptionHandler` for global exception handling.

## Testing

- Test directory `src/test/java` mirrors `src/main/java` package structure.
- Test class naming: `{ClassName}Test.java`.
- Frameworks: JUnit 5 + Mockito.
- Run `mvn test` — all tests must pass before committing.

## JSON Library

- Use Gson (not Jackson) for JSON serialization / deserialization.

## Configuration

- Use `application.properties` (not YAML).
