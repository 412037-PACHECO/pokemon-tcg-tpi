# docs/websocket-events.md — Eventos WebSocket

## Principios Fundamentales

1. **El backend es la única fuente de verdad.** El frontend nunca calcula ni modifica el estado del juego. Solo presenta lo que el servidor envía.
2. **Después de cada acción válida**, el backend envía el nuevo estado completo a ambos jugadores (personalizado: cada jugador ve su mano completa, pero solo el tamaño de la mano del oponente).
3. **El frontend nunca actúa sobre información que el servidor no haya confirmado.** No hay "optimistic updates" en el juego.
4. **Reconexión:** al reconectarse, el cliente se suscribe a los tópicos y el servidor envía inmediatamente el estado actual.

---

## Configuración WebSocket (Spring Boot)

**Protocolo:** STOMP sobre SockJS  
**Endpoint de conexión:** `ws://localhost:8080/ws`

**Destinos de usuario (privados):**
- `/user/queue/game/hand` — mano del jugador (solo el propio)
- `/user/queue/errors` — errores de validación de acciones

**Tópicos de partida (broadcast, todos los participantes):**
- `/topic/game/{gameId}/state` — estado público del tablero
- `/topic/game/{gameId}/events` — eventos puntuales de la partida

**Endpoint para enviar acciones (cliente → servidor):**
- `/app/game/{gameId}/action` — enviar intención de acción

---

## Eventos: Cliente → Servidor

Todos los mensajes enviados al servidor siguen el formato:

```json
{
  "playerId": "uuid",
  "actionType": "string",
  "payload": {}
}
```

### `CONNECT_TO_GAME`
**Cuándo:** el cliente se conecta (o reconecta) a una partida  
**Payload:** `{}`  
**Efecto en backend:** el servidor envía el estado completo actual al cliente  

---

### `SETUP_CHOOSE_ACTIVE`
**Cuándo:** durante la fase SETUP, el jugador elige su Pokémon Activo  
**Payload:**
```json
{ "handCardIndex": 0 }
```
**Validaciones backend:**
- Es la fase SETUP
- Es turno del jugador (ambos deben elegir, se coordina)
- La carta en esa posición de la mano es un Pokémon Básico

---

### `SETUP_CHOOSE_BENCH`
**Cuándo:** durante la fase SETUP, el jugador elige sus Pokémon de Banca  
**Payload:**
```json
{ "handCardIndices": [1, 3] }
```
**Validaciones backend:**
- Cada carta es un Pokémon Básico
- Máximo 5 cartas
- El jugador ya eligió su Activo

---

### `MULLIGAN_CONFIRM`
**Cuándo:** el jugador confirma que acepta el nuevo robo después de un mulligan  
**Payload:** `{}`

---

### `PLACE_ON_BENCH`
**Cuándo:** colocar un Pokémon Básico de la mano en la Banca  
**Payload:**
```json
{ "handCardIndex": 2 }
```
**Validaciones backend:** fase MAIN, carta es Básico, hay espacio en Banca

---

### `ATTACH_ENERGY`
**Cuándo:** unir una carta de Energía de la mano a un Pokémon  
**Payload:**
```json
{
  "handCardIndex": 0,
  "targetPokemonLocation": "ACTIVE | BENCH",
  "targetBenchIndex": 1
}
```
**Validaciones backend:** fase MAIN, carta es Energía, `energyAttachedThisTurn = false`, el Pokémon target existe

---

### `EVOLVE`
**Cuándo:** evolucionar un Pokémon  
**Payload:**
```json
{
  "handCardIndex": 1,
  "targetPokemonLocation": "ACTIVE | BENCH",
  "targetBenchIndex": 0
}
```
**Validaciones backend:** fase MAIN, carta es de Evolución, el Pokémon en target tiene el nombre correcto para evolucionar, restricciones de turno

---

### `PLAY_TRAINER`
**Cuándo:** jugar una carta de Entrenador  
**Payload:**
```json
{
  "handCardIndex": 3,
  "targetPokemonLocation": null,
  "targetBenchIndex": null,
  "targetPlayerId": null
}
```
**Validaciones backend:** fase MAIN, límites por subtipo, target válido si el efecto lo requiere

