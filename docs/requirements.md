# docs/requirements.md — Requerimientos Refinados

## Requerimientos Funcionales

---

### RF-01 — Motor de Juego (MUST — Crítico)

**Descripción:** Núcleo del sistema. Todo debe ejecutarse y validarse en el backend.

#### RF-01.1 — Preparación de la Partida (MUST)
- El sistema baraja el mazo de cada jugador de forma aleatoria (Fisher-Yates en el servidor)
- Cada jugador roba 7 cartas iniciales
- El sistema detecta si un jugador no tiene Pokémon Básico en mano → dispara flujo de mulligan
- **Mulligan:** el jugador sin básico muestra su mano, baraja y vuelve a robar 7. Por cada mulligan de un jugador, su oponente roba 1 carta extra al final
- Se repite hasta que ambos tengan al menos un Básico
- Cada jugador coloca su Pokémon Activo (1) y hasta 5 en Banca, boca abajo
- Cada jugador toma las primeras 6 cartas del mazo como cartas de Premio (ocultas)
- Se determina quién empieza (lanzamiento de moneda simulado en backend)
- Ambos jugadores revelan sus Pokémon → la partida comienza

*Dependencias:* RF-04 (mazo válido debe existir)

#### RF-01.2 — Estructura del Turno (MUST)
- **Fase DRAW:** el jugador activo roba 1 carta. Si el mazo está vacío al intentar robar → ese jugador pierde. Excepción: el jugador que empieza no roba en su primer turno
- **Fase MAIN (acciones opcionales, en cualquier orden):**
  - Colocar Pokémon Básicos en Banca (ilimitados, hasta max 5 en banca)
  - Evolucionar Pokémon (con restricciones de turno)
  - Unir 1 carta de Energía por turno a cualquier Pokémon propio
  - Jugar cartas de Entrenador: Objetos (ilimitados), 1 Partidario por turno, 1 Estadio por turno
  - Retirar el Pokémon Activo pagando su costo de retirada (1 vez por turno)
  - Usar Habilidades de Pokémon propios (ilimitadas, no son ataques)
- **Fase ATTACK:** el jugador puede atacar con su Pokémon Activo. Prohibido en el primer turno del jugador que empieza. El ataque finaliza el turno automáticamente
- **Fase BETWEEN_TURNS:** procesamiento de condiciones especiales antes del siguiente turno

*Dependencias:* RF-01.1, RF-02

#### RF-01.3 — Sistema de Ataque: Secuencia de 7 Pasos (MUST)

El motor ejecuta los ataques en este orden estricto (Chain of Responsibility):

1. Verificar que el Pokémon Activo tenga la Energía requerida por el ataque
2. Si el atacante está **Confundido**: lanzar moneda. Cruz → ataque falla, atacante recibe 3 contadores de daño, turno termina
3. El jugador realiza las selecciones que exija el ataque (elegir objetivo, etc.)
4. Ejecutar requisitos previos del ataque (lanzamientos de moneda indicados en el texto)
5. Aplicar efectos que puedan modificar o cancelar el ataque (efectos de ataques del turno anterior del rival)
6. **Cálculo y aplicación del daño** (en este sub-orden):
   - Daño base de la carta
   - Modificadores por efectos activos sobre el atacante (ej: buff de turno anterior propio)
   - Aplicar Debilidad del defensor (×2 al daño total hasta este punto)
   - Aplicar Resistencia del defensor (−20 al daño). Mínimo 0
   - Modificadores por efectos activos sobre el defensor (ej: reducción por habilidad)
   - Colocar 1 contador de daño por cada 10 puntos resultantes
7. Aplicar efectos posteriores al daño: condiciones especiales infligidas, descartes de Energía, daño a Pokémon en Banca, curación

*Dependencias:* RF-01.2, RF-02

