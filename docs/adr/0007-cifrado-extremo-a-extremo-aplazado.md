# ADR 0007 — Cifrado de extremo a extremo: aplazado

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.3, 7.2 y RF-13

## Contexto
Los datos son médicos y sensibles, pero deben compartirse entre varios familiares con roles distintos por paciente. El cifrado de extremo a extremo complica ese reparto de acceso.

## Decisión
Aplazar el cifrado de extremo a extremo. Los datos se protegen con TLS, RLS, el cifrado del proveedor y el cifrado de la base local (SQLCipher con clave en Android Keystore).

## Consecuencias
- Compartir entre familiares y aplicar roles por paciente es más simple.
- El proveedor en la nube podría técnicamente acceder a los datos almacenados; el riesgo se reduce con RLS, cifrado del proveedor y la clave `service_role` solo en el Mac.
- La decisión puede revisarse con un ADR nuevo si cambian los requisitos.
