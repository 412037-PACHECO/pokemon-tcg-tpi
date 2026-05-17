# Pokémon TCG Digital — TPI Programación III

> Versión digital funcional del Juego de Cartas Coleccionables Pokémon  
> UTN Facultad Regional Córdoba — Tecnicatura Universitaria en Programación  
> Programación III — 2° Año, 3° Cuatrimestre

---

## Stack Tecnológico

| Capa | Tecnología |
|------|-----------|
| Backend | Java 21 + Spring Boot 3.x |
| Frontend | Angular 21+ |
| Base de Datos | PostgreSQL |
| Tiempo Real | WebSockets (STOMP sobre SockJS) |
| API Externa | pokemontcg.io v2 (set xy1, caché local obligatorio) |
| Testing | JUnit 5 + Mockito + JaCoCo |
| Documentación API | Swagger / OpenAPI 3 |
| Build | Maven |
| Control de Versiones | Git + GitHub + GitFlow |

---

## Estructura del Repositorio

```
pokemon-tcg-tpi/
+-- backend/
+-- frontend/
+-- docs/
�   +-- vision.md
�   +-- requirements.md
�   +-- domain-rules.md
�   +-- architecture.md
�   +-- api-spec.md
�   +-- websocket-events.md
�   +-- database-model.md
+-- .opencode/
�   +-- agents/
�   +-- skills/
�   +-- AGENT-CONVENTIONS.md
+-- AGENTS.md
+-- README.md
```
---

## Instrucciones de Instalación y Ejecución Local

### Prerrequisitos

- Java 21+
- Node.js 20+
- PostgreSQL 15+
- Maven 3.9+

### Backend

```bash
# 1. Clonar el repositorio
git clone <repo-url>
cd pokemon-tcg-tpi/backend

# 2. Configurar base de datos
# Crear base de datos en PostgreSQL:
# CREATE DATABASE pokemon_tcg;

# 3. Configurar variables de entorno (o editar application.yml)
export DB_URL=jdbc:postgresql://localhost:5432/pokemon_tcg
export DB_USERNAME=postgres
export DB_PASSWORD=tu_password
export POKEMONTCG_API_KEY=tu_api_key  # Opcional, mejora rate limits

# 4. Ejecutar migraciones y levantar
mvn spring-boot:run
```

Backend disponible en: `http://localhost:8080`  
Swagger UI: `http://localhost:8080/swagger-ui.html`

### Frontend

```bash
cd pokemon-tcg-tpi/frontend

# Instalar dependencias
npm install

# Levantar en modo desarrollo
npm start
```

Frontend disponible en: `http://localhost:4200`

---

## Diagrama de Arquitectura

```
┌─────────────────────────────────────────────────────┐
│                   FRONTEND (Angular)                  │
│  ┌──────────┐  ┌──────────┐  ┌────────────────────┐ │
│  │  Lobby   │  │  Deck    │  │   Game Board       │ │
│  │Component │  │ Builder  │  │   (Tablero)        │ │
│  └────┬─────┘  └────┬─────┘  └────────┬───────────┘ │
│       │              │                 │              │
│       └──────────────┴────────┬────────┘             │
│                               │                       │
│              HTTP REST        │     WebSocket          │
└───────────────────────────────┼───────────────────────┘
                                │
┌───────────────────────────────┼───────────────────────┐
│              BACKEND (Spring Boot)                     │
│                               │                       │
│  ┌────────────────────────────┴──────────────────┐   │
│  │          API Layer (REST + WebSocket)          │   │
│  └────────────────┬──────────────────────────────┘   │
│                   │                                   │
│  ┌────────────────┴──────────────────────────────┐   │
│  │              Service Layer                    │   │
│  │  ┌─────────────┐  ┌──────────┐  ┌──────────┐ │   │
│  │  │ DeckService │  │GameSvc   │  │CardSvc   │ │   │
│  │  └─────────────┘  └────┬─────┘  └──────────┘ │   │
│  └───────────────────────┬┘───────────────────────┘  │
│                           │                           │
│  ┌────────────────────────┴──────────────────────┐   │
│  │              GAME ENGINE (Facade)              │   │
│  │  ┌──────────────┐  ┌─────────────────────┐   │   │
│  │  │  TurnManager │  │   RuleValidator      │   │   │
│  │  ├──────────────┤  ├─────────────────────┤   │   │
│  │  │DamageCalc.   │  │ StatusEffectManager  │   │   │
│  │  ├──────────────┤  ├─────────────────────┤   │   │
│  │  │AttackResolver│  │VictoryConditionChkr  │   │   │
│  │  └──────────────┘  └─────────────────────┘   │   │
│  └────────────────────────────────────────────────┘  │
│                           │                           │
│  ┌────────────────────────┴──────────────────────┐   │
│  │        Repository Layer (Spring Data JPA)      │   │
│  └────────────────────────┬──────────────────────┘   │
└───────────────────────────┼───────────────────────────┘
                            │
┌───────────────────────────┼───────────────────────────┐
│              PostgreSQL   │    pokemontcg.io v2        │
│  (estado partida, mazos,  │    (solo Deck Builder,     │
│   cartas cacheadas, log)  │     con caché local)       │
└───────────────────────────┴───────────────────────────┘
```

---

## Documentación Técnica

Ver carpeta `/docs/`:

- [Visión del sistema](docs/vision.md)
- [Requerimientos](docs/requirements.md)
- [Reglas de dominio](docs/domain-rules.md)
- [Arquitectura](docs/architecture.md)
- [API REST](docs/api-spec.md)
- [Eventos WebSocket](docs/websocket-events.md)
- [Modelo de base de datos](docs/database-model.md)

---

## Workflow Git (GitFlow)

- `main` — código en producción (releases)
- `develop` — integración continua
- `feature/nombre` — nuevas funcionalidades
- `bugfix/nombre` — correcciones
- `release/vX.Y` — preparación de entrega

---

## Cobertura de Tests

Ejecutar reporte JaCoCo:

```bash
cd backend
mvn test jacoco:report
# Reporte en: target/site/jacoco/index.html
```

Targets mínimos:
- Global: ≥ 80%
- RuleValidator: ≥ 90%
- DamageCalculator: ≥ 90%
- StatusEffectManager: ≥ 90%