#### RF-01.4 — Proceso de Knockout (MUST)
- Un Pokémon queda KO cuando `contadores_de_daño × 10 ≥ HP`
- El Pokémon y todas las cartas unidas (energías, herramienta) se descartan a la pila de descarte del dueño
- El oponente toma 1 carta de Premio (2 si el KO fue a un Pokémon-EX)
- El dueño debe elegir un Pokémon de su Banca como nuevo Activo
- Si el dueño no tiene Pokémon en Banca → ese jugador pierde la partida

*Dependencias:* RF-01.3

#### RF-01.5 — Condiciones Especiales (MUST)
Cada condición tiene reglas de aplicación, incompatibilidad y procesamiento:

| Condición | Efecto | Marcador |
|-----------|--------|---------|
| Dormido | No puede atacar ni retirarse. Entre turnos: cara=despierta, cruz=sigue dormido | Rotación carta |
| Quemado | Entre turnos: lanzar moneda, cruz=2 contadores de daño | Marcador especial |
| Confundido | Al intentar atacar: lanzar moneda, cruz=ataque falla+3 contadores sobre sí mismo | Rotación carta |
| Paralizado | No puede atacar ni retirarse. Se cura automáticamente entre turnos al final del turno en que fue paralizado | Rotación carta |
| Envenenado | Entre turnos: 1 contador de daño automático (sin moneda) | Marcador especial |

**Incompatibilidades:**
- Dormido, Confundido y Paralizado son mutuamente excluyentes (la más reciente reemplaza a la anterior)
- Quemado y Envenenado son independientes y coexisten con cualquiera de las otras tres
- Un Pokémon puede estar simultáneamente: Quemado + Envenenado + (Dormido | Confundido | Paralizado)

**Orden de procesamiento entre turnos (fijo):**
1. Envenenado → aplicar 1 contador
2. Quemado → lanzar moneda, aplicar 2 contadores si cruz
3. Dormido → lanzar moneda, curar si cara
4. Paralizado → curar si lleva desde el turno anterior

Luego verificar KO por daño acumulado.

**Curación de condiciones:** todas se eliminan cuando el Pokémon se retira a la Banca o evoluciona.

*Dependencias:* RF-01.2, RF-01.3

#### RF-01.6 — Condiciones de Victoria y Derrota (MUST)
- **Victoria por Premios:** un jugador toma su última carta de Premio
- **Victoria por KO total:** el oponente no tiene Pokémon para reemplazar al Activo derrotado
- **Derrota por mazo vacío:** al intentar robar al inicio del turno, el mazo está vacío
- **Muerte Súbita:** si ambas condiciones de victoria se cumplen simultáneamente → nueva partida con 1 carta de Premio cada uno. Se repite hasta un ganador

---

### RF-02 — Tipos de Cartas (MUST)

#### RF-02.1 — Pokémon Básico (MUST)
Tiene: HP, hasta 2 ataques, debilidad (tipo + ×2), resistencia (tipo + −20), costo de retirada
Puede ser colocado directamente en Banca o como Activo desde la mano

#### RF-02.2 — Cartas de Evolución (MUST)
- Fase 1: evoluciona de un Básico. Fase 2: evoluciona de un Fase 1
- Restricciones: no en el turno que el Pokémon entró en juego; no en el primer turno del jugador
- Al evolucionar: conserva energías, herramientas y contadores de daño; pierde condiciones especiales y efectos de ataques
- El Pokémon evolucionado no puede volver a evolucionar en el mismo turno

#### RF-02.3 — Pokémon-EX (MUST)
- Pokémon Básico con mayor HP y ataques más poderosos
- "-EX" es parte del nombre (ej: Venusaur-EX ≠ Venusaur)
- Al quedar KO: el oponente toma 2 cartas de Premio

#### RF-02.4 — Energía Básica (MUST)
- Sin límite de copias en el mazo
- Se puede unir 1 por turno a cualquier Pokémon propio en juego
- Tipos: Planta, Fuego, Agua, Rayo, Psíquica, Lucha, Oscura, Metálica, Hada, Incolora, Dragón

