---
name: testing
description: Use when creating or reviewing tests, coverage, fixtures, or verification strategy for the Pokemon TCG TPI backend, frontend, or domain rules.
---

# Testing

Use this skill for test design and verification.

Global governance rules are centralized in `.opencode/AGENT-CONVENTIONS.md`.

Project expectations:
- Backend tests use JUnit 5 and Mockito.
- Coverage is measured with JaCoCo.
- Global coverage target is at least 80%.
- Critical components target at least 90%.

Critical backend components:
- `DeckValidator`
- `RuleValidator`
- `DamageCalculator`
- `StatusEffectManager`
- `VictoryConditionChecker`
- `TurnManager`

Testing principles:
- Test behavior over implementation details.
- Make tests readable as executable documentation.
- Use deterministic fixtures.
- Cover success, failure, and edge cases.
- Avoid testing framework plumbing unless it is the actual risk.

Backend verification:
- Run `mvn test` before closing backend work when Maven exists.
- If tests cannot run because the project is not initialized yet, state that clearly.

Frontend verification:
- Use Angular's configured test and lint commands once the frontend exists.
- Do not invent tooling before it is present.

Review checklist:
- Each important rule has at least one direct test.
- Regression tests exist for fixed bugs.
- Hidden information is tested where API or WebSocket output is involved.
- Test names explain the expected behavior.
