-- Columnas protegidas, borrado, creación de pacientes y escalamiento de privilegios.
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

select plan(47);

-- Ningún cliente borra filas ---------------------------------------------------

select is_empty(
  $$select r.rolname, c.relname from pg_class c cross join pg_roles r
    where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p')
      and r.rolname in ('anon', 'authenticated')
      and (has_table_privilege(r.oid, c.oid, 'DELETE') or has_table_privilege(r.oid, c.oid, 'TRUNCATE'))$$,
  'Ningún cliente tiene DELETE ni TRUNCATE en ninguna tabla');
select is_empty(
  $$select c.relname from pg_class c
    where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p')
      and has_table_privilege('anon', c.oid, 'SELECT, INSERT, UPDATE')$$,
  'El anónimo no tiene ningún privilegio');
select is_empty(
  $$select tablename, policyname from pg_policies
    where schemaname = 'public' and cmd not in ('SELECT', 'INSERT', 'UPDATE')$$,
  'No hay políticas de DELETE ni ALL');
select is_empty(
  $$select c.relname from pg_class c
    where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p')
      and pg_temp.intenta('admin', format('delete from public.%I', c.relname)) <> '42501'$$,
  'Un administrador no puede borrar en ninguna tabla');

-- Eliminar (borrado lógico) es solo del administrador --------------------------

