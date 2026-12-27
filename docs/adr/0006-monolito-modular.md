# ADR 0006 — Monolito modular

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.2 y 5.3

## Contexto
El sistema lo usa una sola familia (2 pacientes, 3 a 4 familiares) y lo desarrolla una sola persona.

## Decisión
Construir cada componente como un monolito modular con arquitectura limpia (dominio, datos, presentación), en lugar de microservicios.

## Consecuencias
- Menos piezas que desplegar, operar y depurar.
- Los límites entre módulos se mantienen con la regla de dependencias `presentación → dominio ← datos`.
- Si la escala cambia, los módulos bien separados permiten extraer partes más adelante.