#### RF-02.5 — Energía Especial (MUST — a nivel de modelo)
- Máximo 4 copias en el mazo
- Tiene efectos adicionales según el texto de la carta

#### RF-02.6 — Entrenador: Objeto (MUST)
- Se puede jugar ilimitadas veces por turno
- Efecto inmediato, luego se descarta

#### RF-02.7 — Entrenador: AS TÁCTICO (MUST)
- Subtipo especial de Objeto de alto impacto
- Máximo 1 en todo el mazo (sin importar cuál sea)
- El Deck Builder valida esta restricción

#### RF-02.8 — Entrenador: Partidario (MUST)
- Solo 1 por turno
- Efecto inmediato, luego se descarta

#### RF-02.9 — Entrenador: Estadio (MUST)
- Solo 1 por turno; permanece en juego (zona compartida)
- Reemplaza al Estadio anterior si hubiera

#### RF-02.10 — Entrenador: Herramienta Pokémon (MUST)
- Se une a un Pokémon (máximo 1 por Pokémon)
- Permanece hasta que el Pokémon sea descartado

#### RF-02.11 — Pokémon Megaevolución (COULD — Opcional +puntos)
- Evolución de un Pokémon-EX
- Al convertirse en Mega: el turno del jugador termina inmediatamente
- Al quedar KO: el oponente toma 2 cartas de Premio

---

### RF-03 — Gestión del Juego (MUST)

#### RF-03.1 — Ciclo de Vida de Partida (MUST)
- Crear partida (matchmaking entre 2 jugadores)
- Estados: WAITING → SETUP → ACTIVE (DRAW→MAIN→ATTACK→BETWEEN_TURNS) → FINISHED
- Gestión de turnos y orden correcto

#### RF-03.2 — Backend como Fuente de Verdad (MUST)
- El frontend no toma decisiones de juego
- Toda acción se envía al backend, el backend valida y responde con el nuevo estado

#### RF-03.3 — Log de Partida (MUST)
- Log inmutable de todos los eventos: turno, jugador, acción, resultado
- Utilizable para auditoría, revisión y reconexión

#### RF-03.4 — Persistencia Automática (MUST)
- Guardar estado completo luego de cada acción relevante

#### RF-03.5 — Sin Llamadas Externas en Partida (MUST)
- El motor de juego usa solo datos del caché local (no llama a pokemontcg.io durante una partida)

#### RF-03.6 — Chat (COULD — Opcional)
#### RF-03.7 — Ranking / Historial (COULD — Opcional)

---

### RF-04 — Construcción de Mazos (MUST)

#### RF-04.1 — Expansión Base Obligatoria (MUST)
- Set XY (código xy1), 146 cartas, lanzado el 05/02/2014

#### RF-04.2 — Búsqueda de Cartas (MUST)
- Consumir pokemontcg.io v2 filtrando por set=xy1
- Almacenar resultado en caché local (base de datos)
- Búsqueda en deck builder usa solo el caché

#### RF-04.3 — Validación del Mazo (MUST)
- Exactamente 60 cartas
- Máximo 4 copias del mismo nombre (excepto Energía Básica: sin límite)
- Máximo 1 carta de AS TÁCTICO en todo el mazo
- Al menos 1 Pokémon Básico

#### RF-04.4 — CRUD de Mazos (MUST)
- Crear, editar, eliminar y listar mazos por jugador

#### RF-04.5 — Interfaz Visual (MUST)
- Contador de cartas (X/60)
- Indicador de copias por carta y límites
- Errores de validación descriptivos y accionables

---

### RF-05 — Persistencia del Estado (MUST)

Estado persistido tras cada acción relevante incluye:
- Pokémon Activo y Banca de cada jugador (con energías, herramienta, daño, condiciones)
- Manos de ambos jugadores
- Mazo de cada jugador (con orden)
- Pilas de descarte
- Cartas de Premio
- Contadores de daño por Pokémon
- Condiciones especiales activas
- Flags del turno: fase actual, acciones ya realizadas (energía unida, retirada hecha, Partidario jugado, etc.)

