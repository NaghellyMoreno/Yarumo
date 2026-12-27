# ADR 0003 — Sincronización propia (outbox + cursor) en lugar de PowerSync

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.3, 8 y RF-12

## Contexto
La app debe leer y escribir siempre en la base local y sincronizar al recuperar conexión. El plan gratuito de PowerSync se desactiva tras una semana sin uso, y el volumen de datos de una familia es pequeño.

## Decisión
Implementar una sincronización propia: outbox local para subir cambios y bajada por cursor (`seq_servidor`) por tabla.

## Consecuencias
- Sin dependencia de un servicio externo que pueda desactivarse.
- Hay que construir y probar la outbox, el cursor, la resolución de conflictos y la cola de archivos (T-33, T-34, T-38).
- Todas las tablas sincronizables llevan `version`, `actualizado_en`, `eliminado_en` y `seq_servidor`.
