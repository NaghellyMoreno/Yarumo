-- Especialidades propias y ajustes por grupo: lo que la matriz de 09 no alcanza a mostrar (ADR 0010).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

select plan(23);

-- Las globales no cambian y cada grupo ve solo lo suyo ---------------------------

select is(pg_temp.hace('admin', $$select count(*) from especialidades$$), '10', 'El grupo G ve las 9 globales y la suya');
select is(pg_temp.hace('ajeno', $$select count(*) from especialidades where id = '00000000-0000-7000-8000-0000000a1202'$$), '1', 'El grupo H ve la suya');
select is(pg_temp.hace('nuevo', $$select count(*) from especialidades$$), '9', 'Sin grupo solo se ven las globales');
select is(pg_temp.hace('ajeno', $$select count(*) from ajustes_especialidad$$), '0', 'El grupo H no ve los ajustes de G');

-- Columnas protegidas y borrado --------------------------------------------------

select is(pg_temp.intenta('admin', $$update especialidades set grupo_id = null where id = '00000000-0000-7000-8000-0000000a1201'$$), '42501', 'Una propia no se vuelve global');
select is(pg_temp.intenta('admin', $$update especialidades set grupo_id = '00000000-0000-7000-8000-0000000a0102' where id = '00000000-0000-7000-8000-0000000a1201'$$), '42501', 'Ni pasa a otro grupo');
select is(pg_temp.intenta('admin', $$update especialidades set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a1201'$$), '42501', 'Ni un administrador la elimina');
select is(pg_temp.intenta('admin', $$insert into especialidades (id, grupo_id, nombre, orden, eliminado_en) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', 'Ficticia', 11, now())$$), '42501', 'Ni la crea ya eliminada');
select is(pg_temp.intenta('admin', $$update ajustes_especialidad set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a1211'$$), '42501', 'Un ajuste no se elimina');
select is(pg_temp.intenta('admin', $$update ajustes_especialidad set especialidad_id = '00000000-0000-7000-8000-000000000105' where id = '00000000-0000-7000-8000-0000000a1211'$$), '42501', 'Un ajuste no cambia de especialidad');
select is(pg_temp.intenta('admin', $$update ajustes_especialidad set grupo_id = '00000000-0000-7000-8000-0000000a0102' where id = '00000000-0000-7000-8000-0000000a1211'$$), '42501', 'Ni de grupo');

-- Ajustes ------------------------------------------------------------------------

select is(pg_temp.intenta('admin', $$insert into ajustes_especialidad (id, grupo_id, especialidad_id) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-0000000a1201')$$), '42501', 'No se ajusta una especialidad propia');
select is(pg_temp.intenta('admin', $$insert into ajustes_especialidad (id, grupo_id, especialidad_id) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-0000000a1202')$$), '42501', 'Ni la de otro grupo');
select is(pg_temp.intenta('admin', $$insert into ajustes_especialidad (id, grupo_id, especialidad_id) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-000000000104')$$), '23505', 'Hay un solo ajuste por grupo y especialidad');
select is(pg_temp.intenta('admin', $$insert into ajustes_especialidad (id, grupo_id, especialidad_id, nombre_visible) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-000000000105', ' ')$$), '23514', 'El nombre visible no queda vacío');
select is(pg_temp.intenta('admin', $$insert into especialidades (id, grupo_id, nombre, orden) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0101', ' ', 11)$$), '23514', 'Ni el de una propia');
-- La outbox envía la fila completa con upsert (8.1).
select is(pg_temp.intenta('admin', $$insert into ajustes_especialidad (id, grupo_id, especialidad_id, orden, activa) values ('00000000-0000-7000-8000-0000000a1211', '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-000000000104', 2, false) on conflict (id) do update set orden = excluded.orden, activa = excluded.activa$$), '1', 'El administrador repite el envío con upsert');
select is(pg_temp.intenta('colaborador', $$insert into ajustes_especialidad (id, grupo_id, especialidad_id, orden, activa) values ('00000000-0000-7000-8000-0000000a1211', '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-000000000104', 2, false) on conflict (id) do update set orden = excluded.orden, activa = excluded.activa$$), '42501', 'El colaborador no');

-- El contenido clínico no usa especialidades de otro grupo -------------------------

select is(pg_temp.intenta('admin', $$update documentos set especialidad_id = '00000000-0000-7000-8000-0000000a1201' where id = '00000000-0000-7000-8000-0000000a0601'$$), '1', 'Un documento usa la especialidad de su grupo');
select is_empty(
  $$select t.tabla from (values ('documentos', '00000000-0000-7000-8000-0000000a0601'), ('grabaciones', '00000000-0000-7000-8000-0000000a0611'),
      ('procedimientos', '00000000-0000-7000-8000-0000000a0801'), ('pendientes', '00000000-0000-7000-8000-0000000a0811'), ('antecedentes', '00000000-0000-7000-8000-0000000a0911')) t (tabla, id)
    where pg_temp.intenta('admin', format('update public.%I set especialidad_id = %L where id = %L',
      t.tabla, '00000000-0000-7000-8000-0000000a1202', t.id)) <> '42501'$$,
  'Ninguna tabla acepta la de otro grupo');
select is(pg_temp.intenta('admin', $$insert into pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a1202', 'cita', 'Ficticio', 'pendiente')$$), '42501', 'Tampoco al crear');
select is(pg_temp.intenta('admin', $$insert into antecedentes (id, persona_id, condicion, especialidad_id, fuente) values (gen_random_uuid(), '00000000-0000-7000-8000-0000000a0204', 'Ficticia', '00000000-0000-7000-8000-0000000a1201', 'relato_familiar')$$), '1', 'El antecedente de un pariente usa la de su grupo');
select throws_ok(
  $$update public.resumenes set especialidad_id = '00000000-0000-7000-8000-0000000a1202' where id = '00000000-0000-7000-8000-0000000a1001'$$,
  '42501', null, 'El procesador tampoco puede mezclar grupos');

select * from finish();
rollback;
