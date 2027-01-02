-- CHECK, llaves foráneas e índices únicos.
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(35);

-- Datos ficticios mínimos. No dependen de seed.sql.
insert into auth.users (id, email) values ('00000000-0000-7000-8000-0000000f0009', 'prueba-restricciones@example.com');
insert into grupos_familiares (id, nombre) values ('00000000-0000-7000-8000-0000000f0001', 'Grupo ficticio');
insert into perfiles (id, nombre_visible, grupo_id) values ('00000000-0000-7000-8000-0000000f0009', 'Usuaria ficticia', '00000000-0000-7000-8000-0000000f0001');
insert into personas (id, grupo_id, nombres, apellidos, sexo, es_paciente) values
  ('00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0001', 'Ficticia', 'Uno', 'x', true),
  ('00000000-0000-7000-8000-0000000f0003', '00000000-0000-7000-8000-0000000f0001', 'Ficticia', 'Dos', 'x', false);
insert into filiaciones (id, hijo_id, progenitor_id, tipo) values
  (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0003', 'biologica');
insert into accesos (id, paciente_id, usuario_id, rol, estado) values
  (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0009', 'administrador', 'activo');

select throws_ok(
  $$insert into personas (id, grupo_id, nombres, apellidos, sexo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0001', '  ', '', 'x')$$,
  '23514', null, 'Rechaza una persona sin nombre'
);

select throws_ok(
  $$insert into personas (id, grupo_id, nombres, apellidos, sexo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0001', 'Ficticia', '', 'z')$$,
  '23514', null, 'Rechaza un sexo desconocido'
);

select throws_ok(
  $$insert into personas (id, grupo_id, nombres, apellidos, sexo, fecha_fallecimiento) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0001', 'Ficticia', '', 'x', '2000-01-01')$$,
  '23514', null, 'Rechaza fecha de fallecimiento en una persona viva'
);

select throws_ok(
  $$insert into personas (id, grupo_id, nombres, apellidos, sexo, fallecido, fecha_nacimiento, fecha_fallecimiento) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0001', 'Ficticia', '', 'x', true, '2000-01-01', '1999-12-31')$$,
  '23514', null, 'Rechaza un fallecimiento anterior al nacimiento'
);

select throws_ok(
  $$insert into personas (id, grupo_id, nombres, apellidos, sexo, version) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0001', 'Ficticia', '', 'x', 0)$$,
  '23514', null, 'Rechaza una version menor que 1'
);

select throws_ok(
  $$insert into personas (id, grupo_id, nombres, apellidos, sexo) values (gen_random_uuid(), gen_random_uuid(), 'Ficticia', '', 'x')$$,
  '23503', null, 'Rechaza una persona de un grupo inexistente'
);

select throws_ok(
  $$insert into filiaciones (id, hijo_id, progenitor_id, tipo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0002', 'biologica')$$,
  '23514', null, 'Rechaza que una persona sea su propio progenitor'
);

select throws_ok(
  $$insert into filiaciones (id, hijo_id, progenitor_id, tipo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0003', '00000000-0000-7000-8000-0000000f0002', 'otro')$$,
  '23514', null, 'Rechaza un tipo de filiación desconocido'
);

select throws_ok(
  $$insert into filiaciones (id, hijo_id, progenitor_id, tipo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0003', 'biologica')$$,
  '23505', null, 'Rechaza una filiación repetida'
);

select throws_ok(
  $$insert into filiaciones (id, hijo_id, progenitor_id, tipo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', gen_random_uuid(), 'biologica')$$,
  '23503', null, 'Rechaza un progenitor inexistente'
);

select throws_ok(
  $$insert into parejas (id, persona_a_id, persona_b_id, desde, hasta) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0002', null, null)$$,
  '23514', null, 'Rechaza una pareja de la misma persona'
);

select throws_ok(
  $$insert into parejas (id, persona_a_id, persona_b_id, desde, hasta) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0003', '2000-01-02', '2000-01-01')$$,
  '23514', null, 'Rechaza una pareja que termina antes de empezar'
);

select throws_ok(
  $$insert into accesos (id, paciente_id, usuario_id, rol, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0009', 'dueno', 'activo')$$,
  '23514', null, 'Rechaza un rol desconocido'
);

select throws_ok(
  $$insert into accesos (id, paciente_id, usuario_id, rol, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0009', 'lector', 'activo')$$,
  '23505', null, 'Rechaza un segundo acceso activo al mismo paciente'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 52428801, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  '23514', null, 'Rechaza un archivo de más de 50 MB'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 0, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  '23514', null, 'Rechaza un archivo vacío'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'image/gif', 1000, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  '23514', null, 'Rechaza un formato no permitido'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', ' ', 'application/pdf', 1000, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  '23514', null, 'Rechaza un documento sin título'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 1000, 'ficticio', 'perdido', '00000000-0000-7000-8000-0000000f0009')$$,
  '23514', null, 'Rechaza un estado de proceso desconocido'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), gen_random_uuid(), '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 1000, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  '23503', null, 'Rechaza un documento de un paciente inexistente'
);

select throws_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', gen_random_uuid(), 'Ficticio', 'application/pdf', 1000, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  '23503', null, 'Rechaza un tipo de documento inexistente'
);

select throws_ok(
  $$insert into antecedentes (id, persona_id, condicion, edad_diagnostico, especialidad_id, fuente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', 'Ficticia', -1, '00000000-0000-7000-8000-000000000104', 'documento')$$,
  '23514', null, 'Rechaza una edad al diagnóstico negativa'
);

select throws_ok(
  $$insert into antecedentes (id, persona_id, condicion, edad_diagnostico, especialidad_id, fuente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '', 1, '00000000-0000-7000-8000-000000000104', 'documento')$$,
  '23514', null, 'Rechaza un antecedente sin condición'
);

select throws_ok(
  $$insert into antecedentes (id, persona_id, condicion, edad_diagnostico, especialidad_id, fuente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', 'Ficticia', 1, '00000000-0000-7000-8000-000000000104', 'internet')$$,
  '23514', null, 'Rechaza una fuente desconocida'
);

select throws_ok(
  $$insert into pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', 'viaje', 'Ficticio', 'pendiente')$$,
  '23514', null, 'Rechaza un tipo de pendiente desconocido'
);

select throws_ok(
  $$insert into pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', 'cita', 'Ficticio', 'aplazado')$$,
  '23514', null, 'Rechaza un estado de pendiente desconocido'
);

select throws_ok(
  $$insert into pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado, todo_el_dia) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', 'cita', 'Ficticio', 'pendiente', true)$$,
  '23514', null, 'Rechaza un pendiente de todo el día sin fecha'
);

select lives_ok(
  $$insert into pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado, fecha_hora, todo_el_dia) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', 'cita', 'Ficticio', 'pendiente', '2027-02-10T12:00:00-05:00', true)$$,
  'Acepta un pendiente de todo el día con fecha'
);

select throws_ok(
  $$insert into extracciones (id, paciente_id, origen_tipo, origen_id, categoria, datos, confianza, estado)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', 'documento', gen_random_uuid(), 'otro', '{}', 'alta', 'propuesto')$$,
  '23502', null, 'Rechaza una extracción sin fuente'
);

select throws_ok(
  $$insert into trabajos_ia (id, tipo, objetivo_id) values (gen_random_uuid(), 'diagnosticar', gen_random_uuid())$$,
  '23514', null, 'Rechaza un tipo de trabajo desconocido'
);

select throws_ok(
  $$delete from personas where id = '00000000-0000-7000-8000-0000000f0002'$$,
  '23503', null, 'Impide borrar físicamente una persona con datos'
);

select lives_ok(
  $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 52428800, 'ficticio', 'listo', '00000000-0000-7000-8000-0000000f0009')$$,
  'Acepta un archivo de exactamente 50 MB, sin ruta todavía'
);

select lives_ok(
  $$insert into antecedentes (id, persona_id, condicion, edad_diagnostico, especialidad_id, fuente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', 'Ficticia', 0, '00000000-0000-7000-8000-000000000104', 'relato_familiar')$$,
  'Acepta una edad al diagnóstico de 0'
);

select lives_ok(
  $$insert into accesos (id, paciente_id, usuario_id, rol, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000f0002', '00000000-0000-7000-8000-0000000f0009', 'lector', 'revocado')$$,
  'Acepta un acceso revocado junto al activo'
);

select is_empty(
  $$select conrelid::regclass, conname from pg_constraint
    where contype = 'f' and connamespace = 'public'::regnamespace and confdeltype <> 'r'$$,
  'Todas las llaves foráneas usan ON DELETE RESTRICT'
);

select * from finish();
rollback;
