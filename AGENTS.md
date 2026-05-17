# AGENTS.md — Guía global para agentes IA

## Proyecto

Este repositorio contiene el TPI de Programación III: una versión digital funcional de Pokémon TCG.

Stack obligatorio:
- Backend: Java 21 + Spring Boot 3.x + Maven
- Frontend: Angular 21+ + TypeScript estricto
- Base de datos: PostgreSQL
- Tiempo real: WebSockets
- Testing: JUnit 5, Mockito, JaCoCo
- API externa: pokemontcg.io v2, solo para caché local de cartas
- Documentación: Swagger/OpenAPI
- Workflow: Git/GitHub/GitFlow

## Gobernanza para agentes

Las reglas globales operativas para agentes y skills están centralizadas en:

- `.opencode/AGENT-CONVENTIONS.md`

## Principio central

El backend es la única fuente de verdad.

El frontend:
- muestra estado;
- envía intenciones de acción;
- no decide reglas;
- no modifica estado real sin confirmación del servidor.

## Documentos obligatorios

Antes de modificar código, leer los documentos relevantes:

- README.md
- docs/vision.md
- docs/requirements.md
- docs/domain-rules.md
- docs/architecture.md
- docs/api-spec.md
- docs/websocket-events.md
- docs/database-model.md

## Prioridad del MVP

Primero cumplir lo obligatorio:
1. Backend base
2. Modelo de cartas
3. Caché local de cartas
4. Deck Builder
5. Validación de mazos
6. Estado de partida
7. Setup y mulligan
8. Turnos
9. Acciones principales
10. Ataque y daño
11. Knockout
12. Condiciones especiales
13. Victoria/derrota
14. Persistencia
15. WebSockets
16. Frontend jugable
17. Testing y documentación final

No implementar al inicio:
- chat;
- ranking;
- JWT;
- animaciones;
- expansiones extra;
- Megaevolución;
- microservicios.

## Reglas de trabajo

Seguir `.opencode/AGENT-CONVENTIONS.md` y aplicar estas reglas junto con la documentación de `docs/`.

## Game Engine

El Game Engine debe estar aislado del transporte.

No debe depender de:
- REST controllers;
- WebSocket handlers;
- Angular;
- detalles de HTTP;
- detalles de base de datos.

Componentes esperados:
- GameEngine
- TurnManager
- RuleValidator
- AttackResolver
- DamageCalculator
- StatusEffectManager
- VictoryConditionChecker
- DeckValidator

## Testing

Prioridad alta de tests:
- DeckValidator
- RuleValidator
- DamageCalculator
- StatusEffectManager
- VictoryConditionChecker
- TurnManager

Cobertura esperada:
- Global: mínimo 80%
- Componentes críticos: mínimo 90%

Antes de cerrar una tarea backend, ejecutar:

```bash
mvn test
```

