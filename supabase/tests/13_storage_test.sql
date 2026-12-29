-- Archivos del bucket documentos según el rol y la ruta (sección 7.2).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

select plan(52);

insert into storage.objects (bucket_id, name) values
  ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'), ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'),
  ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'), ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612');
-- Documentos con fila y todavía sin archivo.
insert into documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, privado, estado_proceso, creado_por) values
  ('00000000-0000-7000-8000-0000000a0631', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 1000, 'x', false, 'subiendo', '00000000-0000-7000-8000-0000000a0001'),
  ('00000000-0000-7000-8000-0000000a0632', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205', 'Ficticio', 'application/pdf', 1000, 'x', true, 'subiendo', '00000000-0000-7000-8000-0000000a0001');

-- Leer
select is(pg_temp.intenta('admin', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '1', 'Leer archivo (normal) · admin');
select is(pg_temp.intenta('colaborador', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '1', 'Leer archivo (normal) · colaborador');
select is(pg_temp.intenta('lector', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '1', 'Leer archivo (normal) · lector');
select is(pg_temp.intenta('solo_b', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '0', 'Leer archivo (normal) · solo_b');
select is(pg_temp.intenta('ajeno', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '0', 'Leer archivo (normal) · ajeno');
select is(pg_temp.intenta('nuevo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '0', 'Leer archivo (normal) · nuevo');
select is(pg_temp.intenta('anonimo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '0', 'Leer archivo (normal) · anonimo');
select is(pg_temp.intenta('admin', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '1', 'Leer archivo (privado) · admin');
select is(pg_temp.intenta('colaborador', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '0', 'Leer archivo (privado) · colaborador');
select is(pg_temp.intenta('lector', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '0', 'Leer archivo (privado) · lector');
select is(pg_temp.intenta('solo_b', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '0', 'Leer archivo (privado) · solo_b');
select is(pg_temp.intenta('ajeno', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '0', 'Leer archivo (privado) · ajeno');
select is(pg_temp.intenta('nuevo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '0', 'Leer archivo (privado) · nuevo');
select is(pg_temp.intenta('anonimo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0602'$$), '0', 'Leer archivo (privado) · anonimo');
select is(pg_temp.intenta('admin', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '1', 'Leer archivo (grabación) · admin');
select is(pg_temp.intenta('colaborador', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '1', 'Leer archivo (grabación) · colaborador');
select is(pg_temp.intenta('lector', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '1', 'Leer archivo (grabación) · lector');
select is(pg_temp.intenta('solo_b', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '0', 'Leer archivo (grabación) · solo_b');
select is(pg_temp.intenta('ajeno', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '0', 'Leer archivo (grabación) · ajeno');
select is(pg_temp.intenta('nuevo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '0', 'Leer archivo (grabación) · nuevo');
select is(pg_temp.intenta('anonimo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0611'$$), '0', 'Leer archivo (grabación) · anonimo');
select is(pg_temp.intenta('admin', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '1', 'Leer archivo (grabación privada) · admin');
select is(pg_temp.intenta('colaborador', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '0', 'Leer archivo (grabación privada) · colaborador');
select is(pg_temp.intenta('lector', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '0', 'Leer archivo (grabación privada) · lector');
select is(pg_temp.intenta('solo_b', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '0', 'Leer archivo (grabación privada) · solo_b');
select is(pg_temp.intenta('ajeno', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '0', 'Leer archivo (grabación privada) · ajeno');
select is(pg_temp.intenta('nuevo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '0', 'Leer archivo (grabación privada) · nuevo');
select is(pg_temp.intenta('anonimo', $$select * from storage.objects where bucket_id = 'documentos' and name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0612'$$), '0', 'Leer archivo (grabación privada) · anonimo');

-- Subir
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '1', 'Subir archivo (normal) · admin');
select is(pg_temp.intenta('colaborador', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '1', 'Subir archivo (normal) · colaborador');
select is(pg_temp.intenta('lector', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Subir archivo (normal) · lector');
select is(pg_temp.intenta('solo_b', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Subir archivo (normal) · solo_b');
select is(pg_temp.intenta('ajeno', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Subir archivo (normal) · ajeno');
select is(pg_temp.intenta('nuevo', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Subir archivo (normal) · nuevo');
select is(pg_temp.intenta('anonimo', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Subir archivo (normal) · anonimo');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '1', 'Subir archivo (privado) · admin');
select is(pg_temp.intenta('colaborador', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '42501', 'Subir archivo (privado) · colaborador');
select is(pg_temp.intenta('lector', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '42501', 'Subir archivo (privado) · lector');
select is(pg_temp.intenta('solo_b', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '42501', 'Subir archivo (privado) · solo_b');
select is(pg_temp.intenta('ajeno', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '42501', 'Subir archivo (privado) · ajeno');
select is(pg_temp.intenta('nuevo', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '42501', 'Subir archivo (privado) · nuevo');
select is(pg_temp.intenta('anonimo', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0632')$$), '42501', 'Subir archivo (privado) · anonimo');

-- Rutas
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0699')$$), '42501', 'Rechaza una ruta sin fila en documentos');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0202/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Rechaza una ruta con el paciente equivocado');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', '00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Rechaza una ruta sin la carpeta paciente');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631/otro')$$), '42501', 'Rechaza una ruta con una carpeta de más');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631.pdf')$$), '42501', 'Rechaza una ruta con extensión');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'PACIENTE/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Rechaza una ruta en mayúsculas');
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('documentos', 'paciente/x/y')$$), '42501', 'Rechaza una ruta que no es un uuid');

insert into storage.buckets (id, name, public) values ('bucket-ficticio', 'bucket-ficticio', false);
select is(pg_temp.intenta('admin', $$insert into storage.objects (bucket_id, name) values ('bucket-ficticio', 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631')$$), '42501', 'Las políticas no abren otros buckets');

-- Los originales no cambian ni se borran
select is(pg_temp.intenta('admin', $$update storage.objects set name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0631' where name = 'paciente/00000000-0000-7000-8000-0000000a0201/00000000-0000-7000-8000-0000000a0601'$$), '0', 'Ni el administrador reemplaza un archivo');
select is_empty(
  $$select policyname from pg_policies where schemaname = 'storage' and tablename = 'objects' and cmd not in ('SELECT', 'INSERT')$$,
  'Storage no tiene políticas para cambiar ni borrar archivos');

select * from finish();
rollback;
