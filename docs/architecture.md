# docs/architecture.md — Arquitectura del Sistema

## 1. Principios Arquitectónicos

1. **Backend como única fuente de verdad:** toda lógica de juego vive en el servidor
2. **Game Engine aislado del transporte:** el motor de juego no tiene dependencias de Spring MVC, WebSocket o HTTP
3. **Modularidad:** cada componente del Game Engine tiene una responsabilidad única y puede testearse de forma independiente
4. **Inversión de dependencias:** el Game Engine depende de abstracciones, no de implementaciones concretas de persistencia o notificación

---

## 2. Capas del Backend

```
┌─────────────────────────────────────────────────────┐
│  Transport Layer (API REST + WebSocket)             │
│  Controllers REST   │   WebSocket Message Handlers  │
└────────────────────────────────┬────────────────────┘
                                 │ llamadas a
┌────────────────────────────────┴────────────────────┐
│  Application Service Layer                          │
│  GameService  │  DeckService  │  CardService        │
└────────────────────────────────┬────────────────────┘
                                 │ delega lógica a
┌────────────────────────────────┴────────────────────┐
│  GAME ENGINE (Facade + Domain)                      │
│  GameEngine (Facade)                                │
│    ├── TurnManager                                  │
│    ├── RuleValidator                                │
│    ├── AttackResolver                               │
│    │     └── (Chain of Responsibility: 7 pasos)     │
│    ├── DamageCalculator                             │
│    ├── StatusEffectManager                          │
│    └── VictoryConditionChecker                      │
└────────────────────────────────┬────────────────────┘
                                 │ persiste con
┌────────────────────────────────┴────────────────────┐
│  Repository Layer (Spring Data JPA)                 │
│  GameRepository │ DeckRepository │ CardRepository   │
└────────────────────────────────┬────────────────────┘
                                 │
┌────────────────────────────────┴────────────────────┐
│  Infrastructure                                     │
│  PostgreSQL  │  pokemontcg.io API (solo card cache) │
└─────────────────────────────────────────────────────┘
```

---

## 3. Responsabilidades de Cada Componente del Game Engine

### `GameEngine` (Facade)
**Responsabilidad:** punto de entrada único al motor de juego. Expone una API interna simple al resto de la aplicación. Coordina los demás componentes.

**Métodos principales:**
- `setupGame(gameId)` → ejecuta el setup inicial
- `processPlayerAction(gameId, playerId, action)` → valida y ejecuta cualquier acción del jugador
- `getGameState(gameId)` → retorna el estado completo (para reconexión)

**Por qué Facade:** oculta la complejidad interna del motor. El `GameService` solo habla con `GameEngine`, no con los componentes internos.

---

### `TurnManager`
**Responsabilidad:** gestionar el ciclo de turnos, las transiciones entre fases y los flags del turno actual.

**Responsabilidades específicas:**
- Determinar qué fase es la actual
- Determinar si es legal transitar a la siguiente fase
- Avanzar la fase (DRAW → MAIN → ATTACK → BETWEEN_TURNS → DRAW del siguiente)
- Gestionar los flags de turno (`energyAttachedThisTurn`, `retreatedThisTurn`, etc.)
- Determinar qué acciones están disponibles en la fase actual para el jugador activo
- Detectar la condición de derrota por mazo vacío durante la fase DRAW

---

### `RuleValidator`
**Responsabilidad:** validar si una acción propuesta es legal según las reglas del juego. Solo responde sí/no + razón. No ejecuta la acción.

**Validaciones principales:**
- `canAttack(gameState, playerId, attackIndex)` → energía suficiente, fase correcta, no primer turno
- `canEvolve(gameState, playerId, benchIndex, cardTemplateId)` → turno de entrada, primer turno del jugador, nombre correcto
- `canAttachEnergy(gameState, playerId, targetIndex)` → no adjuntó energía este turno
- `canRetreat(gameState, playerId, targetBenchIndex)` → no retiró este turno, no Dormido/Paralizado, tiene Pokémon en Banca
- `canPlayTrainer(gameState, playerId, cardIndex)` → tipo de entrenador, límites por turno
- `canPlaceOnBench(gameState, playerId, cardIndex)` → es Básico, hay espacio en Banca

**Alta cobertura requerida:** ≥90% de cobertura de código en tests unitarios.

---

### `DamageCalculator`
**Responsabilidad:** calcular el daño final de un ataque dado el contexto completo.

**Input:** `DamageCalculationContext` (daño base, tipo del atacante, tipo del defensor, debilidad/resistencia del defensor, modificadores activos, etc.)

**Output:** `Integer` daño final (ya calculado con todos los modificadores)

**Secuencia interna:**
1. Aplicar daño base
2. Aplicar modificadores del atacante
3. Si daño == 0: retornar 0
4. Aplicar debilidad (×2)
5. Aplicar resistencia (−20, mínimo 0)
6. Aplicar modificadores del defensor

**Alta cobertura requerida:** ≥90% de cobertura en tests unitarios.

---

### `StatusEffectManager`
**Responsabilidad:** aplicar y gestionar las condiciones especiales. Ejecutar el procesamiento entre turnos.

