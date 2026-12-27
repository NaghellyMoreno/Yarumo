# ADR 0005 — Grafo de personas para antecedentes y árbol

- **Estado:** Aceptada
- **Fecha:** 2026-12-27
- **Referencia:** docs/especificaciones.md, secciones 5.3, 7.1, RF-09 y RF-10

## Contexto
Los antecedentes familiares y el árbol genealógico necesitan representar parientes. Los pacientes iniciales no tienen parentesco entre sí, pero una persona agregada después podría unir sus ramas.

## Decisión
Modelar la familia como un grafo: `personas` + `filiaciones` (progenitor → hijo) + `parejas`. Los antecedentes se asocian a una persona, no a un paciente, y los parentescos se calculan, no se guardan.

## Consecuencias
- Un pariente existe una sola vez aunque sea relevante para varios pacientes.
- Las ramas se conectan solas al agregar una persona que las une.
- Hay que implementar y probar el cálculo de parentescos y la distribución por generaciones (T-60, T-61).
