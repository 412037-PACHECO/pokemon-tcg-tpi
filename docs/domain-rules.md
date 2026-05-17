# docs/domain-rules.md — Reglas de Negocio del Juego y Modelo de Dominio

## PARTE 1: Reglas de Negocio

---

### 1. Setup de Partida

**Secuencia de setup (controlada por el backend):**

1. Ambos jugadores barajan sus mazos (el servidor genera un orden aleatorio: Fisher-Yates)
2. Ambos jugadores roban 7 cartas iniciales
3. El servidor verifica si algún jugador tiene al menos 1 Pokémon Básico en mano
4. Si no tiene básico → flujo de mulligan (ver sección 2)
5. Cada jugador coloca su Pokémon Activo boca abajo y hasta 5 Básicos en Banca boca abajo
   - El servidor registra estas posiciones pero no las revela al oponente aún
6. Cada jugador toma las primeras 6 cartas de su mazo como cartas de Premio (boca abajo, ocultas)
7. El backend determina quién empieza (lanzamiento de moneda simulado con `Math.random()`)
8. Ambos jugadores revelan sus Pokémon Activos y en Banca → partida comienza (estado: ACTIVE)

**Regla importante para el frontend:** durante el setup, el backend notifica cada sub-paso vía WebSocket. El frontend espera confirmación del servidor antes de avanzar al siguiente paso.

---

### 2. Mulligan (Segunda Oportunidad)

**Condición de disparo:** un jugador no tiene ningún Pokémon Básico en su mano inicial.

**Caso A: Solo un jugador necesita mulligan**
1. Ese jugador muestra su mano al oponente (el servidor la revela al otro cliente)
2. El jugador pone su mano de vuelta en el mazo y baraja
3. Roba 7 cartas nuevamente
4. Si sigue sin tener Básico: repite el proceso
5. Al finalizar: el oponente puede robar 1 carta extra por cada mulligan que declaró el primer jugador

**Caso B: Ambos jugadores necesitan mulligan**
1. Ambos muestran sus manos
2. Ambos barajan y vuelven a robar 7
3. Se repite hasta que ambos tengan al menos 1 Básico

**Conteo de mulligans:** el servidor mantiene el contador por jugador. Las cartas extra del oponente se suman al final del proceso de setup, antes de comenzar la partida.

**Crítico para MVP:** ✅ Sí

---

### 3. Turno

**El turno es gestionado exclusivamente por el backend.** El frontend envía intenciones, el backend las valida y actualiza el estado.

**Estructura de fases:**

```
DRAW → MAIN → ATTACK → BETWEEN_TURNS
```

| Fase | Acción | Restricciones |
|------|--------|---------------|
| DRAW | Robar 1 carta | El primer jugador en su primer turno no roba. Si el mazo está vacío → derrota |
| MAIN | Acciones opcionales en cualquier orden | Ver sección 4 |
| ATTACK | Atacar o pasar (finalizar turno) | Prohibido en el primer turno del jugador que empieza |
| BETWEEN_TURNS | Procesamiento de condiciones especiales | Automático, ejecutado por el servidor |

**Flags de turno** (persistidos en base de datos):
- `energyAttachedThisTurn: boolean`
- `retreatedThisTurn: boolean`
- `supporterPlayedThisTurn: boolean`
- `stadiumPlayedThisTurn: boolean`
- `attackUsedThisTurn: boolean`
- `currentPhase: TurnPhase` (DRAW | MAIN | ATTACK | BETWEEN_TURNS)
- `firstTurnOfGame: boolean`

---

### 4. Acciones Permitidas en Fase MAIN

Cada acción tiene su propia regla de elegibilidad. El servidor valida antes de ejecutar.

#### 4.1 Colocar Pokémon Básico en Banca
- Elegible: si hay Básicos en mano Y la Banca tiene menos de 5 Pokémon
- Cuántos: ilimitados por turno (hasta llenar la Banca)
- Los Pokémon-EX son Básicos y se pueden colocar normalmente

#### 4.2 Usar Habilidades
- Elegible: siempre (cualquier turno, cualquier momento de la fase MAIN)
- Las habilidades no son ataques: usar una habilidad no impide atacar después
- Se pueden usar habilidades del Pokémon Activo y de los Pokémon en Banca
- Cada habilidad tiene sus propias condiciones descritas en el texto de la carta

