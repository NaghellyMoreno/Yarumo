# ADR 0008 — Pocos módulos Gradle al inicio

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.3 y 10

## Contexto
El desarrollo se hace en un Mac de 8 GB de RAM, donde muchos módulos Gradle hacen más lenta la compilación.

## Decisión
Empezar con pocos módulos Gradle: `app`, `core-domain` y `core-data`. Las funcionalidades se separan por paquetes dentro de `app`.

## Consecuencias
- Compilaciones más rápidas en el Mac de 8 GB.
- La separación por capas se mantiene igual (`core-domain` en Kotlin puro).
- Se separan más módulos cuando la compilación o el acoplamiento lo hagan necesario, registrándolo en un ADR nuevo.
