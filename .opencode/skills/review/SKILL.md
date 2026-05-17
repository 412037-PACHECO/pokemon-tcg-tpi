---
name: review
description: Use when reviewing code, specs, architecture, API, WebSocket events, database design, tests, or agent configuration for the Pokemon TCG TPI.
---

# Review

Use this skill for strict project reviews.

Global governance lives in `.opencode/AGENT-CONVENTIONS.md` and must be applied.

Review priorities:
- Correctness against `README.md`, `AGENTS.md`, and `docs/`.
- Game engine remains isolated from transport and persistence details.
- MVP scope is respected.
- Tests cover critical behavior.

Review method:
- Start with findings ordered by severity.
- Include file and line references when possible.
- Explain the concrete risk, not just style preference.
- Separate blocking issues from improvements.
- If no findings are found, say so and mention residual testing gaps.

Severity guide:
- Critical: data loss, hidden information leak, invalid game outcome, security issue, or broken build.
- High: rule violation, backend/frontend authority inversion, persistence bug, or missing critical validation.
- Medium: maintainability risk, incomplete edge case, fragile test, or unclear API contract.
- Low: naming, formatting, minor documentation issue, or local cleanup.

Do not approve changes that violate documented specs, conventions, or security boundaries.