#### 4.3 Jugar carta de Entrenador: Objeto
- Elegible: siempre en fase MAIN
- Cuántos: ilimitados por turno

#### 4.4 Jugar carta de Entrenador: AS TÁCTICO
- Subtipo de Objeto; se aplican las mismas reglas de uso
- Solo puede haber 1 en el mazo → restricción solo de construcción, no de uso

#### 4.5 Jugar carta de Entrenador: Partidario
- Elegible: solo si `supporterPlayedThisTurn = false`
- Cuántos: 1 por turno

#### 4.6 Jugar carta de Entrenador: Estadio
- Elegible: solo si `stadiumPlayedThisTurn = false`
- El nuevo Estadio reemplaza al actual (el anterior se descarta)

#### 4.7 Jugar carta de Entrenador: Herramienta Pokémon
- Se elige un Pokémon propio que no tenga herramienta equipada
- La herramienta queda unida hasta que el Pokémon sea descartado
- Máximo 1 herramienta por Pokémon

#### 4.8 Unir Energía
- Elegible: solo si `energyAttachedThisTurn = false`
- 1 carta de Energía de la mano a cualquier Pokémon propio en juego (Activo o Banca)

#### 4.9 Retirar el Pokémon Activo
- Elegible: si `retreatedThisTurn = false` Y el Activo no está Dormido ni Paralizado
- Costo: descartar de ese Pokémon las cartas de Energía iguales a su costo de retirada
- Si el costo es 0: la retirada es gratuita
- El Activo va a la Banca (pierde condiciones especiales y efectos de ataques)
- Se elige un Pokémon de la Banca como nuevo Activo
- Después de retirarse se puede atacar con el nuevo Activo en el mismo turno

---

### 5. Evolución

**Condiciones para poder evolucionar:**

| Condición | Descripción |
|-----------|-------------|
| Turno mínimo | El Pokémon debe haber estado en juego desde el comienzo del turno actual (no entró en este turno) |
| Primer turno | Ningún jugador puede evolucionar en su primer turno |
| No doble evolución | Un Pokémon recién evolucionado no puede evolucionar de nuevo en el mismo turno |
| Nombre correcto | El texto "Evoluciona de [nombre]" debe coincidir exactamente con el nombre del Pokémon en juego |

**Efectos de evolucionar:**
- El Pokémon conserva: energías unidas, herramienta, contadores de daño
- El Pokémon pierde: todas las condiciones especiales, efectos de ataques previos
- El Pokémon evolucionado solo puede usar sus propios ataques y habilidades (no los del Pokémon previo)
- Se puede evolucionar el Pokémon Activo o los Pokémon en Banca

**Crítico para MVP:** ✅ Sí

---

### 6. Unión de Energía

- 1 carta de Energía por turno a cualquier Pokémon propio en juego
- La Energía Básica no tiene límite de copias en el mazo
- La Energía Especial tiene máximo 4 copias
- La energía se descarta junto con el Pokémon si este queda KO o se retira (las energías se descartan al retirarse solo si es parte del costo de retirada; las energías adicionales se mueven junto al Pokémon a la Banca)

---

### 7. Entrenadores

**Objeto:** efecto inmediato, se descarta. Ilimitados por turno. AS TÁCTICO es un subtipo de Objeto con la restricción de 1 por mazo.

**Partidario:** efecto inmediato, se descarta. Solo 1 por turno.

**Estadio:** permanece en juego en zona compartida. Solo 1 activo a la vez. Al jugar uno nuevo, el anterior se descarta.

**Herramienta Pokémon:** se une a un Pokémon. No se descarta al jugar (queda unida). Máximo 1 por Pokémon. Se descarta cuando el Pokémon es descartado.

---

### 8. Retirada

- El Pokémon Activo puede retirarse 1 vez por turno
- Costo de retirada: descartar del Pokémon activo esa cantidad de cartas de Energía
- Los Pokémon Dormidos o Paralizados **no pueden** retirarse
- Al ir a la Banca: se eliminan todas las condiciones especiales y efectos de ataques
- El jugador elige qué Pokémon de la Banca pasa a ser el nuevo Activo

---

### 9. Ataque

**Flujo completo (ver RF-01.3 para detalle):**

1. Verificar energía suficiente para el ataque elegido
2. Check de Confusión (si aplica)
3. Selecciones del ataque (objetivos, etc.)
4. Pre-requisitos (lanzamientos de moneda del ataque)
5. Efectos modificadores/canceladores externos
6. Cálculo de daño (ver sección 10)
7. Efectos post-daño

