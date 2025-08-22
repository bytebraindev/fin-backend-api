# Repository Guidelines

## Project Structure & Modules
- `src/main/java/com/bytebrain/...`: application source (Quarkus, Java 21).
- `src/main/resources/application.properties`: runtime configuration.
- `src/test/java/...`: JUnit 5 tests; REST Assured examples present.
- `src/native-test/java/...`: Quarkus integration/native tests (`@QuarkusIntegrationTest`).
- `src/main/docker/`: Dockerfiles for JVM, legacy JAR, and native images.
- `build/`: Gradle outputs. Gradle wrapper and configuration live at repo root.

## Build, Test, and Dev
- `./gradlew quarkusDev`: run in dev mode with live reload at `http://localhost:8080` and Dev UI at `/q/dev`.
- `./gradlew test`: run unit tests (JUnit 5, REST Assured).
- `./gradlew build`: assemble runnable JAR under `build/quarkus-app/`.
- `./gradlew build -Dquarkus.package.jar.type=uber-jar`: build an über‑jar.
- `./gradlew build -Dquarkus.native.enabled=true [ -Dquarkus.native.container-build=true ]`: build a native executable; runs native/integration tests when applicable.

## Coding Style & Naming
- Language: Java 21; Quarkus with CDI and REST (`quarkus-rest`).
- Indentation: 4 spaces; no tabs. Keep lines ≤ 120 chars.
- Packages: use `com.bytebrain.<feature>`; place sources under `src/main/java` mirroring package names.
- Names: Classes `PascalCase`, methods/fields `camelCase`, constants `UPPER_SNAKE_CASE`.
- Imports: no wildcard imports; keep unused imports out. Prefer immutable data and constructor injection.

## Testing Guidelines
- Frameworks: JUnit 5 (`quarkus-junit5`), REST Assured for HTTP.
- Location: unit tests in `src/test/java`; native/integration tests in `src/native-test/java`.
- Naming: `*Test` for unit tests, `*IT` for integration/native tests.
- Run: `./gradlew test` (unit); native/integration covered during native builds. Aim for coverage of REST endpoints and error paths.

## Commit & PR Guidelines
- Commits: imperative mood and concise subjects (≤ 72 chars). Example: `auth: add refresh token rotation`.
- PRs: describe intent and scope, link issues, list notable changes, and include testing notes (e.g., curl examples). Attach screenshots for Dev UI or logs if relevant.
- Requirements: CI green, `./gradlew test` passes, and API changes reflected in `BACKEND.md`.

## Security & Config
- Configure via env vars in `application.properties` (see `BACKEND.md`): database URL, JWT secrets, token TTLs.
- Do not commit secrets; prefer container/env injection. Review CORS and rate limiting for `/auth/*`.

