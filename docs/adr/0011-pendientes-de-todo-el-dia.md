# ADR 0011 — Pendientes de todo el día y recordatorios por celular

- **Estado:** Aceptada
- **Fecha:** 2027-01-02
- **Referencia:** docs/especificaciones.md, RF-06 y sección 7.1; tarea T-18

## Contexto
La hora de un pendiente es opcional, pero `fecha_hora` guarda siempre fecha y hora. Una hora convenida, como la
medianoche, se confundiría con una cita real a esa hora. RF-06 pide además recordatorios locales.

## Decisión
- `pendientes` tiene una columna nueva, `todo_el_dia`. Si es verdadera, de `fecha_hora` solo cuenta el día.
- En ese caso `fecha_hora` se guarda al mediodía local. Así, un familiar en otro país de América o Europa ve el
  mismo día.
- Un pendiente de todo el día avisa a las 18:00 del día anterior y a las 7:00 del mismo día, y vence cuando
  termina el día.
- Los recordatorios están en `recordatorios`, una tabla local que no se sincroniza: cada familiar elige los
  suyos, también si es lector.

## Consecuencias
- Room pasa a la versión 4 y Supabase tiene una migración nueva. Debe aplicarse antes de T-33, porque la outbox
  ya envía `todo_el_dia`.
- Al reinstalar la app o cambiar de celular hay que volver a elegir los recordatorios.

## Limitaciones conocidas
- En Asia y Oceanía el mediodía de Colombia ya es el día siguiente, así que allí se vería un día después.