**El ataque finaliza el turno automáticamente.**

**Primer turno:** el jugador que empieza no puede atacar en su primer turno.

---

### 10. Cálculo de Daño

**Fórmula completa (en orden estricto):**

```
daño_final = ((daño_base + modificadores_atacante) × debilidad - resistencia + modificadores_defensor)
```

**Orden de operaciones:**

1. `daño = daño_base` (valor numérico indicado a la derecha del nombre del ataque)
2. `daño += modificadores_activos_sobre_atacante` (ej: buff de turno anterior: "+40 en tu próximo ataque")
3. Si `daño == 0` → no continuar con Debilidad/Resistencia (sin daño = sin modificadores)
4. `if defender.debilidad.tipo == atacante.tipo:` → `daño = daño × 2`
5. `if defender.resistencia.tipo == atacante.tipo:` → `daño = max(0, daño - 20)`
6. `daño += modificadores_activos_sobre_defensor` (ej: reducción por habilidad del defensor)
7. `contadores_de_daño = daño / 10` (truncar hacia abajo)

**Regla importante:** la Debilidad y la Resistencia **no se aplican** a daño sobre Pokémon en Banca (solo al Pokémon Activo).

**Tipos de Debilidad en XY1:** ×2 (duplica el daño)  
**Tipos de Resistencia en XY1:** −20 (resta 20 al daño, mínimo 0)

**Crítico para MVP:** ✅ Sí

---

### 11. Knockout

**Condición KO:** `contadores_de_daño × 10 ≥ HP_máximo`

**Resolución:**
1. El Pokémon y todas las cartas unidas (energías, herramienta, cartas de evolución debajo) van a la pila de descarte del dueño
2. El oponente toma 1 carta de Premio (o 2 si el KO fue un Pokémon-EX o Megaevolución-EX)
3. El dueño elige un Pokémon de su Banca como nuevo Activo
4. Si no hay Pokémon en Banca → ese jugador pierde

**Verificación de KO:** se verifica después de cada ataque y después del procesamiento entre turnos.

---

### 12. Condiciones Especiales

(Ver sección 1.5 del requirements.md para la tabla completa)

**Resumen de reglas de incompatibilidad:**

Las condiciones que usan **rotación de carta** (Dormido, Confundido, Paralizado) son mutuamente excluyentes. La más reciente reemplaza a la anterior.

Las condiciones con **marcador** (Quemado, Envenenado) son independientes y conviven con cualquiera de las otras.

**Orden de procesamiento entre turnos (no modificable):**
```
1. Envenenado  →  +1 contador de daño (sin moneda)
2. Quemado     →  lanzar moneda; cruz = +2 contadores de daño
3. Dormido     →  lanzar moneda; cara = despierta (girar carta)
4. Paralizado  →  si está paralizado desde el turno anterior = curar
```
Luego: verificar Habilidades "entre turnos" → verificar KO.

---

### 13. Victoria, Derrota y Muerte Súbita

| Condición | Descripción |
|-----------|-------------|
| Victoria por Premios | El jugador toma su última carta de Premio |
| Victoria por KO Total | El rival no tiene Pokémon en Banca para reemplazar al Activo derrotado |
| Derrota por Mazo Vacío | Al intentar robar al inicio del turno, el mazo está vacío |
| Muerte Súbita | Ambas condiciones de victoria ocurren simultáneamente → nueva partida con 1 Premio cada uno |

**Nota:** si un jugador gana en ambos sentidos (Premios + KO total), y el rival solo gana en uno, el primero gana.

---

### 14. Construcción de Mazos

**Reglas de validación (todas en el backend):**

| Regla | Detalle |
|-------|---------|
| Cantidad total | Exactamente 60 cartas |
| Copias por nombre | Máximo 4 (excepto Energía Básica: sin límite) |
| AS TÁCTICO | Máximo 1 en todo el mazo, sin importar cuál |
| Pokémon Básico | Al menos 1 |
| Expansión base | Set xy1 (obligatorio) |

**Nombre de carta para la regla de 4 copias:** el sufijo "-EX" forma parte del nombre. El nivel (Nv. X) no forma parte del nombre. El nombre del propietario sí forma parte del nombre.

---

### 15. Pokémon-EX

