# ADR 0001 — Kotlin + Jetpack Compose

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 1.1, 5.3 y 6.1

## Contexto
La app es solo para Android (sin iPhone ni web) y necesita grabar audio en un servicio en primer plano, sincronizar en segundo plano y proteger claves en el dispositivo. Debe ser liviana: APK < 40 MB y fluida con 2 GB de RAM.

## Decisión
Desarrollar la app nativa en Kotlin con Jetpack Compose y Material 3.

## Consecuencias
- Acceso directo a la grabación (`MediaRecorder`), WorkManager y Android Keystore.
- APK liviano, sin el peso de un framework multiplataforma.
- iPhone queda fuera de alcance; el camino futuro es Kotlin Multiplatform (sección 1.3).
