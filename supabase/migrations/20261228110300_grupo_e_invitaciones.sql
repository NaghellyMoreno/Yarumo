-- T-31 · Arranque del grupo e invitaciones (RF-01 y RF-11).
-- Están en public porque la app las llama por la API.

create function public.crear_grupo_familiar(nombre text) returns uuid
language plpgsql security definer set search_path = ''
as $$
declare
  v_grupo_actual uuid;
  v_grupo uuid := pg_catalog.gen_random_uuid();
begin
  if auth.uid() is null then
    raise exception 'Debes iniciar sesión' using errcode = '42501';
  end if;
  if coalesce(pg_catalog.btrim(crear_grupo_familiar.nombre), '') = '' then
    raise exception 'El grupo necesita un nombre' using errcode = '23514';
  end if;
  select f.grupo_id into v_grupo_actual from public.perfiles f
    where f.id = auth.uid() for update;
  if not found then
    raise exception 'Primero crea tu perfil';
  end if;
  if v_grupo_actual is not null then
    raise exception 'Ya perteneces a un grupo familiar';
  end if;

  insert into public.grupos_familiares (id, nombre)
    values (v_grupo, pg_catalog.btrim(crear_grupo_familiar.nombre));
  update public.perfiles set grupo_id = v_grupo where id = auth.uid();
  return v_grupo;
end;
$$;

-- Devuelve el código una sola vez: en la base solo queda su hash.
create function public.crear_invitacion(paciente_id uuid, rol text) returns text
language plpgsql security definer set search_path = ''
as $$
declare
  -- 128 bits al azar: no se puede adivinar, así que un hash sin sal es suficiente.
  v_codigo text := pg_catalog.encode(extensions.gen_random_bytes(16), 'hex');
begin
  if not privado.es_admin_de(crear_invitacion.paciente_id) then
    raise exception 'Solo un administrador puede invitar' using errcode = '42501';
  end if;
  insert into public.invitaciones (id, paciente_id, rol, codigo_hash, vence_en)
  values (
    pg_catalog.gen_random_uuid(), crear_invitacion.paciente_id, crear_invitacion.rol,
    pg_catalog.encode(extensions.digest(v_codigo, 'sha256'), 'hex'),
    pg_catalog.now() + interval '72 hours'
  );
  return v_codigo;
end;
$$;

-- Devuelve el paciente al que se obtuvo acceso.
create function public.aceptar_invitacion(codigo text) returns uuid
language plpgsql security definer set search_path = ''
as $$
declare
  v_invitacion public.invitaciones;
begin
  if auth.uid() is null then
    raise exception 'Debes iniciar sesión' using errcode = '42501';
  end if;
  if not exists (select 1 from public.perfiles f where f.id = auth.uid()) then
    raise exception 'Primero crea tu perfil';
  end if;

  -- FOR UPDATE: si dos personas usan el mismo código a la vez, solo una entra.
  select i.* into v_invitacion from public.invitaciones i
    where i.codigo_hash = pg_catalog.encode(extensions.digest(
      pg_catalog.lower(pg_catalog.btrim(aceptar_invitacion.codigo)), 'sha256'), 'hex')
    for update;
  if not found then
    raise exception 'El código no es válido';
  end if;
  if v_invitacion.usada_en is not null then
    raise exception 'La invitación ya fue usada';
  end if;
  if v_invitacion.vence_en <= pg_catalog.now() then
    raise exception 'La invitación venció';
  end if;
  -- Así una invitación nunca cambia un rol que ya existe, y el código no se gasta.
  if privado.puede_leer(v_invitacion.paciente_id) then
    raise exception 'Ya tienes acceso a este paciente';
  end if;

  insert into public.accesos (id, paciente_id, usuario_id, rol, estado)
    values (pg_catalog.gen_random_uuid(), v_invitacion.paciente_id, auth.uid(), v_invitacion.rol, 'activo');
  update public.invitaciones i set usada_por = auth.uid(), usada_en = pg_catalog.now()
    where i.id = v_invitacion.id;
  update public.perfiles f
    set grupo_id = (select p.grupo_id from public.personas p where p.id = v_invitacion.paciente_id)
    where f.id = auth.uid() and f.grupo_id is null;
  return v_invitacion.paciente_id;
end;
$$;

revoke all on function public.crear_grupo_familiar(text) from public, anon;
revoke all on function public.crear_invitacion(uuid, text) from public, anon;
revoke all on function public.aceptar_invitacion(text) from public, anon;
grant execute on function public.crear_grupo_familiar(text) to authenticated;
grant execute on function public.crear_invitacion(uuid, text) to authenticated;
grant execute on function public.aceptar_invitacion(text) to authenticated;
