# ADR 0010 — Especialidades por grupo

- **Estado:** Aceptada
- **Fecha:** 2027-01-02
- **Referencia:** docs/especificaciones.md, RF-02 y secciones 7.1 y 7.2; tarea T-16

## Contexto
RF-02 pide un catálogo de especialidades editable sin cambiar código. La tabla `especialidades` era una sola
para todos los grupos y de solo lectura: si un grupo la editara, cambiaría lo que ven los demás.

## Decisión
- **Globales** (`especialidades.grupo_id` nulo): las del catálogo inicial. Son de solo lectura para todos.
- **Propias** (`grupo_id` con valor): las crea y edita el administrador del grupo, y solo las ve ese grupo.
- **Ajustes** (`ajustes_especialidad`): una fila por grupo y especialidad global, con `nombre_visible`, `orden`
  y `activa`. Un `nombre_visible` u `orden` nulo conserva el valor global.
- Las especialidades se ocultan, no se borran. Lo que ya está en una oculta se conserva. "General / Otras" no
  se puede ocultar, porque es la que se propone al agregar un documento.
- El `id` de un ajuste se calcula a partir del grupo y la especialidad. Así, dos celulares sin conexión que
  ajustan la misma especialidad crean la misma fila y no chocan al sincronizar. Es una excepción a la
  convención de usar UUID v7.
- Un trigger rechaza usar en un registro la especialidad de otro grupo: la llave foránea no lo impide.

## Consecuencias
- Cada familia adapta su catálogo sin afectar a las demás.
- Leer el catálogo exige combinar dos tablas. Solo lo hace el repositorio; las pantallas ven una lista.
- Room pasa a la versión 2. La siguiente migración, la de búsqueda de T-17, usa la 3.

## Limitaciones conocidas
- **Administrador del grupo:** el acceso se concede por paciente, no por grupo. Por eso basta con administrar
  un paciente para cambiar el catálogo de todo el grupo. Se revisa en T-35.
- Si dos administradores crean sin conexión una especialidad propia con el mismo nombre, quedan las dos: el
  nombre repetido se comprueba en el celular, no en la base.
