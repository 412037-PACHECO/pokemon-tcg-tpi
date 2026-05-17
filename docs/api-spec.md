# docs/api-spec.md — Especificación API REST

> Versión: 1.0 | Base URL: `/api/v1`  
> Todos los endpoints producen y consumen `application/json`  
> Errores retornan `{ "code": "ERROR_CODE", "message": "Descripción legible" }`

---

## Módulo: Jugadores

### `POST /players`
**Descripción:** Registrar un nuevo jugador (simplificado, sin JWT en MVP)

**Request body:**
```json
{
  "username": "ash_ketchum",
  "displayName": "Ash"
}
```

**Response 201:**
```json
{
  "id": "uuid",
  "username": "ash_ketchum",
  "displayName": "Ash",
  "createdAt": "2025-01-01T00:00:00Z"
}
```

**Validaciones:**
- `username`: requerido, 3-30 chars, alfanumérico + guiones bajos, único
- `displayName`: requerido, 2-50 chars

**Errores:**
- `400 VALIDATION_ERROR` — campos inválidos
- `409 USERNAME_TAKEN` — username ya existe

---

### `GET /players/{playerId}`
**Descripción:** Obtener datos de un jugador

**Response 200:**
```json
{
  "id": "uuid",
  "username": "ash_ketchum",
  "displayName": "Ash"
}
```

**Errores:**
- `404 PLAYER_NOT_FOUND`

---

## Módulo: Cartas

### `GET /cards`
**Descripción:** Buscar cartas del set xy1 desde el caché local

**Query params:**
| Param | Tipo | Descripción |
|-------|------|-------------|
| `name` | String | Filtrar por nombre (búsqueda parcial, case-insensitive) |
| `supertype` | String | `POKEMON` \| `TRAINER` \| `ENERGY` |
| `subtype` | String | `Basic`, `Item`, `Supporter`, etc. |
| `type` | String | Tipo de Pokémon: `Fire`, `Water`, etc. |
| `page` | Int | Número de página (default: 0) |
| `size` | Int | Cartas por página (default: 20, max: 60) |

**Response 200:**
```json
{
  "cards": [
    {
      "id": "xy1-1",
      "name": "Venusaur-EX",
      "supertype": "POKEMON",
      "subtypes": ["Basic", "EX"],
      "hp": 180,
      "types": ["GRASS"],
      "imageUrl": "https://...",
      "attacks": [
        {
          "name": "Latigazo de Hojas",
          "cost": ["GRASS", "COLORLESS", "COLORLESS"],
          "baseDamage": 60,
          "effectText": "..."
        }
      ],
      "weaknesses": [{ "type": "FIRE", "value": "×2" }],
      "resistances": [],
      "retreatCost": 3,
      "isAceSp": false,
      "setCode": "xy1"
    }
  ],
  "totalCount": 146,
  "page": 0,
  "size": 20
}
```

**Errores:**
- `503 CACHE_NOT_READY` — el caché aún no fue cargado

---

### `POST /cards/sync`
**Descripción:** Forzar sincronización del caché desde pokemontcg.io (admin)

**Response 202:** `{ "message": "Sync started" }`

---

### `GET /cards/{cardId}`
**Descripción:** Obtener una carta por su ID de pokemontcg.io

**Response 200:** (mismo formato que un elemento de la lista anterior)

**Errores:**
- `404 CARD_NOT_FOUND`

---

## Módulo: Mazos

### `GET /players/{playerId}/decks`
**Descripción:** Listar mazos de un jugador

**Response 200:**
```json
{
  "decks": [
    {
      "id": "uuid",
      "name": "Mi mazo agua",
      "cardCount": 60,
      "isValid": true,
      "createdAt": "..."
    }
  ]
}
```

---

### `POST /players/{playerId}/decks`
**Descripción:** Crear un nuevo mazo

**Request body:**
```json
{
  "name": "Mi mazo agua",
  "cards": [
    { "cardId": "xy1-29", "quantity": 4 },
    { "cardId": "xy1-55", "quantity": 2 }
  ]
}
```

**Response 201:**
```json
{
  "id": "uuid",
  "name": "Mi mazo agua",
  "isValid": false,
  "validationErrors": ["El mazo tiene 6 cartas. Debe tener exactamente 60."],
  "cards": [...]
}
```

**Validaciones (siempre en backend):**
- Nombre requerido, 2-60 chars
- Cada `cardId` debe existir en el caché local
- Quantity ≥ 1

**Errores:**
- `400 VALIDATION_ERROR`
- `404 PLAYER_NOT_FOUND`

---

### `GET /players/{playerId}/decks/{deckId}`
**Descripción:** Obtener un mazo con todas sus cartas

**Response 200:**
```json
{
  "id": "uuid",
  "name": "Mi mazo agua",
  "isValid": true,
  "validationErrors": [],
  "cardCount": 60,
  "cards": [
    {
      "card": { /* CardTemplate completo */ },
      "quantity": 4
    }
  ]
}
```

**Errores:**
- `404 DECK_NOT_FOUND`
- `403 FORBIDDEN` — el mazo no pertenece al jugador

---

### `PUT /players/{playerId}/decks/{deckId}`
**Descripción:** Actualizar un mazo existente (reemplaza la lista de cartas completa)

**Request body:** (igual que POST)

**Response 200:** (igual que GET)

**Errores:** `400`, `403`, `404`

---

### `DELETE /players/{playerId}/decks/{deckId}`
**Descripción:** Eliminar un mazo

**Response 204:** (sin body)

**Errores:**
- `403 FORBIDDEN`
- `404 DECK_NOT_FOUND`
- `409 DECK_IN_USE` — el mazo está siendo usado en una partida activa

---

