# docs/vision.md — Visión General del Sistema

## 1. Qué se debe construir

Una **versión digital funcional del Pokémon TCG** (Trading Card Game) para dos jugadores en tiempo real. El sistema permite a dos jugadores construir mazos con cartas reales del set XY1 (obtenidas de pokemontcg.io), unirse a partidas, y jugar una partida completa respetando las reglas oficiales del reglamento XY (XY1 Rulebook).

La aplicación es una arquitectura cliente-servidor donde:
- El **backend** (Java 21 + Spring Boot) es la única fuente de verdad del estado del juego
- El **frontend** (Angular 21+) es una capa de presentación que muestra el estado y envía intenciones de acción
- La comunicación durante la partida ocurre vía **WebSockets**
- El **Deck Builder** consume pokemontcg.io v2 y almacena las cartas en caché local

---

## 2. Objetivo Académico y Técnico

### Objetivo Académico
Demostrar dominio de los conceptos de Programación III mediante el desarrollo de una aplicación full-stack completa que integre:
- Arquitectura cliente-servidor con API REST y WebSockets
- Diseño orientado a objetos con patrones de diseño (State, Strategy, Chain of Responsibility, Observer, Repository, Facade)
- Principios SOLID aplicados en un dominio complejo
- Testing unitario e integración con cobertura verificable
- Control de versiones con GitFlow

### Objetivo Técnico
Construir un motor de juego correcto, modular y testeable que:
- Valide todas las acciones de juego en el backend
- Persista el estado completo luego de cada acción
- Sincronice ambos clientes en tiempo real
- Soporte reconexión de jugadores desconectados

---

## 3. Alcance Obligatorio (MVP)

El MVP debe permitir una **partida completa de inicio a fin**:

### Módulo de Cartas y Caché
- Consumo de pokemontcg.io v2 filtrando por set xy1 (146 cartas)
- Almacenamiento local en base de datos (caché obligatorio)
- El motor de juego NO llama a la API externa durante una partida

### Deck Builder
- Búsqueda y filtrado de cartas del set xy1
- Construcción de mazo con validaciones:
  - Exactamente 60 cartas
  - Máximo 4 copias del mismo nombre (excl. Energía Básica)
  - Máximo 1 AS TÁCTICO
  - Al menos 1 Pokémon Básico
- CRUD de mazos por jugador (crear, editar, eliminar, listar)

### Gestión de Partida
- Lobby: crear partida y unirse a partida disponible
- Setup inicial: barajar, robar 7 cartas, mulligan, colocar Pokémon, cartas de Premio, revelar
- Estados de partida: WAITING → SETUP → ACTIVE → FINISHED
- Ciclo de turnos: DRAW → MAIN → ATTACK → BETWEEN_TURNS

### Motor de Juego (completo)
- Estructura del turno y todas sus fases
- Todos los tipos de carta modelados y con comportamiento correcto
- Sistema de ataque con secuencia de 7 pasos (RF-01c)
- Cálculo de daño: base + modificadores + debilidad (×2) + resistencia (−20)
- Condiciones especiales: Dormido, Quemado, Confundido, Paralizado, Envenenado
- Proceso de knockout y reemplazo del Pokémon Activo
- Condiciones de victoria y derrota (3 condiciones)
- Muerte Súbita

### Comunicación en Tiempo Real
- WebSockets para sincronizar estado entre jugadores
- Notificaciones de eventos de juego
- Reconexión con restauración del estado

### Frontend (Tablero Interactivo)
- Tablero dividido en zonas de juego
- Drag & drop para acciones (colocar, unir energía, equipar herramientas)
- Panel de acciones contextual (habilitado/deshabilitado por fase)
- Visualización de HP, contadores, condiciones especiales
- Log de acciones cronológico

### Testing
- Tests unitarios con JUnit/Mockito (cobertura ≥80% global, ≥90% en componentes críticos)
- Tests de integración para casos de uso principales
- Al menos 1 test E2E cubriendo el flujo completo

### Entregables de Documentación
- README con instrucciones de instalación y diagrama de arquitectura
- Script SQL completo con migraciones y seed data
- Especificación Swagger/OpenAPI
- Reporte JaCoCo

---

## 4. Qué queda fuera del MVP inicial

Las siguientes funcionalidades son **opcionales** y solo deben implementarse si todos los requerimientos obligatorios están completos:

| Funcionalidad | Justificación de exclusión del MVP |
|---|---|
| Autenticación JWT | El TPI lo marca explícitamente como opcional |
| Chat entre jugadores | Opcional según RF-03 |
| Sistema de ranking / historial | Opcional según RF-03 |
| Pokémon Megaevolución | Opcional según RF-02, suma puntos extra |
| Expansiones adicionales al set xy1 | Opcional, el TPI solo exige xy1 como base |
| Animaciones para ataques/evoluciones/knockouts | Opcional según RF-07 |
| Mazo temático como seed data | Opcional con +10 puntos |

### Simplificaciones válidas en el MVP

- **Habilidades (Abilities):** modelar el soporte de habilidades en el motor, pero implementar solo las habilidades de las cartas más comunes del set xy1. No es necesario implementar el 100% de los textos de las 146 cartas para el MVP.
- **Efectos de Entrenadores:** igual que habilidades. Priorizar los Entrenadores más comunes del set xy1.
- **Ambigüedad sobre efectos individuales de cartas:** ver decisión en `domain-rules.md` sobre el enfoque para textos de ataques.

---

## 5. Principios Guía del Proyecto

1. **Backend como única fuente de verdad:** toda acción se valida en el servidor. El frontend solo presenta y envía intenciones.
2. **Spec Driven Development:** especificar antes de implementar. Los archivos en `/docs/` son la guía.
3. **Evitar sobreingeniería:** implementar lo que el TPI exige. Los patrones de diseño se aplican donde resuelven un problema concreto, no por cumplir un checklist.
4. **Prioridad absoluta:** requerimientos obligatorios antes que opcionales.
5. **Game Engine aislado del transporte:** el motor de juego no sabe nada de REST ni WebSocket.
6. **Persistencia después de cada acción relevante:** el estado debe poder reconstruirse ante cualquier falla.

