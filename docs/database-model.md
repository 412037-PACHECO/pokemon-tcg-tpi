# docs/database-model.md — Modelo de Base de Datos

## Estrategia General

- **PostgreSQL** como base de datos relacional
- **Flyway** para migraciones versionadas
- El estado completo de la partida se guarda como **JSON** en la columna `game_state_json` de la tabla `games`. Esto simplifica significativamente la persistencia sin romper el proyecto.
- Los datos de cartas (caché de pokemontcg.io) se guardan normalizados en tablas relacionales para permitir búsquedas eficientes
- Los mazos se guardan como referencia a IDs de cartas (tabla `deck_cards`)
- El log de acciones se guarda en una tabla separada para poder consultarlo de forma eficiente

---

## Diagrama de Tablas

```
players
  ├── id (PK)
  ├── username
  └── display_name

card_templates
  ├── api_id (PK)         -- ID de pokemontcg.io (ej: "xy1-1")
  ├── name
  ├── supertype
  ├── subtypes_json       -- JSON array de strings
  ├── hp
  ├── types_json          -- JSON array de strings
  ├── evolves_from
  ├── attacks_json        -- JSON array de AttackTemplate
  ├── abilities_json      -- JSON array de AbilityTemplate
  ├── weaknesses_json     -- JSON array
  ├── resistances_json    -- JSON array
  ├── retreat_cost
  ├── is_ace_spec
  ├── image_url
  └── set_code

decks
  ├── id (PK)
  ├── player_id (FK → players)
  ├── name
  ├── is_valid
  ├── created_at
  └── updated_at

deck_cards
  ├── id (PK)
  ├── deck_id (FK → decks)
  ├── card_api_id (FK → card_templates)
  └── quantity

games
  ├── id (PK)
  ├── status
  ├── player1_id (FK → players)
  ├── player2_id (FK → players)
  ├── player1_deck_id (FK → decks)
  ├── player2_deck_id (FK → decks)
  ├── current_turn_player_id (FK → players)
  ├── current_phase
  ├── turn_number
  ├── winner_id (FK → players, nullable)
  ├── end_reason
  ├── game_state_json     -- JSON completo del GameState
  ├── created_at
  └── finished_at

game_log_entries
  ├── id (PK, BIGSERIAL)
  ├── game_id (FK → games)
  ├── turn_number
  ├── sequence_number     -- orden dentro del turno
  ├── player_id (FK → players, nullable)
  ├── action_type
  ├── description
  ├── payload_json        -- JSON con detalles de la acción
  └── created_at
```

---

## Detalle de Tablas

### `players`

```sql
CREATE TABLE players (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  username      VARCHAR(30) NOT NULL UNIQUE,
  display_name  VARCHAR(50) NOT NULL,
  created_at    TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_players_username ON players(username);
```

---

### `card_templates`

```sql
CREATE TABLE card_templates (
  api_id          VARCHAR(20) PRIMARY KEY,  -- Ej: "xy1-1", "xy1-146"
  name            VARCHAR(100) NOT NULL,
  supertype       VARCHAR(20) NOT NULL,     -- POKEMON | TRAINER | ENERGY
  subtypes_json   JSONB NOT NULL DEFAULT '[]',
  hp              INTEGER,                   -- null para Energía y Entrenador
  types_json      JSONB NOT NULL DEFAULT '[]',
  evolves_from    VARCHAR(100),
  attacks_json    JSONB NOT NULL DEFAULT '[]',
  abilities_json  JSONB NOT NULL DEFAULT '[]',
  weaknesses_json JSONB NOT NULL DEFAULT '[]',
  resistances_json JSONB NOT NULL DEFAULT '[]',
  retreat_cost    INTEGER DEFAULT 0,
  is_ace_spec     BOOLEAN NOT NULL DEFAULT FALSE,
  image_url       VARCHAR(500),
  set_code        VARCHAR(10) NOT NULL DEFAULT 'xy1',
  synced_at       TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_card_templates_name ON card_templates(name);
CREATE INDEX idx_card_templates_supertype ON card_templates(supertype);
CREATE INDEX idx_card_templates_set_code ON card_templates(set_code);
-- Para búsqueda por subtype dentro del JSON array:
CREATE INDEX idx_card_templates_subtypes ON card_templates USING GIN(subtypes_json);
```

**Ejemplo de `attacks_json`:**
```json
[
  {
    "name": "Látigo Cepa",
    "cost": ["GRASS"],
    "baseDamage": 10,
    "effectText": "",
    "effectType": "NONE"
  },
  {
    "name": "Drenadoras",
    "cost": ["GRASS", "COLORLESS"],
    "baseDamage": 20,
    "effectText": "Cura 10 puntos de daño a este Pokémon.",
    "effectType": "HEAL_SELF"
  }
]
```

---

### `decks`

```sql
CREATE TABLE decks (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  player_id   UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
  name        VARCHAR(60) NOT NULL,
  is_valid    BOOLEAN NOT NULL DEFAULT FALSE,
  created_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
  updated_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_decks_player_id ON decks(player_id);
```

---

### `deck_cards`

```sql
CREATE TABLE deck_cards (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  deck_id      UUID NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
  card_api_id  VARCHAR(20) NOT NULL REFERENCES card_templates(api_id),
  quantity     INTEGER NOT NULL CHECK (quantity >= 1 AND quantity <= 60),
  UNIQUE(deck_id, card_api_id)
);

CREATE INDEX idx_deck_cards_deck_id ON deck_cards(deck_id);
```

---

### `games`

