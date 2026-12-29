-- T-31 · Lo que una política no puede comparar: la fila nueva contra la anterior.
-- Se usan triggers y no privilegios de columna porque la outbox envía la fila completa
-- con upsert (8.1): repetir el mismo valor se acepta y cambiarlo se rechaza.
-- seq_servidor no aparece aquí: marcar_sincronizacion ya ignora el del cliente (T-30).

-- SECURITY INVOKER a propósito: current_user distingue al cliente del procesador y de
-- las funciones del servidor, que sí pueden hacer estos cambios.
-- Los argumentos del trigger son las columnas que no cambian.
create function privado.proteger_fila() returns trigger
language plpgsql set search_path = ''
as $$
declare
  anterior jsonb := to_jsonb(old);
  nueva jsonb := to_jsonb(new);
  columna text;
begin
  if current_user not in ('anon', 'authenticated') then
    return new;
  end if;
  foreach columna in array tg_argv loop
    if nueva -> columna is distinct from anterior -> columna then
      raise exception 'No se puede cambiar % en %', columna, tg_table_name using errcode = '42501';
    end if;
  end loop;
  if nueva -> 'eliminado_en' is distinct from anterior -> 'eliminado_en'
    and not privado.es_admin_de_fila(tg_table_name, anterior) then
    raise exception 'Solo un administrador puede eliminar en %', tg_table_name using errcode = '42501';
  end if;
  -- Si volviera a ser pariente, todo el grupo vería sus datos.
  if tg_table_name = 'personas'
    and (anterior ->> 'es_paciente')::boolean and not (nueva ->> 'es_paciente')::boolean then
    raise exception 'Un paciente no puede volver a ser solo pariente' using errcode = '42501';
  end if;
  return new;
end;
$$;

-- AFTER INSERT: en un upsert que termina en update no corre, así que otro colaborador
-- puede editar un documento sin aparecer como su autor.
create function privado.comprobar_alta() returns trigger
language plpgsql set search_path = ''
as $$
declare
  nueva jsonb := to_jsonb(new);
begin
  if current_user not in ('anon', 'authenticated') then
    return null;
  end if;
  if nueva ? 'creado_por' and (nueva ->> 'creado_por')::uuid is distinct from auth.uid() then
    raise exception 'creado_por debe ser quien crea la fila' using errcode = '42501';
  end if;
  if nueva ->> 'eliminado_en' is not null
    and not privado.es_admin_de_fila(tg_table_name, nueva) then
    raise exception 'Solo un administrador puede eliminar en %', tg_table_name using errcode = '42501';
  end if;
  return null;
end;
$$;

create trigger proteger_fila before update on public.grupos_familiares
  for each row execute function privado.proteger_fila('id');
create trigger proteger_fila before update on public.perfiles
  for each row execute function privado.proteger_fila('id', 'grupo_id');
create trigger proteger_fila before update on public.personas
  for each row execute function privado.proteger_fila('id', 'grupo_id');
create trigger proteger_fila before update on public.filiaciones
  for each row execute function privado.proteger_fila('id');
create trigger proteger_fila before update on public.parejas
  for each row execute function privado.proteger_fila('id');
create trigger proteger_fila before update on public.accesos
  for each row execute function privado.proteger_fila('id', 'paciente_id', 'usuario_id');
create trigger proteger_fila before update on public.documentos
  for each row execute function privado.proteger_fila('id', 'paciente_id', 'creado_por');
create trigger proteger_fila before update on public.grabaciones
  for each row execute function privado.proteger_fila('id', 'paciente_id', 'creado_por');
create trigger proteger_fila before update on public.procedimientos
  for each row execute function privado.proteger_fila('id', 'paciente_id');
create trigger proteger_fila before update on public.pendientes
  for each row execute function privado.proteger_fila('id', 'paciente_id');
create trigger proteger_fila before update on public.antecedentes
  for each row execute function privado.proteger_fila('id', 'persona_id');

create trigger comprobar_alta after insert on public.perfiles
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.personas
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.filiaciones
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.parejas
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.documentos
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.grabaciones
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.procedimientos
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.pendientes
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.antecedentes
  for each row execute function privado.comprobar_alta();

-- Extracciones: el cliente solo revisa las propuestas. Quién y cuándo los pone el servidor.
create function privado.revisar_extraccion() returns trigger
language plpgsql set search_path = ''
as $$
begin
  if current_user not in ('anon', 'authenticated') then
    return new;
  end if;
  if old.estado <> 'propuesto' then
    raise exception 'La extracción ya fue revisada' using errcode = '42501';
  end if;
  if new.estado = 'propuesto' then
    raise exception 'La revisión debe confirmar, corregir o rechazar' using errcode = '42501';
  end if;
  new.revisado_por := auth.uid();
  new.revisado_en := pg_catalog.clock_timestamp();
  new.version := old.version + 1;
  return new;
end;
$$;

create trigger revisar_extraccion before update on public.extracciones
  for each row execute function privado.revisar_extraccion();

-- Vale para todos, también para el servidor. Es AFTER para contar el resultado final
-- de la sentencia; ordenar_sincronizacion evita que dos administradores se revoquen a la vez.
create function privado.conservar_administrador() returns trigger
language plpgsql security definer set search_path = ''
as $$
begin
  if not exists (
    select 1 from public.accesos a
    where a.paciente_id = old.paciente_id and a.rol = 'administrador'
      and a.estado = 'activo' and a.eliminado_en is null
  ) then
    raise exception 'El paciente debe conservar al menos un administrador' using errcode = '23514';
  end if;
  return null;
end;
$$;

create trigger conservar_administrador after update on public.accesos
  for each row
  when (old.rol = 'administrador' and old.estado = 'activo' and old.eliminado_en is null)
  execute function privado.conservar_administrador();

-- Quien crea un paciente, o convierte a un pariente en paciente, queda como administrador.
-- Sin usuario (semilla o procesador) no se crea ningún acceso.
create function privado.dar_acceso_a_quien_crea() returns trigger
language plpgsql security definer set search_path = ''
as $$
begin
  if auth.uid() is not null then
    insert into public.accesos (id, paciente_id, usuario_id, rol, estado)
    values (pg_catalog.gen_random_uuid(), new.id, auth.uid(), 'administrador', 'activo');
  end if;
  return null;
end;
$$;

create trigger dar_acceso_al_crear after insert on public.personas
  for each row when (new.es_paciente)
  execute function privado.dar_acceso_a_quien_crea();
create trigger dar_acceso_al_convertir after update on public.personas
  for each row when (new.es_paciente and not old.es_paciente)
  execute function privado.dar_acceso_a_quien_crea();

revoke all on function privado.proteger_fila() from public;
revoke all on function privado.comprobar_alta() from public;
revoke all on function privado.revisar_extraccion() from public;
revoke all on function privado.conservar_administrador() from public;
revoke all on function privado.dar_acceso_a_quien_crea() from public;
