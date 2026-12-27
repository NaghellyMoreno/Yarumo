# ADR 0002 — Supabase gratuito como único proveedor en la nube

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.3, 6.3 y 7.2

## Contexto
El presupuesto mensual es 0 y el proyecto necesita base de datos compartida, autenticación, almacenamiento de archivos y control de acceso por paciente, sin mantener un servidor propio.

## Decisión
Usar Supabase en su plan gratuito como único proveedor en la nube: Postgres estándar, Auth, Storage y seguridad a nivel de fila (RLS).

## Consecuencias
- Sin servidor propio que mantener; el control de acceso vive en políticas RLS con pruebas automáticas.
- Límites del plan gratuito: 500 MB de base, 1 GB de archivos, 50 MB por archivo, pausa tras 7 días de poca actividad y sin copias automáticas.
- Mitigaciones: el procesador del Mac se conecta a diario, los audios se mueven al Mac tras transcribirse y las copias semanales (RF-14) son obligatorias.
- Al ser Postgres estándar, se puede pasar a un plan pago cambiando solo adaptadores (sección 1.3).