- Es un Pokémon Básico (se puede colocar directamente en juego)
- "-EX" es parte del nombre → puede haber 4 copias de Venusaur-EX y 4 de Venusaur en el mismo mazo
- Mayor HP y ataques más poderosos
- Al quedar KO: el oponente toma **2 cartas de Premio**
- Se juega y usa igual que cualquier otro Pokémon en todos los demás aspectos

---

### 16. AS TÁCTICO

- Subtipo de Objeto de alto impacto
- Restricción de construcción: máximo 1 en todo el mazo (sin importar qué carta específica de AS TÁCTICO sea)
- Durante el juego se usa como cualquier Objeto
- El Deck Builder valida esta restricción al guardar el mazo

---

### Reglas Críticas para el MVP (Priorización)

**Crítico — implementar en Fase 2/3:**
- Setup completo (incluyendo mulligan)
- Estructura del turno y todas sus fases
- Cálculo de daño con debilidad y resistencia
- KO y reemplazo de Pokémon Activo
- Condiciones especiales (las 5)
- 3 condiciones de victoria

**Importante — implementar en Fase 3/4:**
- Efectos básicos de ataques (daño a Banca, curación, descartes de Energía)
- Habilidades de Pokémon (las más comunes del set xy1)
- Efectos de Entrenadores comunes

**Puede simplificarse para MVP:**
- Efectos complejos de ataques individuales: El MVP debe permitir una partida completa jugable con cartas del set xy1.
  Se priorizará implementar correctamente las reglas generales del juego y un subconjunto controlado de efectos de cartas, documentando cualquier efecto no implementado.
---

## PARTE 2: Modelo de Dominio

### Entidades Principales

#### `CardTemplate` (Dato estático — caché de pokemontcg.io)
Representa la carta tal como viene de la API. Se almacena en DB una sola vez.

```
CardTemplate {
  apiId: String              // ID de pokemontcg.io (ej: "xy1-1")
  name: String               // Nombre completo de la carta
  supertype: CardSupertype   // POKEMON | TRAINER | ENERGY
  subtypes: List<String>     // ["Basic"], ["EX"], ["Item"], ["Supporter"], etc.
  hp: Integer                // Solo para Pokémon
  types: List<EnergyType>    // Tipo(s) del Pokémon
  evolvesFrom: String        // Nombre del Pokémon previo
  attacks: List<AttackTemplate>
  abilities: List<AbilityTemplate>
  weaknesses: List<WeaknessResistance>
  resistances: List<WeaknessResistance>
  retreatCost: Integer       // Número de Energías para retirarse
  isAceSp: boolean           // Es AS TÁCTICO
  imageUrl: String           // URL de la imagen
  setCode: String            // "xy1"
}
```

#### `AttackTemplate`
```
AttackTemplate {
  name: String
  cost: List<EnergyType>     // Tipos de energía requeridos
  baseDamage: Integer        // Daño base (0 si el ataque no hace daño directo)
  effectText: String         // Texto descriptivo del efecto
  effectType: AttackEffect   // Enum del tipo de efecto implementado
}
```

#### `Deck`
```
Deck {
  id: UUID
  playerId: UUID
  name: String
  cards: List<DeckCard>      // {cardTemplateId, quantity}
  isValid: boolean
  createdAt: Timestamp
  updatedAt: Timestamp
}
```

#### `Game` (Entidad de partida)
```
Game {
  id: UUID
  status: GameStatus         // WAITING | SETUP | ACTIVE | FINISHED
  player1Id: UUID
  player2Id: UUID
  currentTurnPlayerId: UUID
  currentPhase: TurnPhase    // DRAW | MAIN | ATTACK | BETWEEN_TURNS
  winnerId: UUID
  createdAt: Timestamp
  finishedAt: Timestamp
  activeStadiumCardId: String  // cardTemplateId del Estadio en juego
}
```

#### `GameState` (Estado completo persistido — puede ser JSON)
```
GameState {
  gameId: UUID
  turnNumber: Integer
  playerStates: Map<UUID, PlayerGameState>
  activeStadium: InPlayCard  // Estadio activo (null si no hay)
  turnFlags: TurnFlags
  log: List<GameLogEntry>
}
```