**Métodos:**
- `applyCondition(pokemon, condition)` → aplica la condición respetando incompatibilidades
- `processBetweenTurns(playerState)` → ejecuta el procesamiento en orden fijo (Env → Que → Dor → Par)
- `clearConditionsOnRetreeat(pokemon)` → limpia condiciones al retirarse
- `clearConditionsOnEvolve(pokemon)` → limpia condiciones al evolucionar
- `resolveConfusion(pokemon)` → lanza moneda y retorna resultado
- `resolveSleep(pokemon)` → lanza moneda y retorna si despertó

**Alta cobertura requerida:** ≥90% de cobertura en tests unitarios.

---

### `AttackResolver`
**Responsabilidad:** orquestar la secuencia completa de resolución de un ataque (los 7 pasos de RF-01.3) usando Chain of Responsibility.

**Cadena de responsabilidad (handlers en orden):**
1. `EnergyValidationHandler` — valida que hay energía suficiente
2. `ConfusionCheckHandler` — verifica y resuelve confusión
3. `AttackSelectionHandler` — procesa selecciones requeridas por el ataque
4. `PreAttackHandler` — ejecuta prerequisitos del ataque (monedas, etc.)
5. `AttackModifierHandler` — aplica modificadores/canceladores externos
6. `DamageApplicationHandler` — calcula y aplica daño (delega a DamageCalculator)
7. `PostDamageEffectHandler` — aplica efectos post-daño (condiciones, descartes, curación)

Cada handler puede: continuar la cadena, detener la cadena (ataque cancelado), o modificar el contexto.

---

### `VictoryConditionChecker`
**Responsabilidad:** verificar después de cada acción relevante si algún jugador ha ganado o perdido.

**Chequeos:**
- `checkPrizeVictory(playerState)` → prizeCards vacías
- `checkNoPokemonDefeat(playerState)` → sin Pokémon Activo ni en Banca
- `checkEmptyDeckDefeat(playerState, phase)` → mazo vacío en fase DRAW
- `checkSuddenDeath(result1, result2)` → ambos ganan simultáneamente

---

## 4. Transport Layer: REST vs WebSocket

### API REST
Usada para operaciones que no requieren tiempo real:
- Gestión de jugadores (registro/login)
- CRUD de mazos
- Búsqueda de cartas
- Crear/unirse a partida (lobby)
- Consultar estado inicial al reconectarse

### WebSocket (STOMP sobre SockJS)
Usado durante la partida para:
- Recibir acciones del jugador activo
- Broadcast del nuevo estado a ambos jugadores después de cada acción válida
- Notificaciones de eventos (KO, Premio tomado, condición especial, fin de partida)
- Reconexión: el cliente se suscribe al topic de su partida y recibe el estado actual

**Tópicos WebSocket:**
- `/topic/game/{gameId}/state` → estado del juego (broadcast a ambos)
- `/topic/game/{gameId}/events` → eventos de juego (broadcast a ambos)
- `/user/queue/game/{gameId}/hand` → mano del jugador (privado, solo al dueño)
- `/app/game/{gameId}/action` → endpoint para enviar acciones (cliente → servidor)

---

## 5. Módulos del Backend (Estructura de Paquetes)

```
com.tpi.pokemontcg/
├── card/
│   ├── CardTemplate.java           // Entity JPA
│   ├── CardRepository.java         // Spring Data JPA
│   ├── CardService.java            // Lógica de negocio
│   ├── CardController.java         // REST Controller
│   └── pokemontcgio/
│       └── PokemonTcgApiClient.java // Cliente HTTP de la API externa
├── deck/
│   ├── Deck.java                   // Entity JPA
│   ├── DeckCard.java               // Embeddable
│   ├── DeckRepository.java
│   ├── DeckService.java
│   ├── DeckValidator.java          // Validación de reglas del mazo
│   └── DeckController.java
├── player/
│   ├── Player.java                 // Entity JPA (simplificado: no auth en MVP)
│   ├── PlayerRepository.java
│   ├── PlayerService.java
│   └── PlayerController.java
├── game/
│   ├── model/                      // Modelos de dominio en juego
│   │   ├── Game.java               // Entity JPA (estado ligero)
│   │   ├── GameState.java          // Estado completo (puede ser JSON en DB)
│   │   ├── PlayerGameState.java
│   │   ├── InPlayPokemon.java
│   │   ├── TurnFlags.java
│   │   └── GameLogEntry.java
│   ├── engine/                     // GAME ENGINE
│   │   ├── GameEngine.java         // Facade
│   │   ├── TurnManager.java
│   │   ├── RuleValidator.java
│   │   ├── AttackResolver.java
│   │   ├── DamageCalculator.java
│   │   ├── StatusEffectManager.java
│   │   ├── VictoryConditionChecker.java
│   │   └── attack/                 // Chain of Responsibility
│   │       ├── AttackHandler.java  // Interface/Abstract
│   │       ├── EnergyValidationHandler.java
│   │       ├── ConfusionCheckHandler.java
│   │       ├── AttackSelectionHandler.java
│   │       ├── PreAttackHandler.java
│   │       ├── AttackModifierHandler.java
│   │       ├── DamageApplicationHandler.java
│   │       └── PostDamageEffectHandler.java
│   ├── service/
│   │   └── GameService.java        // Orquesta Engine + Persistencia + Notificaciones
│   ├── repository/
│   │   └── GameRepository.java
│   ├── api/
│   │   ├── GameController.java     // REST (crear, unirse, consultar estado)
│   │   └── GameWebSocketHandler.java // WebSocket (acciones, reconexión)
│   └── event/                      // Observer pattern
│       ├── GameEventPublisher.java
│       └── GameEventListener.java
└── config/
    ├── WebSocketConfig.java
    ├── SwaggerConfig.java
    └── CacheConfig.java
```

