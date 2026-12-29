-- T-31 · Archivos del bucket documentos (sección 7.2).
-- Ruta: paciente/{paciente_id}/{archivo_id}, donde archivo_id es el id del documento o
-- de la grabación. La fila debe existir antes de subir el archivo: ella dice si es privado.

-- Paciente y privacidad del archivo; nulos si la ruta no corresponde a una fila.
create function privado.archivo_de_ruta(p_ruta text, out paciente_id uuid, out es_privado boolean)
language plpgsql stable security definer set search_path = ''
as $$
declare
  v_paciente uuid;
  v_archivo uuid;
begin
  -- Solo minúsculas: cada archivo tiene una única ruta posible.
  if p_ruta !~ '^paciente/[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}/[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$' then
    return;
  end if;
  v_paciente := pg_catalog.split_part(p_ruta, '/', 2)::uuid;
  v_archivo := pg_catalog.split_part(p_ruta, '/', 3)::uuid;
  select f.paciente_id, f.privado into paciente_id, es_privado
  from (
    select d.id, d.paciente_id, d.privado from public.documentos d
    union all
    select g.id, g.paciente_id, g.privado from public.grabaciones g
  ) f
  where f.id = v_archivo and f.paciente_id = v_paciente;
end;
$$;

create function privado.puede_leer_archivo(p_ruta text) returns boolean
language sql stable security definer set search_path = ''
as $$
  select case when a.es_privado
    then privado.es_admin_de(a.paciente_id) else privado.puede_leer(a.paciente_id) end
  from privado.archivo_de_ruta(p_ruta) a
$$;

create function privado.puede_subir_archivo(p_ruta text) returns boolean
language sql stable security definer set search_path = ''
as $$
  select case when a.es_privado
    then privado.es_admin_de(a.paciente_id) else privado.puede_escribir(a.paciente_id) end
  from privado.archivo_de_ruta(p_ruta) a
$$;

revoke all on function privado.archivo_de_ruta(text) from public;
revoke all on function privado.puede_leer_archivo(text) from public;
revoke all on function privado.puede_subir_archivo(text) from public;
grant execute on function privado.puede_leer_archivo(text) to authenticated;
grant execute on function privado.puede_subir_archivo(text) to authenticated;

-- Sin UPDATE ni DELETE: los originales son inmutables (8.3).
create policy "documentos: leer" on storage.objects for select to authenticated
  using (bucket_id = 'documentos' and privado.puede_leer_archivo(name));
create policy "documentos: subir" on storage.objects for insert to authenticated
  with check (bucket_id = 'documentos' and privado.puede_subir_archivo(name));
