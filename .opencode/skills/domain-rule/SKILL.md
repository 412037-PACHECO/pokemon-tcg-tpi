---
name: domain-rule
description: Use when analyzing, changing, testing, or reviewing Pokemon TCG domain rules such as deck validation, setup, turns, attacks, damage, status effects, knockout, and victory conditions.
---

# Domain Rule

Use this skill when the task touches Pokemon TCG rules.

Before work:
- Read `AGENTS.md` and `.opencode/AGENT-CONVENTIONS.md`.
- Read `docs/domain-rules.md`.
- Read any related requirement, API, WebSocket, or architecture document.
- Identify whether the rule belongs to setup, deck validation, turn flow, actions, attacks, damage, knockout, status effects, or victory conditions.

Rule handling:
- Do not invent rules that are absent from the documentation.
- If a rule is ambiguous, ask for clarification.
- Keep domain rules in the backend.
- Make hidden information explicit in the model and filtered in outputs.

Implementation guidance:
- Prefer small rule-focused classes.
- Keep calculations deterministic.
- Separate validation from state mutation when practical.
- Represent invalid actions as explicit failures, not silent no-ops.

Testing guidance:
- Each rule needs positive and negative cases.
- Boundary cases matter: empty decks, prize edge cases, zero HP, simultaneous effects, invalid turn actions, and hidden-card visibility.
- Test the rule at the lowest practical level.

Review checklist:
- The rule matches `docs/domain-rules.md`.
- The frontend cannot bypass the rule.
- Invalid actions are rejected by the backend.
- WebSocket/API outputs do not reveal hidden state.
