# ADR 0004 — IA local en el Mac

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.3, 6.2, RF-08 y 13.2

## Contexto
El presupuesto es 0 y la información es médica y privada. Los servicios de IA gratuitos pueden usar los datos para entrenamiento.

## Decisión
Ejecutar OCR, transcripción, extracción y resúmenes con modelos locales en el MacBook, mediante el procesador `yarumo_worker`. Los modelos concretos se eligen con pruebas en la etapa 0 (T-03 a T-07).

## Consecuencias
- Ningún dato médico sale hacia servicios de IA.
- El procesamiento depende de que el Mac esté encendido; la app funciona sin IA mientras tanto.
- Con 8 GB de RAM se carga un solo modelo a la vez y los documentos largos se procesan por fragmentos.
- Se puede cambiar a un servicio en la nube cambiando solo adaptadores (sección 1.3).
