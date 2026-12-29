-- Matriz de permisos: catálogos, contenido clínico, cola de IA y auditoría (secciones 2 y 7.2).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

-- Esperado: filas afectadas o 42501 (permiso denegado). 0 = la fila es invisible para esa operación.
insert into casos (tabla, operacion, sentencia, admin, colaborador, lector, solo_b, ajeno, nuevo, anonimo) values
  ('especialidades', 'leer',
   $$select * from especialidades where id = '00000000-0000-7000-8000-000000000101'$$,
   '1', '1', '1', '1', '1', '1', '42501'),
  ('especialidades', 'insertar',
   $$insert into especialidades (id, nombre, orden) values (gen_random_uuid(), 'Ficticia', 99)$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('especialidades', 'actualizar',
   $$update especialidades set nombre = 'Otro'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('tipos_documento', 'leer',
   $$select * from tipos_documento where id = '00000000-0000-7000-8000-000000000201'$$,
   '1', '1', '1', '1', '1', '1', '42501'),
  ('tipos_documento', 'insertar',
   $$insert into tipos_documento (id, nombre) values (gen_random_uuid(), 'Ficticio')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('tipos_documento', 'actualizar',
   $$update tipos_documento set nombre = 'Otro'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('extracciones', 'insertar',
   $$insert into extracciones (id, paciente_id, origen_tipo, origen_id, categoria, datos, fuente, confianza, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', 'documento', '00000000-0000-7000-8000-0000000a0601', 'otro', '{}', '{}', 'alta', 'propuesto')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('extracciones', 'cambiar los datos',
   $$update extracciones set datos = '{"x": 1}' where id = '00000000-0000-7000-8000-0000000a0701'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('resumenes', 'insertar',
   $$insert into resumenes (id, paciente_id, contenido, basado_en, modelo, generado_en) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '{}', '{}', 'x', now())$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('resumenes', 'actualizar',
   $$update resumenes set modelo = 'x' where id = '00000000-0000-7000-8000-0000000a1001'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('trabajos_ia', 'insertar ya terminado',
   $$insert into trabajos_ia (id, tipo, objetivo_id, estado) values (gen_random_uuid(), 'ocr', '00000000-0000-7000-8000-0000000a0601', 'hecho')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('trabajos_ia', 'insertar resumen del paciente',
   $$insert into trabajos_ia (id, tipo, objetivo_id) values (gen_random_uuid(), 'resumen', '00000000-0000-7000-8000-0000000a0201')$$,
   '1', '1', '42501', '42501', '42501', '42501', '42501'),
  ('trabajos_ia', 'actualizar',
   $$update trabajos_ia set estado = 'hecho' where id = '00000000-0000-7000-8000-0000000a1101'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('auditoria', 'leer',
   $$select * from auditoria where entidad = 'documentos' and entidad_id = '00000000-0000-7000-8000-0000000a0601'$$,
   '1', '0', '0', '0', '0', '0', '42501'),
  ('auditoria', 'insertar',
   $$insert into auditoria (id, accion, entidad, entidad_id) values (gen_random_uuid(), 'crear', 'documentos', '00000000-0000-7000-8000-0000000a0601')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('auditoria', 'actualizar',
   $$update auditoria set accion = 'nada'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501');

-- Contenido clínico: cada sentencia se prueba sobre un original normal y sobre uno privado.
-- En la plantilla, %1$s es el final del id (1 = normal, 2 = privado) y %2$s, el valor de privado.
insert into casos (tabla, operacion, sentencia, admin, colaborador, lector, solo_b, ajeno, nuevo, anonimo)
  select case when e.privado then s.tabla_privada else s.tabla end, s.operacion,
    format(s.plantilla, case when e.privado then 2 else 1 end, e.privado::text),
    e.admin, e.colaborador, e.lector, e.solo_b, e.ajeno, e.nuevo, e.anonimo
  from (values
    ('documentos', 'documentos privados', 'leer',
     $$select * from documentos where id = '00000000-0000-7000-8000-0000000a060%1$s'$$),
    ('documentos', 'documentos privados', 'insertar',
     $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, privado, estado_proceso, creado_por) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 1000, 'x', %2$s, 'subiendo', auth.uid())$$),
    ('documentos', 'documentos privados', 'actualizar',
     $$update documentos set titulo = 'Otro' where id = '00000000-0000-7000-8000-0000000a060%1$s'$$),
    ('grabaciones', 'grabaciones privadas', 'leer',
     $$select * from grabaciones where id = '00000000-0000-7000-8000-0000000a061%1$s'$$),
    ('grabaciones', 'grabaciones privadas', 'insertar',
     $$insert into grabaciones (id, paciente_id, especialidad_id, titulo, fecha, duracion_s, sha256, privado, estado_proceso, creado_por) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'Ficticia', '2026-01-01', 60, 'x', %2$s, 'subiendo', auth.uid())$$),
    ('grabaciones', 'grabaciones privadas', 'actualizar',
     $$update grabaciones set titulo = 'Otra' where id = '00000000-0000-7000-8000-0000000a061%1$s'$$),
    ('extracciones', 'extracciones (de un original privado)', 'leer',
     $$select * from extracciones where id = '00000000-0000-7000-8000-0000000a070%1$s'$$),
    ('extracciones', 'extracciones (de un original privado)', 'actualizar',
     $$update extracciones set estado = 'confirmado' where id = '00000000-0000-7000-8000-0000000a070%1$s'$$),
    ('procedimientos', 'procedimientos (de un original privado)', 'leer',
     $$select * from procedimientos where id = '00000000-0000-7000-8000-0000000a080%1$s'$$),
    ('procedimientos', 'procedimientos (de un original privado)', 'insertar',
     $$insert into procedimientos (id, paciente_id, especialidad_id, nombre, documento_id) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'Ficticio', '00000000-0000-7000-8000-0000000a060%1$s')$$),
    ('procedimientos', 'procedimientos (de un original privado)', 'actualizar',
     $$update procedimientos set lugar = 'x' where id = '00000000-0000-7000-8000-0000000a080%1$s'$$),
    ('pendientes', 'pendientes (de un original privado)', 'leer',
     $$select * from pendientes where id = '00000000-0000-7000-8000-0000000a081%1$s'$$),
    ('pendientes', 'pendientes (de un original privado)', 'insertar',
     $$insert into pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado, extraccion_id) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'cita', 'Ficticio', 'pendiente', '00000000-0000-7000-8000-0000000a070%1$s')$$),
    ('pendientes', 'pendientes (de un original privado)', 'actualizar',
     $$update pendientes set notas = 'x' where id = '00000000-0000-7000-8000-0000000a081%1$s'$$),
    ('resumenes', 'resumenes (de un original privado)', 'leer',
     $$select * from resumenes where id = '00000000-0000-7000-8000-0000000a100%1$s'$$),
    ('trabajos_ia', 'trabajos_ia (de un original privado)', 'leer',
     $$select * from trabajos_ia where id = '00000000-0000-7000-8000-0000000a110%1$s'$$),
    ('trabajos_ia', 'trabajos_ia (de un original privado)', 'insertar',
     $$insert into trabajos_ia (id, tipo, objetivo_id) values (gen_random_uuid(), 'extraccion', '00000000-0000-7000-8000-0000000a060%1$s')$$)
  ) s (tabla, tabla_privada, operacion, plantilla)
  join (values
    (false, 'leer', '1', '1', '1', '0', '0', '0', '42501'),
    (false, 'insertar', '1', '1', '42501', '42501', '42501', '42501', '42501'),
    (false, 'actualizar', '1', '1', '0', '0', '0', '0', '42501'),
    (true, 'leer', '1', '0', '0', '0', '0', '0', '42501'),
    (true, 'insertar', '1', '42501', '42501', '42501', '42501', '42501', '42501'),
    (true, 'actualizar', '1', '0', '0', '0', '0', '0', '42501')
  ) e (privado, operacion, admin, colaborador, lector, solo_b, ajeno, nuevo, anonimo) using (operacion);

select plan((select count(*) * 7 from casos)::integer);
select * from pg_temp.probar_casos();
select * from finish();
rollback;
