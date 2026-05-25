---
name: deepjava-maven-workflow
description: Use when editing pom.xml files, adding dependencies, running or diagnosing Maven builds, choosing module test commands, or working with the deepJava multi-module Maven structure.
---

# deepJava Maven Workflow

Use this skill for Maven build, dependency, and verification tasks.

## Commands

- Single module with dependencies: `mvn -pl <module> -am clean test`
- Single test method: `mvn -Dtest=ClassName#methodName test`
- Current spring module from `learning/`: `mvn test -pl spring`
- Skip tests only when necessary: `mvn -DskipTests`; run tests before final delivery.

## Dependency Rules

- Check the parent POM and dependency management before adding versions.
- Do not duplicate versions already managed by Spring Boot BOM or parent POM.
- Keep JDK 21 assumptions unless the user changes the project baseline.

## Verification

- After code changes, run the smallest meaningful compile/test command.
- If tests fail, inspect first failure and avoid broad unrelated edits.
- Do not commit `target/`; it is build output and should stay ignored.

## Related Rules

Read `.qoder/rules/maven-workflow.md` for the original project rule.
