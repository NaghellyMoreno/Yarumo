-- Secuencia y triggers de sincronización (secciones 7 y 8.2).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(11);

create temp table seq_vista (paso text primary key, seq bigint) on commit drop;

-- El cliente intenta imponer su número y una hora atrasada.
insert into grupos_familiares (id, nombre, creado_en, actualizado_en, seq_servidor)
values ('00000000-0000-7000-8000-0000000f0001', 'Grupo A', '2020-01-01T00:00:00Z', '2020-01-01T00:00:00Z', -5);
insert into seq_vista select 'insert A', seq_servidor from grupos_familiares where id = '00000000-0000-7000-8000-0000000f0001';

select cmp_ok((select seq from seq_vista where paso = 'insert A'), '>', 0::bigint,
  'El insert asigna seq_servidor e ignora el que envía el cliente');
select cmp_ok((select actualizado_en from grupos_familiares where id = '00000000-0000-7000-8000-0000000f0001'), '>=', now(),
  'El insert registra la hora del servidor');
select is((select creado_en from grupos_familiares where id = '00000000-0000-7000-8000-0000000f0001'),
  '2020-01-01T00:00:00Z'::timestamptz, 'creado_en conserva la hora del celular');

insert into grupos_familiares (id, nombre) values ('00000000-0000-7000-8000-0000000f0002', 'Grupo B');
insert into seq_vista select 'insert B', seq_servidor from grupos_familiares where id = '00000000-0000-7000-8000-0000000f0002';
select cmp_ok((select seq from seq_vista where paso = 'insert B'), '>',
  (select seq from seq_vista where paso = 'insert A'), 'Un segundo insert recibe un número mayor');

update grupos_familiares set nombre = 'Grupo A2', actualizado_en = '2020-01-01T00:00:00Z', seq_servidor = 1
where id = '00000000-0000-7000-8000-0000000f0001';
insert into seq_vista select 'update A', seq_servidor from grupos_familiares where id = '00000000-0000-7000-8000-0000000f0001';
select cmp_ok((select seq from seq_vista where paso = 'update A'), '>',
  (select seq from seq_vista where paso = 'insert B'), 'El update asigna un número mayor');
select cmp_ok((select actualizado_en from grupos_familiares where id = '00000000-0000-7000-8000-0000000f0001'), '>=', now(),
  'El update registra la hora del servidor');

insert into personas (id, grupo_id, nombres, apellidos, sexo)
values ('00000000-0000-7000-8000-0000000f0003', '00000000-0000-7000-8000-0000000f0001', 'Ficticia', '', 'x');
select cmp_ok((select seq_servidor from personas where id = '00000000-0000-7000-8000-0000000f0003'), '>',
  (select seq from seq_vista where paso = 'update A'), 'La secuencia es global entre tablas');

select isnt_empty(
  $$select 1 from pg_locks where locktype = 'advisory' and pid = pg_backend_pid() and granted$$,
  'La escritura toma el bloqueo que ordena las confirmaciones'
);

select is(
  (select count(*) from information_schema.columns where table_schema = 'public' and column_name = 'seq_servidor'),
  15::bigint, 'Hay 15 tablas sincronizables');

select is_empty(
  $$select col.table_name, esperado.nombre
    from information_schema.columns col
    cross join (values ('ordenar_sincronizacion'), ('marcar_sincronizacion')) esperado (nombre)
    where col.table_schema = 'public' and col.column_name = 'seq_servidor'
      and not exists (
        select 1 from pg_trigger t
        where t.tgrelid = format('public.%I', col.table_name)::regclass
          and t.tgname = esperado.nombre and t.tgenabled = 'O')$$,
  'Toda tabla sincronizable tiene los dos triggers'
);

select is_empty(
  $$select col.table_name from information_schema.columns col
    where col.table_schema = 'public' and col.column_name = 'seq_servidor'
      and not exists (
        select 1 from pg_indexes i
        where i.schemaname = 'public' and i.tablename = col.table_name
          and i.indexdef like '%(seq_servidor)')$$,
  'Toda tabla sincronizable tiene el índice de la bajada por cursor'
);

select * from finish();
rollback;
