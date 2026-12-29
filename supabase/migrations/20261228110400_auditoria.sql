-- T-31 · Auditoría de altas y cambios (RF-11). Registrar lecturas queda para T-36:
-- Postgres no tiene triggers de lectura.

create function privado.auditar() returns trigger
language plpgsql security definer set search_path = ''
as $$
declare
  v_accion text := 'editar';
begin
  if tg_op = 'INSERT' then
    v_accion := 'crear';
  elsif to_jsonb(old) ->> 'eliminado_en' is null and to_jsonb(new) ->> 'eliminado_en' is not null then
    v_accion := 'eliminar';
  end if;
  insert into public.auditoria (id, usuario_id, accion, entidad, entidad_id)
  values (pg_catalog.gen_random_uuid(), auth.uid(), v_accion, tg_table_name, new.id);
  return null;
end;
$$;
revoke all on function privado.auditar() from public;

create trigger auditar after insert or update on public.personas
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.filiaciones
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.parejas
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.accesos
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.invitaciones
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.documentos
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.grabaciones
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.extracciones
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.procedimientos
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.pendientes
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.antecedentes
  for each row execute function privado.auditar();
create trigger auditar after insert or update on public.resumenes
  for each row execute function privado.auditar();

-- La auditoría no guarda el paciente: se obtiene de la fila auditada.
create function privado.puede_auditar(p_entidad text, p_entidad_id uuid) returns boolean
language plpgsql stable security definer set search_path = ''
as $$
declare
  v_fila jsonb;
begin
  if p_entidad not in (
    'personas', 'filiaciones', 'parejas', 'accesos', 'invitaciones', 'documentos',
    'grabaciones', 'extracciones', 'procedimientos', 'pendientes', 'antecedentes', 'resumenes'
  ) then
    return false;
  end if;
  execute pg_catalog.format('select to_jsonb(t) from public.%I t where t.id = $1', p_entidad)
    into v_fila using p_entidad_id;
  return v_fila is not null and privado.es_admin_de_fila(p_entidad, v_fila);
end;
$$;
revoke all on function privado.puede_auditar(text, uuid) from public;
grant execute on function privado.puede_auditar(text, uuid) to authenticated;

create policy leer on public.auditoria for select to authenticated
  using (privado.puede_auditar(entidad, entidad_id));

-- Nadie la modifica por la API, tampoco el procesador.
revoke insert, update, delete, truncate on public.auditoria from service_role;