select is(pg_temp.intenta('admin', $$update documentos set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0601'$$), '1', 'El administrador elimina un documento');
select is(pg_temp.intenta('colaborador', $$update documentos set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0601'$$), '42501', 'El colaborador no elimina documentos');
select is(pg_temp.intenta('colaborador', $$update antecedentes set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0901'$$), '42501', 'Ni antecedentes');
select is(pg_temp.intenta('colaborador', $$update filiaciones set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0301'$$), '42501', 'Ni filiaciones');
select is(pg_temp.intenta('colaborador', $$update personas set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0201'$$), '42501', 'Ni pacientes');
select is(pg_temp.intenta('admin', $$update filiaciones set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0301'$$), '1', 'El administrador sí elimina filiaciones');

-- Columnas que no cambian ------------------------------------------------------

select is(pg_temp.intenta('admin', $$update documentos set creado_por = '00000000-0000-7000-8000-0000000a0002' where id = '00000000-0000-7000-8000-0000000a0601'$$), '42501', 'No se cambia el autor de un documento');
select is(pg_temp.intenta('admin', $$update grabaciones set creado_por = '00000000-0000-7000-8000-0000000a0002' where id = '00000000-0000-7000-8000-0000000a0611'$$), '42501', 'Ni el de una grabación');
-- El administrador de A también lo es de B, para que solo lo detenga la protección.
insert into accesos (id, paciente_id, usuario_id, rol, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0202', '00000000-0000-7000-8000-0000000a0001', 'administrador', 'activo');
select is_empty(
  $$select t.tabla from (values ('documentos', '00000000-0000-7000-8000-0000000a0601'), ('grabaciones', '00000000-0000-7000-8000-0000000a0611'), ('procedimientos', '00000000-0000-7000-8000-0000000a0801'),
      ('pendientes', '00000000-0000-7000-8000-0000000a0811'), ('accesos', '00000000-0000-7000-8000-0000000a0402')) t (tabla, id)
    where pg_temp.intenta('admin', format(
      'update public.%I set paciente_id = %L where id = %L', t.tabla, '00000000-0000-7000-8000-0000000a0202', t.id)) <> '42501'$$,
  'No se cambia el paciente de ninguna fila');
select is(pg_temp.intenta('admin', $$update antecedentes set persona_id = '00000000-0000-7000-8000-0000000a0202' where id = '00000000-0000-7000-8000-0000000a0911'$$), '42501', 'Ni la persona de un antecedente');
select is(pg_temp.intenta('admin', $$update accesos set usuario_id = '00000000-0000-7000-8000-0000000a0006' where id = '00000000-0000-7000-8000-0000000a0402'$$), '42501', 'Ni el usuario de un acceso');
delete from accesos where paciente_id = '00000000-0000-7000-8000-0000000a0202' and usuario_id = '00000000-0000-7000-8000-0000000a0001';

create temp table antes on commit drop as select seq_servidor from documentos where id = '00000000-0000-7000-8000-0000000a0601';
select is(pg_temp.hace('admin', $$update documentos set seq_servidor = 1 where id = '00000000-0000-7000-8000-0000000a0601'$$), null, 'El cliente envía su propio seq_servidor');
select ok((select d.seq_servidor > a.seq_servidor from documentos d, antes a where d.id = '00000000-0000-7000-8000-0000000a0601'), 'Y el servidor lo ignora');

-- El upsert de la outbox reenvía la fila completa
select is(pg_temp.intenta('colaborador', $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, privado, estado_proceso, creado_por) values
    ('00000000-0000-7000-8000-0000000a0601', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Título nuevo', 'application/pdf', 1000, 'ficticio', false, 'listo', '00000000-0000-7000-8000-0000000a0001')
    on conflict (id) do update set titulo = excluded.titulo, creado_por = excluded.creado_por, paciente_id = excluded.paciente_id$$),
  '1', 'Un colaborador edita por upsert un documento de otra persona');
select is(pg_temp.intenta('colaborador', $$insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, privado, estado_proceso, creado_por) values
    (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 1000, 'x', false, 'listo', '00000000-0000-7000-8000-0000000a0001')$$),
  '42501', 'Pero no crea uno a nombre de otra persona');
select is(pg_temp.intenta('colaborador', $$insert into personas (id, grupo_id, nombres, apellidos, sexo, es_paciente)
    values ('00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0101', 'Nombre nuevo', 'A', 'f', true)
    on conflict (id) do update set nombres = excluded.nombres$$), '1', 'Un colaborador edita por upsert a su paciente');
select is(pg_temp.intenta('colaborador', $$update documentos set privado = true where id = '00000000-0000-7000-8000-0000000a0601'$$), '42501', 'Un colaborador no marca documentos como privados');

-- Enlaces entre pacientes
insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, estado_proceso, creado_por)
  values ('00000000-0000-7000-8000-0000000a0621', '00000000-0000-7000-8000-0000000a0202', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio de B', 'application/pdf', 1000, 'x', 'listo', '00000000-0000-7000-8000-0000000a0004');
select is(pg_temp.intenta('admin', $$update procedimientos set documento_id = '00000000-0000-7000-8000-0000000a0621' where id = '00000000-0000-7000-8000-0000000a0801'$$), '42501', 'No se enlaza el documento de otro paciente');
select is(pg_temp.intenta('ajeno', $$insert into antecedentes (id, persona_id, condicion, especialidad_id, fuente, documento_id)
    values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0203', 'Ficticia', '00000000-0000-7000-8000-000000000104', 'documento', '00000000-0000-7000-8000-0000000a0601')$$),
  '42501', 'Ni el de otra familia en un antecedente');

-- Arranque -------------------------------------------------------------------

select is(pg_temp.intenta('anonimo', $$select crear_grupo_familiar('Ficticio')$$), '42501', 'El anónimo no crea grupos');
select is(pg_temp.mensaje('admin', $$select crear_grupo_familiar('Ficticio')$$), 'Ya perteneces a un grupo familiar', 'Quien ya tiene grupo no crea otro');
select is(pg_temp.intenta('nuevo', $$select crear_grupo_familiar('  ')$$), '23514', 'El grupo necesita un nombre');
select isnt(pg_temp.hace('nuevo', $$select crear_grupo_familiar('Grupo ficticio nuevo')$$), null, 'Una cuenta nueva crea su grupo');
create temp table grupo_nuevo on commit drop as select grupo_id as id from perfiles where id = '00000000-0000-7000-8000-0000000a0006';
grant select on grupo_nuevo to authenticated;
select is(pg_temp.intenta('nuevo', $$select * from grupos_familiares$$), '1', 'Y ve solo ese grupo');
select is(pg_temp.hace('nuevo', $$insert into personas (id, grupo_id, nombres, apellidos, sexo)
    select '00000000-0000-7000-8000-0000000a0211', id, 'Ficticia', '', 'x' from pg_temp.grupo_nuevo$$), null, 'Registra a la primera persona');
select is(pg_temp.hace('nuevo', $$insert into personas (id, grupo_id, nombres, apellidos, sexo, es_paciente)
    select '00000000-0000-7000-8000-0000000a0211', id, 'Ficticia', '', 'x', true from pg_temp.grupo_nuevo
    on conflict (id) do update set es_paciente = excluded.es_paciente returning id$$), null, 'Y la convierte en paciente por upsert');
select is((select rol || ' ' || estado from accesos where paciente_id = '00000000-0000-7000-8000-0000000a0211' and usuario_id = '00000000-0000-7000-8000-0000000a0006'),
  'administrador activo', 'Al convertirla queda como su administrador');
select is(pg_temp.hace('nuevo', $$insert into personas (id, grupo_id, nombres, apellidos, sexo, es_paciente)
    select '00000000-0000-7000-8000-0000000a0212', id, 'Ficticia', '', 'x', true from pg_temp.grupo_nuevo
    on conflict (id) do update set nombres = excluded.nombres returning id$$), null, 'Crea otra paciente directamente');
select is((select count(*) from accesos where paciente_id = '00000000-0000-7000-8000-0000000a0212' and usuario_id = '00000000-0000-7000-8000-0000000a0006' and rol = 'administrador'),
  1::bigint, 'Y también queda como su administrador');
select is(pg_temp.intenta('nuevo', $$update personas set es_paciente = false where id = '00000000-0000-7000-8000-0000000a0212'$$), '42501', 'Un paciente no vuelve a ser pariente');

-- Escalamiento de privilegios ----------------------------------------------------

select is(pg_temp.intenta('admin', $$update accesos set estado = 'revocado' where id = '00000000-0000-7000-8000-0000000a0403'$$), '1', 'El administrador revoca a un lector');
select is(pg_temp.intenta('admin', $$update accesos set estado = 'revocado' where id = '00000000-0000-7000-8000-0000000a0401'$$), '23514', 'No se revoca al último administrador');
select is(pg_temp.intenta('admin', $$update accesos set rol = 'lector' where id = '00000000-0000-7000-8000-0000000a0401'$$), '23514', 'Ni se le baja el rol');
select is(pg_temp.intenta('admin', $$update accesos set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0401'$$), '23514', 'Ni se elimina su acceso');
select is(pg_temp.hace('admin', $$update accesos set rol = 'administrador' where id = '00000000-0000-7000-8000-0000000a0402'$$), null, 'Se nombra una segunda administradora');
select is(pg_temp.intenta('admin', $$update accesos set estado = 'revocado' where id = '00000000-0000-7000-8000-0000000a0401'$$), '1', 'Con dos administradores, uno puede salir');
select is(pg_temp.intenta('admin', $$update accesos set estado = 'revocado' where paciente_id = '00000000-0000-7000-8000-0000000a0201'$$), '23514', 'Pero no se revocan todos a la vez');

-- Extracciones ---------------------------------------------------------------

select is(pg_temp.intenta('lector', $$update extracciones set estado = 'confirmado', revisado_por = auth.uid() where id = '00000000-0000-7000-8000-0000000a0701'$$), '0', 'Un lector no revisa extracciones');
select is(pg_temp.intenta('admin', $$update extracciones set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0701'$$), '42501', 'Ni un administrador cambia otras columnas');
select is(pg_temp.hace('admin', $$update extracciones set estado = 'confirmado', revisado_por = '00000000-0000-7000-8000-0000000a0003', revisado_en = '2000-01-01' where id = '00000000-0000-7000-8000-0000000a0701'$$), null, 'Se confirma una extracción');
select is((select revisado_por from extracciones where id = '00000000-0000-7000-8000-0000000a0701'), '00000000-0000-7000-8000-0000000a0001'::uuid, 'El servidor registra quién revisó de verdad');
select ok((select revisado_en >= now() and version = 2 from extracciones where id = '00000000-0000-7000-8000-0000000a0701'), 'También cuándo, y sube la versión');
select is(pg_temp.intenta('admin', $$update extracciones set estado = 'rechazado' where id = '00000000-0000-7000-8000-0000000a0701'$$), '42501', 'Una extracción revisada no se sobrescribe');

select * from finish();
rollback;