#### `PlayerGameState`
```
PlayerGameState {
  playerId: UUID
  activePokemon: InPlayPokemon        // Pokémon Activo
  bench: List<InPlayPokemon>          // 0-5 Pokémon en Banca
  hand: List<String>                  // cardTemplateIds en mano
  deck: List<String>                  // cardTemplateIds en mazo (en orden)
  discardPile: List<String>           // cardTemplateIds descartadas
  prizeCards: List<String>            // cardTemplateIds de cartas de Premio
  prizeCardsCount: Integer            // Solo esto se revela al rival
  handSize: Integer                   // Solo esto se revela al rival
}
```

#### `InPlayPokemon` (Estado dinámico — un Pokémon en juego)
```
InPlayPokemon {
  instanceId: UUID           // Identificador único de esta instancia en juego
  cardTemplateId: String     // Referencia a CardTemplate
  name: String               // Nombre completo del Pokémon
  maxHp: Integer
  damageCounters: Integer    // Contadores de daño acumulados
  attachedEnergies: List<String>       // cardTemplateIds de energías unidas
  attachedTool: String                 // cardTemplateId de herramienta (null si no hay)
  evolutionStack: List<String>         // cardTemplateIds debajo (historial de evolución)
  specialCondition: SpecialCondition   // NULL | ASLEEP | BURNED | CONFUSED | PARALYZED | POISONED
  isBurned: boolean                    // Independiente de specialCondition
  isPoisoned: boolean                  // Independiente de specialCondition
  turnEnteredPlay: Integer             // Turno en que entró en juego (para restricción evolución)
  attackEffectsActive: List<AttackEffect>  // Efectos de ataques activos sobre este Pokémon
}
```

#### `TurnFlags`
```
TurnFlags {
  energyAttachedThisTurn: boolean
  retreatedThisTurn: boolean
  supporterPlayedThisTurn: boolean
  stadiumPlayedThisTurn: boolean
  attackUsedThisTurn: boolean
  firstTurnOfGame: boolean
  firstTurnOfPlayer: boolean
  mulliganCountPlayer1: Integer
  mulliganCountPlayer2: Integer
}
```

---

### Value Objects

- `EnergyRequirement` — tipo y cantidad de Energía requerida para un ataque
- `WeaknessResistance` — tipo + modificador (×2 para debilidad, −20 para resistencia)
- `DamageCalculationContext` — encapsula todos los datos necesarios para calcular el daño de un ataque
- `AttackResult` — resultado del ataque: daño final, condiciones aplicadas, efectos

---

### Enums

```java
enum CardSupertype { POKEMON, TRAINER, ENERGY }
enum PokemonStage { BASIC, STAGE_1, STAGE_2, RESTORED, MEGA }
enum TrainerSubtype { ITEM, SUPPORTER, STADIUM, POKEMON_TOOL, ACE_SPEC }
enum EnergyType { GRASS, FIRE, WATER, LIGHTNING, PSYCHIC, FIGHTING, DARKNESS, METAL, FAIRY, DRAGON, COLORLESS }
enum SpecialCondition { ASLEEP, CONFUSED, PARALYZED } // mutuamente excluyentes
// isBurned y isPoisoned son boolean independientes
enum GameStatus { WAITING, SETUP, ACTIVE, FINISHED }
enum TurnPhase { DRAW, MAIN, ATTACK, BETWEEN_TURNS }
enum GameEndReason { PRIZES_COLLECTED, NO_POKEMON_LEFT, DECK_EMPTY, SUDDEN_DEATH_WIN }
enum AttackEffect { DAMAGE_BENCH, HEAL_SELF, APPLY_POISON, APPLY_BURN, APPLY_SLEEP, APPLY_PARALYSIS, APPLY_CONFUSION, DISCARD_ENERGY, FLIP_COINS, BUFF_NEXT_ATTACK }
```

---

### Distinción Clave: Dato Estático vs Estado Dinámico

| Concepto | Tipo | Descripción |
|----------|------|-------------|
| `CardTemplate` | Dato estático | La carta tal como existe. No cambia. Se cachea de pokemontcg.io. |
| `InPlayPokemon` | Estado dinámico | Una instancia de carta en juego. Tiene daño, energías, condiciones. Cambia en cada turno. |
| `DeckCard` | Referencia estática | La carta en el contexto de un mazo. Solo referencia al template + cantidad. |

El Game Engine trabaja siempre con `InPlayPokemon` (estado dinámico). Consulta `CardTemplate` solo para leer datos fijos (HP máximo, ataques disponibles, costo de retirada).

