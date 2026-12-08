---
trigger: always_on
description: Testing policy for the backend (Java 25 / Spring Boot 4.1.2)
---

# Rule: Backend Testing Policy (Java)

This rule applies to all agent work on the project's backend (Java 25, Spring Boot 4.1.2, WebFlux, Reactive MongoDB, JavaMail).

## 0. Spring Boot 4.1.2 Testing Conventions

- Run tests with `./gradlew test` (or `./backend/gradlew -p backend test` from monorepo root).
- For WebFlux controller tests, use `@WebFluxTest` from `org.springframework.boot.webflux.test.autoconfigure.WebFluxTest` (requires `spring-boot-starter-webflux-test`) and `@MockitoBean` from `org.springframework.test.context.bean.override.mockito.MockitoBean` (**never** `@MockBean`, removed in Spring Boot 4).
- Unit tests for `domain` and `application` must run without starting the Spring context (JUnit + Mockito + `StepVerifier`).
- Always keep `ArchitectureDependencyTest` green to guarantee zero layer dependency violations.

## 1. Implementing a New Feature

- Write the corresponding test cases **in the same change**, never as a follow-up task. Never deliver feature code without its tests.
- Minimum expected coverage per feature:
  - Happy path.
  - At least one boundary or edge case (e.g., zero values, negatives, nulls, empty lists).
  - At least one expected error case (e.g., invalid input, resource not found, external dependency failure such as Mongo/Redis/Mailgun).
- If the feature involves monetary amounts: always use `BigDecimal`, never `double`/`float`. Include a dedicated test validating decimal precision and rounding.
- If the feature involves concurrency or modifies a balance: include a test validating concurrent access behavior, or explicitly document the concurrency assumption being made.
- Before marking the feature as complete, run the full test suite of the affected module (not just the new tests) to confirm nothing existing broke.
- When finishing, explicitly report:
  - Which test cases were added and what they cover.
  - What assumptions were made and which cases are NOT covered yet.

## 2. Fixing a Bug

- Before touching production code: identify and run existing test cases related to the affected area.
- If no test reproduces the reported bug, write one first (it must fail against the current code, confirming it reproduces the issue) and then fix the code.
- After applying the fix, re-run:
  - The new test reproducing the bug (must pass).
  - The full test suite of the affected module (to rule out regressions).
- If any test fails after the fix, resolve it until the entire suite passes before reporting the fix as complete. Never mark a fix as done with failing tests.
- Report at the end: root cause of the bug, which test reproduces it, and what other areas were checked for similar impact.

## 3. General Quality Rules (apply equally to features and fixes)

- Never leave empty `catch` blocks or swallowed exceptions — always log the error or propagate it with context.
- Always validate endpoint inputs (never assume payloads are valid).
- Do not leave TODOs for pending error handling — error handling is part of "done", not an extra.
- If you took a shortcut or made an assumption to move faster, state it explicitly in your final response rather than leaving it implicit in the code.

## 4. Before Reporting Any Task as Complete

Final checklist the agent must confirm:
- [ ] New tests added (if applicable) and passing.
- [ ] Full module test suite executed and passing.
- [ ] Assumptions and limitations explicitly declared.
- [ ] No silent error handling or empty `catch` blocks.
- [ ] If money is involved: `BigDecimal` used properly.