```sql
CREATE TYPE game_status AS ENUM ('WAITING', 'SETUP', 'ACTIVE', 'FINISHED');
CREATE TYPE turn_phase AS ENUM ('DRAW', 'MAIN', 'ATTACK', 'BETWEEN_TURNS');
CREATE TYPE game_end_reason AS ENUM (
  'PRIZES_COLLECTED',
  'NO_POKEMON_LEFT',
  'DECK_EMPTY',
  'SUDDEN_DEATH_WIN'
);

CREATE TABLE games (
  id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  status                   game_status NOT NULL DEFAULT 'WAITING',
  player1_id               UUID NOT NULL REFERENCES players(id),
  player2_id               UUID REFERENCES players(id),  -- null hasta que alguien se une
  player1_deck_id          UUID NOT NULL REFERENCES decks(id),
  player2_deck_id          UUID REFERENCES decks(id),
  current_turn_player_id   UUID REFERENCES players(id),
  current_phase            turn_phase,
  turn_number              INTEGER DEFAULT 0,
  winner_id                UUID REFERENCES players(id),
  end_reason               game_end_reason,
  game_state_json          JSONB,  -- Estado completo del juego (GameState)
  created_at               TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
  finished_at              TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_games_status ON games(status);
CREATE INDEX idx_games_player1 ON games(player1_id);
CREATE INDEX idx_games_player2 ON games(player2_id);
```

**Estructura del `game_state_json` (campo JSONB):**
```json
{
  "player1State": {
    "activePokemon": { /* InPlayPokemon */ },
    "bench": [ /* InPlayPokemon[] */ ],
    "hand": ["xy1-1", "xy1-55"],
    "deck": ["xy1-29", "xy1-30"],
    "discardPile": ["xy1-129"],
    "prizeCards": ["xy1-10", "xy1-11", "xy1-12", "xy1-13", "xy1-14", "xy1-15"]
  },
  "player2State": { /* igual */ },
  "activeStadiumCardId": null,
  "turnFlags": {
    "energyAttachedThisTurn": false,
    "retreatedThisTurn": false,
    "supporterPlayedThisTurn": false,
    "stadiumPlayedThisTurn": false,
    "attackUsedThisTurn": false,
    "firstTurnOfGame": false,
    "firstTurnOfCurrentPlayer": false
  }
}
```

**Justificación del JSON:** el estado de partida es un objeto complejo con estructuras anidadas que cambia completamente en cada acción. Serializar esto como JSON es la decisión más pragmática para un TPI. Permite reconstruir cualquier estado sin JOINs complejos y sin necesidad de 10+ tablas adicionales.

---

### `game_log_entries`

```sql
CREATE TABLE game_log_entries (
  id               BIGSERIAL PRIMARY KEY,
  game_id          UUID NOT NULL REFERENCES games(id) ON DELETE CASCADE,
  turn_number      INTEGER NOT NULL,
  sequence_number  INTEGER NOT NULL,  -- orden dentro del turno (1, 2, 3...)
  player_id        UUID REFERENCES players(id),  -- null para eventos del sistema
  action_type      VARCHAR(50) NOT NULL,
  description      TEXT NOT NULL,
  payload_json     JSONB,
  created_at       TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_game_log_game_id ON game_log_entries(game_id);
CREATE INDEX idx_game_log_game_turn ON game_log_entries(game_id, turn_number);
```

**Ejemplos de `action_type`:**
- `GAME_STARTED`, `TURN_STARTED`, `CARD_DRAWN`, `ENERGY_ATTACHED`
- `POKEMON_PLACED_ON_BENCH`, `POKEMON_EVOLVED`, `TRAINER_PLAYED`
- `POKEMON_RETREATED`, `ABILITY_USED`, `ATTACK_DECLARED`
- `DAMAGE_DEALT`, `KNOCKOUT`, `PRIZE_TAKEN`
- `SPECIAL_CONDITION_APPLIED`, `BETWEEN_TURNS_PROCESSED`
- `GAME_ENDED`

---

## Migraciones Flyway

Estructura recomendada:

```
src/main/resources/db/migration/
├── V1__create_players.sql
├── V2__create_card_templates.sql
├── V3__create_decks.sql
├── V4__create_games.sql
├── V5__create_game_log.sql
└── V6__seed_card_templates.sql    -- Carga inicial de las 146 cartas xy1
```

---

## Seed Data

El archivo `V6__seed_card_templates.sql` (o `db/seed.sql`) debe contener las 146 cartas del set xy1, obtenidas de pokemontcg.io durante el desarrollo.

Para el **opcional de mazo temático** (+10 puntos), agregar un archivo `V7__seed_thematic_deck.sql` con:
- Un jugador de ejemplo (`seed_player`)
- Un mazo válido de 60 cartas basado en cartas del set xy1
- El mazo debe ser jugable y estratégicamente coherente

---

## Consideraciones de Performance

**Evitar N+1:**
- Al cargar un mazo, usar `JOIN` con `card_templates` para obtener todas las cartas en una sola query
- Al cargar el estado de partida, el `game_state_json` ya incluye todo; no hacer JOINs adicionales

**Índices críticos:**
- `games(status)` — para el lobby (listar partidas en WAITING)
- `decks(player_id)` — para listar mazos de un jugador
- `game_log_entries(game_id)` — para obtener el log de una partida
- `card_templates(name)` — para búsqueda de cartas

**Constraints de integridad:**
- FK con `ON DELETE CASCADE` donde corresponda
- `CHECK` en `deck_cards.quantity`
- `UNIQUE` en `players.username`
- `UNIQUE` en `deck_cards(deck_id, card_api_id)` — no duplicar la misma carta en un mazo

