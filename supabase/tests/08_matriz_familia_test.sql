-- Matriz de permisos: grupo, personas, antecedentes y accesos (secciones 2 y 7.2).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

-- Esperado: filas afectadas o 42501 (permiso denegado). 0 = la fila es invisible para esa operación.
insert into casos (tabla, operacion, sentencia, admin, colaborador, lector, solo_b, ajeno, nuevo, anonimo) values
  ('grupos_familiares', 'leer',
   $$select * from grupos_familiares where id = '00000000-0000-7000-8000-0000000a0101'$$,
   '1', '1', '1', '1', '0', '0', '42501'),
  ('grupos_familiares', 'insertar',
   $$insert into grupos_familiares (id, nombre) values (gen_random_uuid(), 'Ficticio')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('grupos_familiares', 'actualizar',
   $$update grupos_familiares set nombre = 'Otro' where id = '00000000-0000-7000-8000-0000000a0101'$$,
   '1', '0', '0', '1', '0', '0', '42501'),
  ('perfiles (de una colaboradora)', 'leer',
   $$select * from perfiles where id = '00000000-0000-7000-8000-0000000a0002'$$,
   '1', '1', '1', '0', '0', '0', '42501'),
  ('perfiles', 'insertar uno ajeno',
   $$insert into perfiles (id, nombre_visible) values (gen_random_uuid(), 'Suplantado')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('perfiles', 'actualizar uno ajeno',
   $$update perfiles set nombre_visible = 'Otro' where id = '00000000-0000-7000-8000-0000000a0005'$$,
   '0', '0', '0', '0', '1', '0', '42501'),
  ('perfiles', 'actualizar el propio',
   $$update perfiles set nombre_visible = 'Otro' where id = auth.uid()$$,
   '1', '1', '1', '1', '1', '1', '42501'),
  ('perfiles', 'cambiar su propio grupo',
   $$update perfiles set grupo_id = '00000000-0000-7000-8000-0000000a0102' where id = auth.uid()$$,
   '42501', '42501', '42501', '42501', '1', '42501', '42501'),
  ('personas (paciente)', 'leer',
   $$select * from personas where id = '00000000-0000-7000-8000-0000000a0201'$$,
   '1', '1', '1', '0', '0', '0', '42501'),
  ('personas (paciente)', 'insertar',
   $$insert into personas (id, grupo_id, nombres, apellidos, sexo, es_paciente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', 'Ficticia', '', 'x', true)$$,
   '1', '42501', '42501', '1', '42501', '42501', '42501'),
  ('personas (paciente)', 'actualizar',
   $$update personas set notas = 'x' where id = '00000000-0000-7000-8000-0000000a0201'$$,
   '1', '1', '0', '0', '0', '0', '42501'),
  ('personas (pariente)', 'leer',
   $$select * from personas where id = '00000000-0000-7000-8000-0000000a0204'$$,
   '1', '1', '1', '1', '0', '0', '42501'),
  ('personas (pariente)', 'insertar',
   $$insert into personas (id, grupo_id, nombres, apellidos, sexo, es_paciente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', 'Ficticia', '', 'x', false)$$,
   '1', '1', '42501', '1', '42501', '42501', '42501'),
  ('personas (pariente)', 'actualizar',
   $$update personas set notas = 'x' where id = '00000000-0000-7000-8000-0000000a0204'$$,
   '1', '1', '0', '1', '0', '0', '42501'),
  ('personas (pariente)', 'convertir en paciente',
   $$update personas set es_paciente = true where id = '00000000-0000-7000-8000-0000000a0204'$$,
   '1', '42501', '0', '1', '0', '0', '42501'),
  ('filiaciones', 'leer',
   $$select * from filiaciones where id = '00000000-0000-7000-8000-0000000a0301'$$,
   '1', '1', '1', '0', '0', '0', '42501'),
  ('filiaciones', 'insertar',
   $$insert into filiaciones (id, hijo_id, progenitor_id, tipo) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0205', 'biologica')$$,
   '1', '1', '42501', '42501', '42501', '42501', '42501'),
  ('filiaciones', 'actualizar',
   $$update filiaciones set tipo = 'adoptiva' where id = '00000000-0000-7000-8000-0000000a0301'$$,
   '1', '1', '0', '0', '0', '0', '42501'),
  ('parejas', 'leer',
   $$select * from parejas where id = '00000000-0000-7000-8000-0000000a0311'$$,
   '1', '1', '1', '1', '0', '0', '42501'),
  ('parejas', 'insertar',
   $$insert into parejas (id, persona_a_id, persona_b_id) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0204', '00000000-0000-7000-8000-0000000a0205')$$,
   '1', '1', '42501', '1', '42501', '42501', '42501'),
  ('parejas', 'actualizar',
   $$update parejas set desde = '2000-01-01' where id = '00000000-0000-7000-8000-0000000a0311'$$,
   '1', '1', '0', '1', '0', '0', '42501'),
  ('accesos (de una colaboradora)', 'leer',
   $$select * from accesos where id = '00000000-0000-7000-8000-0000000a0402'$$,
   '1', '1', '0', '0', '0', '0', '42501'),
  ('accesos', 'leer todos los visibles',
   $$select * from accesos where id::text like '00000000-0000-7000-8000-0000000a04%'$$,
   '3', '1', '1', '1', '1', '0', '42501'),
  ('accesos', 'insertar',
   $$insert into accesos (id, paciente_id, usuario_id, rol, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', auth.uid(), 'administrador', 'activo')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('accesos', 'subir su propio rol',
   $$update accesos set rol = 'administrador' where paciente_id = '00000000-0000-7000-8000-0000000a0201' and usuario_id = auth.uid()$$,
   '1', '0', '0', '0', '0', '0', '42501'),
  ('accesos', 'actualizar',
   $$update accesos set rol = 'lector' where id = '00000000-0000-7000-8000-0000000a0402'$$,
   '1', '0', '0', '0', '0', '0', '42501'),
  ('invitaciones', 'leer',
   $$select * from invitaciones where id = '00000000-0000-7000-8000-0000000a0501'$$,
   '1', '0', '0', '0', '0', '0', '42501'),
  ('invitaciones', 'crear por función',
   $$select crear_invitacion('00000000-0000-7000-8000-0000000a0201', 'lector')$$,
   '1', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('invitaciones', 'insertar',
   $$insert into invitaciones (id, paciente_id, rol, codigo_hash, vence_en) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', 'administrador', 'x', now() + interval '1 year')$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501'),
  ('invitaciones', 'actualizar',
   $$update invitaciones set rol = 'administrador' where id = '00000000-0000-7000-8000-0000000a0501'$$,
   '42501', '42501', '42501', '42501', '42501', '42501', '42501');

-- Antecedentes: las mismas tres sentencias sobre cada combinación de persona y privacidad.
-- En la plantilla, %1$s es el final del id de la fila; %2$s, el de la persona; %3$s, si es privado.
insert into casos (tabla, operacion, sentencia, admin, colaborador, lector, solo_b, ajeno, nuevo, anonimo)
  select v.tabla, e.operacion, format(o.plantilla, v.fila, v.persona, v.privado::text),
    e.admin, e.colaborador, e.lector, e.solo_b, e.ajeno, e.nuevo, e.anonimo
  from (values
    ('antecedentes (pariente)', '0901', '0204', false),
    ('antecedentes privados (pariente)', '0902', '0204', true),
    ('antecedentes (paciente)', '0911', '0201', false),
    ('antecedentes privados (paciente)', '0912', '0201', true)
  ) v (tabla, fila, persona, privado)
  join (values
    ('0901', 'leer', '1', '1', '1', '1', '0', '0', '42501'),
    ('0901', 'insertar', '1', '1', '42501', '1', '42501', '42501', '42501'),
    ('0901', 'actualizar', '1', '1', '0', '1', '0', '0', '42501'),
    ('0902', 'leer', '1', '0', '0', '1', '0', '0', '42501'),
    ('0902', 'insertar', '1', '42501', '42501', '1', '42501', '42501', '42501'),
    ('0902', 'actualizar', '1', '0', '0', '1', '0', '0', '42501'),
    ('0911', 'leer', '1', '1', '1', '0', '0', '0', '42501'),
    ('0911', 'insertar', '1', '1', '42501', '42501', '42501', '42501', '42501'),
    ('0911', 'actualizar', '1', '1', '0', '0', '0', '0', '42501'),
    ('0912', 'leer', '1', '0', '0', '0', '0', '0', '42501'),
    ('0912', 'insertar', '1', '42501', '42501', '42501', '42501', '42501', '42501'),
    ('0912', 'actualizar', '1', '0', '0', '0', '0', '0', '42501')
  ) e (fila, operacion, admin, colaborador, lector, solo_b, ajeno, nuevo, anonimo) using (fila)
  join (values
    ('leer', $$select * from antecedentes where id = '00000000-0000-7000-8000-0000000a%1$s'$$),
    ('insertar', $$insert into antecedentes (id, persona_id, condicion, especialidad_id, fuente, privado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a%2$s', 'Ficticia', '00000000-0000-7000-8000-000000000104', 'relato_familiar', %3$s)$$),
    ('actualizar', $$update antecedentes set notas = 'x' where id = '00000000-0000-7000-8000-0000000a%1$s'$$)
  ) o (operacion, plantilla) using (operacion);

select plan((select count(*) * 7 from casos)::integer);
select * from pg_temp.probar_casos();
select * from finish();
rollback;
