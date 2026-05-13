---
name: deepjava-java-quality
description: Use when writing, modifying, debugging, testing, or reviewing Java code in deepJava. Applies Java 21 coding standards, TDD, JUnit 5, Mockito boundaries, debugging workflow, and review output conventions.
---

# deepJava Java Quality

Use this skill for Java implementation, tests, bug fixes, debugging, and code review.

## Implementation Rules

- Prefer immutable designs: `record`, constructor invariants, narrow mutable scopes.
- Return empty collections instead of `null`; use `Optional` mainly for return values.
- Public APIs should use explicit types and avoid raw types.
- Long parameter lists should become small request/config objects or builders.
- Do not swallow exceptions; domain failures should be explicit.
- Logs need diagnostic context and must not leak secrets or personal data.

## TDD Rules

1. Red: write a failing behavior test.
2. Green: implement the smallest passing code.
3. Refactor: improve naming and duplication while tests stay green.

Testing guidance:

- Use JUnit 5.
- Use parameterized tests for equivalent classes and boundaries.
- Mockito only for external boundaries: HTTP, DB, time, randomness, queues.
- Prefer state assertions over interaction assertions unless side effects are the contract.

## Debugging Rules

- Read assertions and stack traces first.
- Build the smallest reproduction before editing multiple places.
- For flaky/concurrent tests, inspect happens-before, shared state, clock/time dependencies, and thread pool lifecycle.

## Review Output

Lead with blocking issues, then suggestions, then optional improvements. Include file references and end with 1 to 3 priority fixes.

## Related Rules

Read details from `.codex/rules/` as needed:

- `java-coding-standards.md`
- `tdd-java.md`
- `debugging-java.md`
- `review.md`