---

### `RETREAT`
**Cuándo:** retirar el Pokémon Activo  
**Payload:**
```json
{
  "newActiveBenchIndex": 2,
  "energyIndicesToDiscard": [0, 1]
}
```
**Validaciones backend:** fase MAIN, `retreatedThisTurn = false`, Pokémon no Dormido/Paralizado, energías suficientes para el costo

---

### `USE_ABILITY`
**Cuándo:** usar una habilidad de un Pokémon  
**Payload:**
```json
{
  "pokemonLocation": "ACTIVE | BENCH",
  "pokemonBenchIndex": 0,
  "abilityIndex": 0,
  "targetLocation": null,
  "targetBenchIndex": null
}
```

---

### `ATTACK`
**Cuándo:** atacar con el Pokémon Activo  
**Payload:**
```json
{
  "attackIndex": 0,
  "targetLocation": null,
  "targetBenchIndex": null
}
```
**Validaciones backend:** fase ATTACK (o MAIN si ya está en ATTACK), no primer turno del que empieza, energía suficiente

---

### `END_TURN`
**Cuándo:** el jugador elige no atacar y finaliza su turno manualmente  
**Payload:** `{}`

---

### `CHOOSE_REPLACEMENT_ACTIVE`
**Cuándo:** después de un KO, el jugador debe elegir su nuevo Pokémon Activo  
**Payload:**
```json
{ "benchIndex": 1 }
```

---

## Eventos: Servidor → Cliente

### `GAME_STATE_UPDATE`
**Tópico:** `/topic/game/{gameId}/state` + `/user/queue/game/hand`  
**Cuándo:** después de cada acción válida  
**Formato (para el jugador que actúa):**
```json
{
  "type": "GAME_STATE_UPDATE",
  "gameId": "uuid",
  "turnNumber": 5,
  "currentTurnPlayerId": "uuid",
  "currentPhase": "MAIN",
  "myState": {
    "activePokemon": {
      "instanceId": "uuid",
      "name": "Froakie",
      "maxHp": 40,
      "damageCounters": 2,
      "attachedEnergies": ["xy1-129"],
      "attachedTool": null,
      "specialCondition": null,
      "isBurned": false,
      "isPoisoned": false
    },
    "bench": [ /* InPlayPokemon[] */ ],
    "hand": [ /* CardTemplate[] completo - solo el dueño lo recibe */ ],
    "prizeCardsCount": 4,
    "deckSize": 45,
    "discardPile": [ /* CardTemplate[] */ ]
  },
  "opponentState": {
    "activePokemon": { /* igual pero sin info oculta */ },
    "bench": [ /* igual */ ],
    "handSize": 3,
    "prizeCardsCount": 5,
    "deckSize": 42,
    "discardPile": [ /* CardTemplate[] */ ]
  },
  "activeStadium": null,
  "turnFlags": {
    "energyAttachedThisTurn": true,
    "retreatedThisTurn": false,
    "supporterPlayedThisTurn": false,
    "stadiumPlayedThisTurn": false,
    "attackUsedThisTurn": false
  }
}
```

**Nota clave de seguridad:** el servidor genera DOS versiones de este mensaje:
- Versión para el jugador activo: incluye su mano completa, enviada por `/user/queue`
- Versión para el oponente: incluye solo `handSize`, enviada también por `/user/queue`

---

### `SETUP_UPDATE`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** durante la fase SETUP, para coordinar el progreso

```json
{
  "type": "SETUP_UPDATE",
  "phase": "CHOOSING_ACTIVE | CHOOSING_BENCH | READY",
  "player1Ready": true,
  "player2Ready": false,
  "mulliganPlayer1Count": 0,
  "mulliganPlayer2Count": 0
}
```

---

### `MULLIGAN_NOTIFICATION`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** un jugador declara un mulligan

```json
{
  "type": "MULLIGAN_NOTIFICATION",
  "playerId": "uuid",
  "mulliganCount": 1,
  "opponentBonusCards": 1,
  "handReveal": [ /* CardTemplate[] - la mano que se muestra */ ]
}
```

---

### `TURN_START`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** al inicio de cada turno

