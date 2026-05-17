---
name: backend-module
description: Use when designing or implementing a Java Spring Boot backend module, game engine component, persistence boundary, REST endpoint, or WebSocket backend feature for the Pokemon TCG TPI.
---

# Backend Module

Use this skill for backend module design and implementation in the Pokemon TCG TPI.

Before work:
- Read `AGENTS.md` and `.opencode/AGENT-CONVENTIONS.md`.
- Read the relevant docs in `docs/`.
- Identify the exact MVP priority item being addressed.
- Confirm the module boundary and its dependencies.

Required principles:
- Keep the game engine isolated from HTTP, WebSocket, Angular, and database details.
- Keep modules focused; do not create a giant game engine class.

Recommended module shape:
- Domain objects express game concepts.
- Application services coordinate use cases.
- Controllers and WebSocket handlers adapt transport input/output.
- Persistence adapters handle database details.
- Validators and resolvers hold rule-specific logic.

Testing expectations:
- Add tests for core rule behavior.
- Prefer pure unit tests for domain logic.
- Use integration tests only where framework or persistence behavior matters.
- Run `mvn test` before closing backend work when the backend exists.

Completion checklist:
- The module respects documented rules.
- Transport does not own game logic.
- Hidden information is filtered before leaving the backend.
- Tests cover success, failure, and boundary cases.
