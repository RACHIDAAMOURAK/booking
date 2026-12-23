# AGENTS.md

## Project
Spring Boot app to view, book and cancel campus rooms.

## Commands
- `.\mvnw.cmd verify` — run checks and tests.
- `.\mvnw.cmd spring-boot:run` — start the app.

## Rules
- Use Java 21, Thymeleaf, Spring Data JPA and H2.
- Use `jakarta.*` imports.
- Organise code by feature, not by layer.
- Use the terms defined in `GLOSSARY.md`.
- Write a failing test first.
- Run `.\mvnw.cmd verify` before every commit.
- Never delete or weaken a test without asking.
- Agent skill docs live in `docs/agents/`.
