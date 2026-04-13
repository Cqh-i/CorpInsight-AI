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
| Domain Model  | Noun, no suffix   | `CompanySnapshot`          |
| Input DTO     | `*Input`          | `GenerateInput`            |
| Output DTO    | `*Output`         | `ErrorOutput`              |
| Transfer DTO  | `*DTO`            | `CustomerDTO`              |
| Exception     | `*Exception`      | `AIServiceException`       |
| Enum          | `*Enum`           | `ExportFormatEnum`         |

## API Response Format

- File downloads: return binary stream with `Content-Type` and `Content-Disposition` headers.
- Error responses: unified JSON `{ "code": "<bizCode>", "message": "<description>" }`.
  - `"000000"` = success (used when returning JSON, not file streams).
  - Business error codes use a 6-digit string (e.g., `"1xxxxx"` for validation errors, `"2xxxxx"` for AI service errors).
  - Define all codes as constants in `common/`. Do NOT hard-code code strings elsewhere.
  - Do NOT reuse HTTP status codes as business codes.
- HTTP status codes remain standard: `200` success, `400` bad request, `500` internal error.
- Use `@RestControllerAdvice` + `@ExceptionHandler` for global exception handling.

## Testing

- Test directory `src/test/java` mirrors `src/main/java` package structure.
- Test class naming: `{ClassName}Test.java`.
- Frameworks: JUnit 5 + Mockito.
- Run `mvn test` — all tests must pass before committing.

## JSON Library

- Use Gson (not Jackson) for JSON serialization / deserialization.

## No Magic Values

- Do NOT use raw literals with business meaning directly in code (magic strings / magic numbers).
- Define them as `static final` constants or enums, and reference from a central location.

## Configuration

- Use `application.properties` (not YAML).

## Traffic Logging

- All traffic entry points (`adapter/`) and exit points (`infra/`) are automatically logged via AOP aspect (`TrafficLoggingAspect`).
- The aspect logs: input parameters (`[IN]`), output result summary (`[OUT]`), and elapsed time in milliseconds.
- On exception: logs `[ERR]` with exception class name and elapsed time, then re-throws.
- Do NOT add manual entry/exit log statements in `adapter/` or `infra/` layers — the aspect handles this.
- Business-specific log statements (e.g., logging normalized values after validation) are allowed.
