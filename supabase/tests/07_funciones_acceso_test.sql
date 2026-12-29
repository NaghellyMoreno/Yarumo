-- Funciones de acceso del esquema privado (sección 7.2).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

select plan(23);

-- Rol por paciente
select is(pg_temp.hace('admin', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), 'administrador', 'El administrador de A tiene su rol');
select is(pg_temp.hace('colaborador', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), 'colaborador', 'El colaborador de A tiene su rol');
select is(pg_temp.hace('lector', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), 'lector', 'El lector de A tiene su rol');
select is(pg_temp.hace('solo_b', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), null, 'Sin acceso a A no hay rol');

select is(pg_temp.hace('lector', $$select privado.puede_leer('00000000-0000-7000-8000-0000000a0201')$$), 'true', 'El lector puede leer');
select is(pg_temp.hace('lector', $$select privado.puede_escribir('00000000-0000-7000-8000-0000000a0201')$$), 'false', 'El lector no puede escribir');
select is(pg_temp.hace('colaborador', $$select privado.puede_escribir('00000000-0000-7000-8000-0000000a0201')$$), 'true', 'El colaborador puede escribir');
select is(pg_temp.hace('colaborador', $$select privado.es_admin_de('00000000-0000-7000-8000-0000000a0201')$$), 'false', 'El colaborador no es administrador');
select is(pg_temp.hace('admin', $$select privado.es_admin_de('00000000-0000-7000-8000-0000000a0201')$$), 'true', 'El administrador lo es de A');
select is(pg_temp.hace('admin', $$select privado.es_admin_de('00000000-0000-7000-8000-0000000a0202')$$), 'false', 'Y no lo es de B');
select is(pg_temp.hace('solo_b', $$select privado.puede_leer('00000000-0000-7000-8000-0000000a0201')$$), 'false', 'Sin acceso, puede_leer es falso y no nulo');

-- Acceso al grupo
select is(pg_temp.hace('lector', $$select privado.tiene_acceso_al_grupo('00000000-0000-7000-8000-0000000a0101')$$), 'true', 'Con acceso a A se llega al grupo');
select is(pg_temp.hace('solo_b', $$select privado.tiene_acceso_al_grupo('00000000-0000-7000-8000-0000000a0101')$$), 'true', 'Con acceso a B también');
select is(pg_temp.hace('ajeno', $$select privado.tiene_acceso_al_grupo('00000000-0000-7000-8000-0000000a0101')$$), 'false', 'Otra familia no llega al grupo');
select is(pg_temp.hace('nuevo', $$select privado.tiene_acceso_al_grupo('00000000-0000-7000-8000-0000000a0101')$$), 'false', 'Una cuenta nueva no llega al grupo');

-- Un acceso revocado o eliminado deja de contar
update accesos set estado = 'revocado' where id = '00000000-0000-7000-8000-0000000a0403';
update accesos set eliminado_en = now() where id = '00000000-0000-7000-8000-0000000a0402';
select is(pg_temp.hace('lector', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), null, 'Un acceso revocado no da rol');
select is(pg_temp.hace('lector', $$select privado.tiene_acceso_al_grupo('00000000-0000-7000-8000-0000000a0101')$$), 'false', 'Ni acceso al grupo, aunque el perfil siga en él');
select is(pg_temp.hace('colaborador', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), null, 'Un acceso eliminado no da rol');
select is(pg_temp.intenta('lector', $$select * from documentos where paciente_id = '00000000-0000-7000-8000-0000000a0201'$$), '0', 'Quien fue revocado ya no ve documentos');
select is(pg_temp.intenta('lector', $$select * from accesos where usuario_id = auth.uid()$$), '1', 'Pero ve que su acceso fue revocado');

-- Configuración
select is(pg_temp.intenta('anonimo', $$select privado.puede_leer('00000000-0000-7000-8000-0000000a0201')$$), '42501', 'El anónimo no puede llamar las funciones');
select is_empty(
  $$select p.oid::regprocedure from pg_proc p
    where p.pronamespace = 'privado'::regnamespace
      and not coalesce(p.proconfig, '{}') @> array['search_path=""']$$,
  'Todas las funciones fijan un search_path vacío');
select is_empty(
  $$select p.oid::regprocedure from pg_proc p
    where p.pronamespace = 'privado'::regnamespace and p.prorettype <> 'trigger'::regtype
      and not (p.prosecdef and p.provolatile = 's')$$,
  'Todas las funciones de acceso son SECURITY DEFINER y STABLE');

select * from finish();
rollback;
