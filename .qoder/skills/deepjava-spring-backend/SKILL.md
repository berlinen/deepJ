---
name: deepjava-spring-backend
description: Use when implementing or reviewing Spring Boot backend code under projects/** or Spring learning code involving MVC, transactions, security, DTOs, validation, persistence boundaries, idempotency, rate limiting, audit logs, or backend security.
---

# deepJava Spring Backend

Use this skill for Spring Boot project work, especially `projects/**` and Spring MVC/Security learning tasks.

## Layering

- Controller handles routing, request validation, DTO input/output, and delegates to services.
- Service owns business rules and transaction boundaries.
- `@Transactional` belongs on service methods, with the smallest practical scope.
- Repository/Mapper handles persistence and query details only.

## Web API

- Use unified response and error models.
- Validate and length-limit external input.
- Do not expose Entity directly as API response when DTOs are needed.
- Sensitive endpoints should consider idempotency, rate limiting, and audit logging.

## Security Baseline

- Distinguish authentication from authorization.
- Enforce resource permissions on the server side.
- Use parameterized SQL; never concatenate user input into SQL or commands.
- Hash passwords with a dedicated algorithm and salt strategy.
- Never commit secrets; use env vars or configuration center.
- Mask tokens, phone numbers, passwords, and identity numbers in logs/errors.

## Testability

- Abstract external clients, clocks, random sources, and queues behind interfaces.
- Use MockMvc for MVC contracts and Mockito/`@MockBean` for boundaries.

## Related Rules

Read details from `.qoder/rules/` as needed:

- `spring-boot-projects.md`
- `security-backend.md`
- `tdd-java.md`
- `review.md`