```json
{
  "type": "TURN_START",
  "turnNumber": 6,
  "activePlayerId": "uuid",
  "drawnCardCount": 1
}
```

---

### `ATTACK_RESOLVED`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** después de resolver un ataque

```json
{
  "type": "ATTACK_RESOLVED",
  "attackerPlayerId": "uuid",
  "attackName": "Látigo Cepa",
  "targetPokemonName": "Panpour",
  "damageDealt": 20,
  "wasCritical": false,
  "weaknessApplied": true,
  "resistanceApplied": false,
  "confusionFailed": false,
  "effectsApplied": ["POISONED"]
}
```

---

### `KNOCKOUT`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** un Pokémon queda KO

```json
{
  "type": "KNOCKOUT",
  "knockedOutPlayerId": "uuid",
  "pokemonName": "Panpour",
  "wasEX": false,
  "prizesTaken": 1,
  "opponentMustChooseReplacement": true
}
```

---

### `PRIZE_TAKEN`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** un jugador toma una carta de Premio

```json
{
  "type": "PRIZE_TAKEN",
  "playerId": "uuid",
  "prizeCardsRemaining": 4,
  "cardReceived": { /* CardTemplate - solo lo ve el dueño por /user/queue */ }
}
```

---

### `SPECIAL_CONDITION_APPLIED`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** se aplica una condición especial

```json
{
  "type": "SPECIAL_CONDITION_APPLIED",
  "affectedPlayerId": "uuid",
  "pokemonName": "Froakie",
  "condition": "POISONED | BURNED | ASLEEP | CONFUSED | PARALYZED"
}
```

---

### `BETWEEN_TURNS_RESULTS`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** después del procesamiento entre turnos

```json
{
  "type": "BETWEEN_TURNS_RESULTS",
  "poisonDamageDealt": [{ "playerId": "uuid", "pokemonName": "Froakie", "damage": 10 }],
  "burnResults": [{ "playerId": "uuid", "pokemonName": "Slugma", "coinResult": "TAILS", "damage": 20 }],
  "sleepResults": [{ "playerId": "uuid", "pokemonName": "Snorlax", "coinResult": "HEADS", "woke": true }],
  "paralysisCleared": []
}
```

---

### `GAME_ENDED`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** la partida termina

```json
{
  "type": "GAME_ENDED",
  "winnerId": "uuid",
  "loserId": "uuid",
  "reason": "PRIZES_COLLECTED | NO_POKEMON_LEFT | DECK_EMPTY | SUDDEN_DEATH_WIN",
  "isSuddenDeath": false,
  "finalTurnNumber": 15
}
```

---

### `ACTION_ERROR`
**Tópico:** `/user/queue/errors`  
**Cuándo:** el jugador intenta una acción inválida

```json
{
  "type": "ACTION_ERROR",
  "actionType": "ATTACK",
  "errorCode": "INSUFFICIENT_ENERGY",
  "message": "No puedes atacar: te falta 1 Energía de Fuego para usar Lanzallamas."
}
```

---

### `OPPONENT_DISCONNECTED`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** el oponente se desconecta

```json
{
  "type": "OPPONENT_DISCONNECTED",
  "disconnectedPlayerId": "uuid",
  "message": "Tu oponente se desconectó. La partida está pausada."
}
```

---

### `OPPONENT_RECONNECTED`
**Tópico:** `/topic/game/{gameId}/events`  
**Cuándo:** el oponente se reconecta

```json
{
  "type": "OPPONENT_RECONNECTED",
  "reconnectedPlayerId": "uuid",
  "message": "Tu oponente se reconectó. La partida continúa."
}
```

---

## Flujo de Reconexión

1. El cliente se conecta al WebSocket y se suscribe a los tópicos de su partida
2. Envía `CONNECT_TO_GAME` al servidor
3. El servidor verifica que el cliente es un participante de esa partida
4. El servidor envía inmediatamente `GAME_STATE_UPDATE` con el estado actual completo
5. El cliente renderiza el tablero con el estado recibido
6. La partida continúa normalmente

**El servidor no necesita recordar qué eventos previos envió.** Solo envía el estado actual completo. El log de acciones puede obtenerse por separado con `GET /games/{gameId}/log`.