### `POST /players/{playerId}/decks/{deckId}/validate`
**Descripción:** Validar un mazo sin guardarlo (útil para feedback en tiempo real del Deck Builder)

**Response 200:**
```json
{
  "isValid": false,
  "errors": [
    "El mazo tiene 58 cartas. Debe tener exactamente 60.",
    "No hay ningún Pokémon Básico en el mazo."
  ]
}
```

---

## Módulo: Partidas (Lobby y Ciclo de Vida)

### `POST /games`
**Descripción:** Crear una nueva partida (el creador es jugador 1)

**Request body:**
```json
{
  "playerId": "uuid",
  "deckId": "uuid"
}
```

**Response 201:**
```json
{
  "gameId": "uuid",
  "status": "WAITING",
  "player1": { "id": "uuid", "displayName": "Ash" },
  "joinCode": "GAME-XY1-42"
}
```

**Validaciones:**
- El mazo debe ser válido (`isValid: true`)
- El jugador no debe estar en otra partida activa

**Errores:**
- `400 DECK_INVALID` — el mazo no pasa la validación
- `409 PLAYER_ALREADY_IN_GAME`

---

### `GET /games`
**Descripción:** Listar partidas disponibles (estado WAITING)

**Response 200:**
```json
{
  "games": [
    {
      "gameId": "uuid",
      "player1DisplayName": "Ash",
      "createdAt": "..."
    }
  ]
}
```

---

### `POST /games/{gameId}/join`
**Descripción:** Unirse a una partida existente (jugador 2)

**Request body:**
```json
{
  "playerId": "uuid",
  "deckId": "uuid"
}
```

**Response 200:**
```json
{
  "gameId": "uuid",
  "status": "SETUP"
}
```

Después de un join exitoso, el backend inicia automáticamente el setup vía WebSocket.

**Errores:**
- `400 DECK_INVALID`
- `404 GAME_NOT_FOUND`
- `409 GAME_FULL` — la partida ya tiene 2 jugadores
- `409 PLAYER_ALREADY_IN_GAME`

---

### `GET /games/{gameId}/state`
**Descripción:** Obtener el estado completo de la partida (para reconexión)

**Response 200:**
```json
{
  "gameId": "uuid",
  "status": "ACTIVE",
  "currentTurnPlayerId": "uuid",
  "currentPhase": "MAIN",
  "turnNumber": 5,
  "myState": {
    "activePokemon": { /* InPlayPokemon */ },
    "bench": [ /* InPlayPokemon[] */ ],
    "hand": [ /* CardTemplate[] */ ],
    "prizeCardsCount": 4,
    "deckSize": 45,
    "discardPile": [ /* CardTemplate[] */ ]
  },
  "opponentState": {
    "activePokemon": { /* InPlayPokemon (info pública) */ },
    "bench": [ /* InPlayPokemon[] (info pública) */ ],
    "handSize": 3,
    "prizeCardsCount": 5,
    "deckSize": 42,
    "discardPile": [ /* CardTemplate[] */ ]
  },
  "activeStadium": null,
  "turnFlags": { /* TurnFlags */ }
}
```

**Nota de seguridad:** la mano del oponente solo muestra `handSize`. El orden del mazo y el contenido de las cartas de Premio no se revelan.

**Errores:**
- `403 NOT_A_PARTICIPANT` — el solicitante no está en esta partida
- `404 GAME_NOT_FOUND`

---

### `GET /games/{gameId}/log`
**Descripción:** Obtener el log completo de acciones de la partida

**Response 200:**
```json
{
  "entries": [
    {
      "turnNumber": 1,
      "playerId": "uuid",
      "actionType": "ATTACH_ENERGY",
      "description": "Ash adjuntó Energía Agua a Froakie",
      "timestamp": "..."
    }
  ]
}
```

---

## Acciones de Juego (REST alternativo a WebSocket)

> **Decisión de diseño:** Las acciones de juego se envían vía WebSocket durante la partida. Sin embargo, se documentan aquí como REST equivalente para referencia y para casos donde WebSocket no esté disponible.

Las acciones se envían a `/app/game/{gameId}/action` vía WebSocket con el siguiente formato general:

```json
{
  "playerId": "uuid",
  "actionType": "ATTACH_ENERGY | EVOLVE | PLACE_ON_BENCH | PLAY_TRAINER | RETREAT | ATTACK | END_TURN | USE_ABILITY | SETUP_CHOOSE_ACTIVE | SETUP_CHOOSE_BENCH | MULLIGAN_CHOOSE",
  "payload": { /* depende del actionType */ }
}
```

Payloads por tipo de acción:

| actionType | payload |
|------------|---------|
| `PLACE_ON_BENCH` | `{ "handCardIndex": 2 }` |
| `ATTACH_ENERGY` | `{ "handCardIndex": 0, "targetPokemonIndex": -1 \| 0..4 }` (-1 = Activo) |
| `EVOLVE` | `{ "handCardIndex": 1, "targetPokemonIndex": -1 \| 0..4 }` |
| `PLAY_TRAINER` | `{ "handCardIndex": 3, "targetPokemonIndex": null, "targetPlayerId": null }` |
| `RETREAT` | `{ "newActiveBenchIndex": 2, "energiesToDiscard": [0, 1] }` |
| `ATTACK` | `{ "attackIndex": 0, "targetPokemonIndex": null }` |
| `USE_ABILITY` | `{ "pokemonIndex": -1 \| 0..4, "abilityIndex": 0, "targetPokemonIndex": null }` |
| `END_TURN` | `{}` |
| `SETUP_CHOOSE_ACTIVE` | `{ "handCardIndex": 0 }` |
| `SETUP_CHOOSE_BENCH` | `{ "handCardIndices": [1, 2] }` |
| `MULLIGAN_CONFIRM` | `{}` |

