---
trigger: always_on
description: Backend context (Spring Boot 4.1.2, Java 25, Gradle commands, structure, and project memory)
---

# Backend Context (`backend/`)

A reactive microservice built with Spring Boot 4.1.2 and Java 25, utilizing the Hexagonal Architecture (Ports & Adapters) pattern.

## Main Technologies

- **Spring Boot 4.1.2**: Core framework (Java 25, Gradle 9.9.3).
- **Project Reactor**: Non-blocking, reactive streams (WebFlux). Prefer non-blocking code using `Mono` and `Flux`.
- **MongoDB Reactive**: Primary data storage.
- **Spring Security (JWT)**: Authentication with HttpOnly cookies.
- **JavaMail (SMTP)**: Email OTP verification.
- **Lombok**: Reduced boilerplate.

## Key Commands

- **Run Application**: `./gradlew bootRun` (or `./backend/gradlew -p backend bootRun` from monorepo root)
- **Unit Tests**: `./gradlew test` (or `./backend/gradlew -p backend test` from monorepo root)
- **Build JAR**: `./gradlew build` (or `./backend/gradlew -p backend build` from monorepo root)

## Architecture Overview

- `domain`: Core business logic, pure Java entities, and domain exceptions (zero framework imports).
- `application`: Inbound/outbound ports, reactive use cases, and command/summary DTOs (no Spring/BSON imports).
- `infrastructure`: Framework-specific adapters (MongoDB, Security/JWT, SMTP Mail, Spring Bean configuration).
- `interfaces`: REST/WebFlux controllers, API request/response DTOs, and global exception handling.

## Project Memory (On-Demand)

For historical decisions, domain context, and backend-specific notes, read [project-memory.md](../project-memory.md) when needed.
