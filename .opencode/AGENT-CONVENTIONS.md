# AGENT-CONVENTIONS.md

## Gobernanza global

- El backend es la única fuente de verdad.
- El frontend solo renderiza estado y envía intenciones.
- No mover reglas de juego al frontend.
- No exponer información oculta del oponente.
- No llamar `pokemontcg.io` durante partidas activas.
- No agregar dependencias sin justificación explícita.
- Mantener cambios pequeños, cohesivos y alineados a specs/docs.
- Priorizar MVP obligatorio antes de opcionales.

## Definition of Done (mínima)

1. Alcance validado contra tarea y documentación relevante.
2. Cambios limitados al mínimo necesario.
3. Documentación y reglas del dominio respetadas.
4. Tests/validaciones ejecutadas cuando corresponda al cambio.
5. Review técnico realizado (consistencia, riesgos, límites).
6. Reporte final claro con qué cambió y riesgos pendientes.

