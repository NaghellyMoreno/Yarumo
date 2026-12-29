-- Auditoría de altas y cambios (RF-11).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

select plan(10);

select is_empty(
  $$select t.tabla from unnest(array['personas', 'filiaciones', 'parejas', 'accesos', 'invitaciones',
      'documentos', 'grabaciones', 'extracciones', 'procedimientos', 'pendientes', 'antecedentes', 'resumenes']) t (tabla)
    where not exists (select 1 from auditoria a where a.entidad = t.tabla and a.accion = 'crear'
      and a.entidad_id::text like '00000000-0000-7000-8000-0000000a%')$$,
  'Cada tabla clínica y de accesos registra sus altas');
select is_empty(
  $$select t.tabla from (values ('personas', '00000000-0000-7000-8000-0000000a0201'), ('filiaciones', '00000000-0000-7000-8000-0000000a0301'), ('parejas', '00000000-0000-7000-8000-0000000a0311'), ('accesos', '00000000-0000-7000-8000-0000000a0402'),
      ('invitaciones', '00000000-0000-7000-8000-0000000a0501'), ('documentos', '00000000-0000-7000-8000-0000000a0601'), ('grabaciones', '00000000-0000-7000-8000-0000000a0611'), ('extracciones', '00000000-0000-7000-8000-0000000a0701'),
      ('procedimientos', '00000000-0000-7000-8000-0000000a0801'), ('pendientes', '00000000-0000-7000-8000-0000000a0811'), ('antecedentes', '00000000-0000-7000-8000-0000000a0911'), ('resumenes', '00000000-0000-7000-8000-0000000a1001')) t (tabla, id)
    where pg_temp.intenta('admin', format(
      'select * from auditoria where entidad = %L and entidad_id = %L', t.tabla, t.id)) <> '1'$$,
  'El administrador ve la auditoría de todas las tablas de su paciente');

delete from auditoria where entidad_id = '00000000-0000-7000-8000-0000000a0601';
select is(pg_temp.hace('colaborador', $$update documentos set titulo = 'Otro' where id = '00000000-0000-7000-8000-0000000a0601'$$), null, 'Un colaborador edita un documento');
select is((select usuario_id::text || ' ' || accion from auditoria where entidad_id = '00000000-0000-7000-8000-0000000a0601'), '00000000-0000-7000-8000-0000000a0002 editar', 'Queda quién lo editó');
select is(pg_temp.hace('admin', $$update documentos set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0601'$$), null, 'El administrador lo elimina');
select is((select count(*) from auditoria where entidad_id = '00000000-0000-7000-8000-0000000a0601' and usuario_id = '00000000-0000-7000-8000-0000000a0001' and accion = 'eliminar'), 1::bigint, 'Queda como eliminación');
select is((select count(*) from auditoria where entidad_id = '00000000-0000-7000-8000-0000000a0602' and usuario_id is null), 1::bigint, 'Sin usuario cuando actúa el servidor');

select is(pg_temp.hace('admin', $$select count(*) from auditoria where entidad_id = '00000000-0000-7000-8000-0000000a0401'$$), '1', 'El administrador de A ve su auditoría');
select is(pg_temp.hace('admin', $$select count(*) from auditoria where entidad_id in ('00000000-0000-7000-8000-0000000a0202', '00000000-0000-7000-8000-0000000a0404', '00000000-0000-7000-8000-0000000a0405')$$), '0', 'Pero no la de otros pacientes');
select is_empty(
  $$select r, p from unnest(array['anon', 'authenticated', 'service_role']) r,
      unnest(array['INSERT', 'UPDATE', 'DELETE', 'TRUNCATE']) p
    where has_table_privilege(r, 'public.auditoria', p)$$,
  'Nadie la modifica por la API, tampoco el procesador');

select * from finish();
rollback;