---

### RF-06 — Comunicación en Tiempo Real (MUST)

- WebSockets bidireccionales (STOMP sobre SockJS recomendado con Spring)
- Sincronizar estado luego de cada acción válida (broadcast a ambos jugadores)
- Notificar eventos: inicio de turno, KO, toma de Premio, condición especial, fin de partida
- Reconexión: el cliente puede reconectarse y recibir el estado actual completo

---

### RF-07 — Interfaz de Usuario (MUST)

- Lobby: crear y unirse a partidas
- Tablero dividido en zonas: Activo rival, Banca rival, mazo rival, Premios rival, descarte rival / zona compartida (Estadio) / Activo propio, Banca propia, mazo propio, Premios propios, descarte propio / Mano propia
- Drag & drop para: colocar Básicos en Banca, unir Energías, equipar Herramientas, jugar Entrenadores
- Visualización en tiempo real: HP actual/máximo, contadores de daño, energías unidas, herramienta equipada, condición especial (con rotación visual para Dormido/Confundido/Paralizado, marcador para Quemado/Envenenado), cartas de Premio propias y del rival (cantidad), cantidad de cartas en mano del rival (sin revelar contenido)
- Panel de acciones contextual: Evolucionar, Unir Energía, Jugar Entrenador, Retirar, Atacar, Finalizar Turno (cada botón habilitado/deshabilitado según fase y acciones realizadas)
- Log de acciones visible durante la partida
- Notificaciones visuales de eventos relevantes
- Soporte para Habilidades de Pokémon desde el tablero

---

## Requerimientos No Funcionales

### RNF-01 — Rendimiento
- Acciones de juego: tiempo de respuesta promedio < 200ms
- Búsqueda de cartas (en caché local): < 500ms
- Frontend: renderizado e interacciones fluidas

### RNF-02 — Calidad del Código
- Java 21 convenciones, principios SOLID (especialmente SRP)
- Game Engine completamente aislado del transporte (REST/WebSocket)
- Componentes independientes y testeables: RuleValidator, DamageCalculator, StatusEffectManager, VictoryConditionChecker, TurnManager
- Maven para gestión de dependencias
- Angular 21+ con TypeScript estricto, arquitectura por componentes y servicios
- Compatible: desktop y tablet; Chrome, Firefox, Safari, Edge

### RNF-03 — Testing
- JUnit 5 + Mockito para tests unitarios
- JaCoCo para cobertura: ≥80% global
- RuleValidator, DamageCalculator, StatusEffectManager: ≥90%
- Tests de integración: partida completa, mulligan múltiple, evolución, KO, victoria
- Tests E2E mínimos: crear mazo → unirse a partida → ejecutar un turno

### RNF-04 — Patrones de Diseño
Ver `architecture.md` para detalle de aplicación.
- State: estados de partida y fases de turno
- Strategy: efectos de cartas de Entrenador y ataques
- Chain of Responsibility: pipeline de resolución del ataque (7 pasos RF-01.3)
- Observer: eventos de juego → notificaciones WebSocket
- Repository: acceso a datos
- Facade: GameEngine como API interna

### RNF-05 — Seguridad
- Sin librerías con vulnerabilidades críticas o altas conocidas
- Toda validación en backend (frontend solo complementaria)
- La mano del oponente nunca se envía al cliente (solo la cantidad)
- El orden del mazo y contenido de cartas de Premio permanecen ocultos
- Validación de todas las entradas y manejo adecuado de errores
- JWT (COULD — Opcional)

### RNF-06 — Usabilidad
- Interfaz intuitiva
- Mensajes de error claros y accionables (ej: "No puedes atacar: te falta 1 Energía de Fuego")
- Feedback visual inmediato: botones habilitados/deshabilitados, highlights de targets válidos
- Transiciones fluidas entre estados

