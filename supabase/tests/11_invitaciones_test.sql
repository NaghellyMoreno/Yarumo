-- Invitaciones de un solo uso (RF-11).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;
\ir soporte/usuarios.sql

select plan(24);

create temp table codigos (nombre text primary key, codigo text) on commit drop;
insert into codigos select 'lector', pg_temp.hace('admin', $$select crear_invitacion('00000000-0000-7000-8000-0000000a0201', 'lector')$$);
insert into codigos select 'colaborador', pg_temp.hace('admin', $$select crear_invitacion('00000000-0000-7000-8000-0000000a0201', 'colaborador')$$);
insert into codigos select 'vencida', pg_temp.hace('admin', $$select crear_invitacion('00000000-0000-7000-8000-0000000a0201', 'lector')$$);
create function pg_temp.aceptar(p_nombre text) returns text language sql as
  $$select format('select aceptar_invitacion(%L)', codigo) from pg_temp.codigos where nombre = p_nombre$$;
create function pg_temp.invitacion(p_nombre text) returns public.invitaciones language sql as
  $$select i from public.invitaciones i, pg_temp.codigos c
    where c.nombre = p_nombre and i.codigo_hash = encode(extensions.digest(c.codigo, 'sha256'), 'hex')$$;

-- Creación
select ok((select bool_and(codigo ~ '^[0-9a-f]{32}$') from codigos), 'El código tiene 128 bits');
select is((select count(*) from codigos where pg_temp.invitacion(nombre) is null), 0::bigint, 'En la base queda su hash');
select is_empty($$select 1 from invitaciones i, codigos c where to_jsonb(i)::text like '%' || c.codigo || '%'$$, 'Y nunca el código');
select is((select (pg_temp.invitacion('lector')).vence_en), now() + interval '72 hours', 'Vence a las 72 horas');
select is(pg_temp.intenta('admin', $$select crear_invitacion('00000000-0000-7000-8000-0000000a0201', 'dueno')$$), '23514', 'Rechaza un rol desconocido');
select is(pg_temp.intenta('admin', $$select crear_invitacion('00000000-0000-7000-8000-0000000a0202', 'lector')$$), '42501', 'No se invita a un paciente ajeno');

-- Rechazos
select is(pg_temp.intenta('anonimo', pg_temp.aceptar('lector')), '42501', 'El anónimo no acepta invitaciones');
select is(pg_temp.mensaje('nuevo', $$select aceptar_invitacion('codigo-incorrecto')$$), 'El código no es válido', 'Rechaza un código incorrecto');
select is(pg_temp.mensaje('nuevo', $$select aceptar_invitacion('hash-ficticio')$$), 'El código no es válido', 'El hash no sirve como código');
select is(pg_temp.mensaje('nuevo', $$select aceptar_invitacion(null)$$), 'El código no es válido', 'Rechaza un código nulo');
update invitaciones set vence_en = now() where id = (pg_temp.invitacion('vencida')).id;
select is(pg_temp.mensaje('nuevo', pg_temp.aceptar('vencida')), 'La invitación venció', 'Rechaza una invitación vencida');
select is(pg_temp.mensaje('lector', pg_temp.aceptar('colaborador')), 'Ya tienes acceso a este paciente', 'Una invitación no cambia un rol existente');
select is((select (pg_temp.invitacion('colaborador')).usada_en), null, 'Y el código no se gasta');
select is((select count(*) from accesos where usuario_id = '00000000-0000-7000-8000-0000000a0006'), 0::bigint, 'Ningún rechazo dio acceso');

-- Uso válido
select is(pg_temp.hace('nuevo', pg_temp.aceptar('lector')), '00000000-0000-7000-8000-0000000a0201', 'Una invitación válida devuelve el paciente');
select is((select rol || ' ' || estado from accesos where usuario_id = '00000000-0000-7000-8000-0000000a0006'), 'lector activo', 'Crea el acceso con el rol de la invitación');
select is((select (pg_temp.invitacion('lector')).usada_por), '00000000-0000-7000-8000-0000000a0006'::uuid, 'Registra quién la usó');
select is((select grupo_id from perfiles where id = '00000000-0000-7000-8000-0000000a0006'), '00000000-0000-7000-8000-0000000a0101'::uuid, 'Une el perfil al grupo del paciente');
select is(pg_temp.intenta('nuevo', $$select * from documentos where paciente_id = '00000000-0000-7000-8000-0000000a0201'$$), '1', 'Ya ve los documentos que no son privados');
select is(pg_temp.mensaje('ajeno', pg_temp.aceptar('lector')), 'La invitación ya fue usada', 'Un código solo sirve una vez');

-- Con un segundo grupo
select is(pg_temp.hace('ajeno', format('select aceptar_invitacion(%L)', '  ' || upper((select codigo from codigos where nombre = 'colaborador')) || ' ')),
  '00000000-0000-7000-8000-0000000a0201', 'Acepta el código con espacios o mayúsculas');
select is((select grupo_id from perfiles where id = '00000000-0000-7000-8000-0000000a0005'), '00000000-0000-7000-8000-0000000a0102'::uuid, 'Quien ya tenía grupo lo conserva');

-- Volver después de una revocación
update accesos set estado = 'revocado' where usuario_id = '00000000-0000-7000-8000-0000000a0006';
insert into codigos select 'regreso', pg_temp.hace('admin', $$select crear_invitacion('00000000-0000-7000-8000-0000000a0201', 'colaborador')$$);
select is(pg_temp.hace('nuevo', pg_temp.aceptar('regreso')), '00000000-0000-7000-8000-0000000a0201', 'Quien fue revocado puede volver con otra invitación');
select is(pg_temp.hace('nuevo', $$select privado.rol_en_paciente('00000000-0000-7000-8000-0000000a0201')$$), 'colaborador', 'Y recibe el rol nuevo');

select * from finish();
rollback;