---

## 6. Patrones de Diseño Aplicados

### State Pattern
**Dónde:** `GameStatus` (WAITING/SETUP/ACTIVE/FINISHED) y `TurnPhase` (DRAW/MAIN/ATTACK/BETWEEN_TURNS)

**Por qué:** el comportamiento del sistema cambia radicalmente según el estado. El patrón State encapsula esas transiciones y previene lógica condicional masiva.

**Qué problema resuelve:** evita if/else gigantes que verifiquen el estado en cada método. Cada estado sabe qué acciones permite y cómo transitar.

**Implementación práctica:** puede comenzarse con un enum + switch, y refactorizarse a clases State si la complejidad lo amerita. No sobreingenierizar desde el inicio.

---

### Strategy Pattern
**Dónde:** efectos de cada tipo de carta de Entrenador y efectos de cada ataque

**Por qué:** cada ataque tiene un efecto diferente. El Strategy permite intercambiar el comportamiento sin cambiar el code que lo invoca.

**Qué problema resuelve:** evitar un switch/case gigante en AttackResolver para manejar cada tipo de efecto. Cada efecto es una estrategia intercambiable.

**Implementación:** `AttackEffect` como interfaz con método `execute(context)`. Cada efecto concreto es una implementación. Se selecciona la estrategia basándose en el `effectType` del `AttackTemplate`.

---

### Chain of Responsibility Pattern
**Dónde:** `AttackResolver` — los 7 pasos de resolución del ataque

**Por qué:** la resolución de un ataque es una secuencia de pasos donde cualquiera puede cancelar el flujo (confusión falla el ataque, falta de energía cancela, efectos previos cancelan).

**Qué problema resuelve:** hace explícita y testeable cada etapa del pipeline. Facilita agregar un nuevo paso sin romper los demás.

---

### Observer Pattern
**Dónde:** `GameEventPublisher` / `GameEventListener`

**Por qué:** el Game Engine no debe saber nada de WebSockets. Publica eventos de dominio (KOOccurred, PrizeTaken, SpecialConditionApplied) y el listener los transforma en mensajes WebSocket.

**Qué problema resuelve:** desacopla completamente el motor de juego del mecanismo de notificación. El Engine puede testearse sin WebSockets.

**Implementación:** Spring ApplicationEvents o interfaz de dominio + adaptador WebSocket.

---

### Repository Pattern
**Dónde:** `CardRepository`, `DeckRepository`, `GameRepository`

**Por qué:** abstrae el acceso a datos. El Game Engine trabaja con objetos de dominio, no con SQL.

**Qué problema resuelve:** permite testear la lógica de negocio con mocks del repositorio (Mockito).

---

### Facade Pattern
**Dónde:** `GameEngine`

**Por qué:** el `GameService` no debería conocer la existencia de `TurnManager`, `RuleValidator`, `DamageCalculator`, etc. Solo necesita llamar a `GameEngine`.

**Qué problema resuelve:** simplifica la API interna del motor. Reduce el acoplamiento entre capas.

---

## 7. Frontend — Arquitectura Angular

**Estructura de módulos:**

```
src/app/
├── core/
│   ├── services/
│   │   ├── websocket.service.ts      // Gestión conexión WebSocket
│   │   ├── game-state.service.ts     // Estado del juego (RxJS BehaviorSubject)
│   │   └── auth.service.ts
│   └── models/                       // Interfaces TypeScript (espejo del backend)
├── deck-builder/
│   ├── deck-builder.component.ts
│   ├── card-search/
│   └── deck-list/
├── lobby/
│   └── lobby.component.ts
├── game/
│   ├── board/                        // Tablero principal
│   │   ├── board.component.ts
│   │   ├── pokemon-zone/             // Zona Activo + Banca
│   │   ├── hand/                     // Mano del jugador
│   │   ├── prizes/                   // Cartas de Premio
│   │   └── action-panel/             // Panel de acciones
│   └── game-log/                     // Log de acciones
└── shared/
    └── components/
        └── card/                     // Componente carta reutilizable
```

**Principio fundamental:** el `game-state.service.ts` mantiene el estado del juego usando `BehaviorSubject<GameState>`. Todos los componentes se suscriben a este observable. El WebSocket actualiza este servicio. Los componentes nunca modifican el estado localmente.

