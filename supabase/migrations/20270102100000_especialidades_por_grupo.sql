-- T-16 · Especialidades propias de cada grupo y ajustes sobre las globales (ADR 0010).
-- Las globales (grupo_id nulo) son de solo lectura para todos. Un grupo las renombra,
-- ordena u oculta con ajustes_especialidad, sin cambiar lo que ven los demás.

alter table public.especialidades
  add column grupo_id uuid references public.grupos_familiares (id) on delete restrict,
  add constraint especialidades_nombre_check check (btrim(nombre) <> '');
create index especialidades_grupo_id_idx on public.especialidades (grupo_id);

-- Un nombre_visible o un orden nulo conserva el valor global.
create table public.ajustes_especialidad (
  id uuid primary key,
  grupo_id uuid not null references public.grupos_familiares (id) on delete restrict,
  especialidad_id uuid not null references public.especialidades (id) on delete restrict,
  nombre_visible text check (btrim(nombre_visible) <> ''),
  orden integer,
  activa boolean not null default true,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null,

  -- La app calcula el id a partir de este par: dos celulares sin conexión crean la misma fila.
  unique (grupo_id, especialidad_id)
);

alter table public.ajustes_especialidad enable row level security;
create index ajustes_especialidad_especialidad_id_idx on public.ajustes_especialidad (especialidad_id);
create index ajustes_especialidad_seq_servidor_idx on public.ajustes_especialidad (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.ajustes_especialidad
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.ajustes_especialidad
  for each row execute function public.marcar_sincronizacion();

-- Funciones ------------------------------------------------------------------

create function privado.es_especialidad_global(p_especialidad_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select exists (
    select 1 from public.especialidades e where e.id = p_especialidad_id and e.grupo_id is null
  )
$$;

-- La llave foránea no basta: acepta la especialidad de otro grupo. El argumento del
-- trigger es la columna con la persona. Vale para todos, también para el procesador.
create function privado.comprobar_especialidad() returns trigger
language plpgsql security definer set search_path = ''
as $$
begin
  if exists (
    select 1 from public.especialidades e
    where e.id = new.especialidad_id
      and e.grupo_id is not null
      and e.grupo_id is distinct from (
        select p.grupo_id from public.personas p
        where p.id = (to_jsonb(new) ->> tg_argv[0])::uuid
      )
  ) then
    raise exception 'La especialidad es de otro grupo' using errcode = '42501';
  end if;
  return new;
end;
$$;

revoke all on function privado.es_especialidad_global(uuid) from public;
revoke all on function privado.comprobar_especialidad() from public;
grant execute on function privado.es_especialidad_global(uuid) to authenticated;

create trigger comprobar_especialidad before insert or update on public.documentos
  for each row execute function privado.comprobar_especialidad('paciente_id');
create trigger comprobar_especialidad before insert or update on public.grabaciones
  for each row execute function privado.comprobar_especialidad('paciente_id');
create trigger comprobar_especialidad before insert or update on public.procedimientos
  for each row execute function privado.comprobar_especialidad('paciente_id');
create trigger comprobar_especialidad before insert or update on public.pendientes
  for each row execute function privado.comprobar_especialidad('paciente_id');
create trigger comprobar_especialidad before insert or update on public.resumenes
  for each row execute function privado.comprobar_especialidad('paciente_id');
create trigger comprobar_especialidad before insert or update on public.antecedentes
  for each row execute function privado.comprobar_especialidad('persona_id');

-- es_admin_de_fila no conoce estas dos tablas y responde falso. Por eso ningún cliente
-- puede cambiar eliminado_en: las especialidades se ocultan, no se borran.
create trigger proteger_fila before update on public.especialidades
  for each row execute function privado.proteger_fila('id', 'grupo_id');
create trigger proteger_fila before update on public.ajustes_especialidad
  for each row execute function privado.proteger_fila('id', 'grupo_id', 'especialidad_id');
create trigger comprobar_alta after insert on public.especialidades
  for each row execute function privado.comprobar_alta();
create trigger comprobar_alta after insert on public.ajustes_especialidad
  for each row execute function privado.comprobar_alta();

-- Privilegios y políticas ------------------------------------------------------

revoke all on public.ajustes_especialidad from anon, authenticated;
grant select, insert, update on public.ajustes_especialidad to authenticated;
grant insert, update on public.especialidades to authenticated;

drop policy leer on public.especialidades;
create policy leer on public.especialidades for select to authenticated
  using (grupo_id is null or privado.tiene_acceso_al_grupo(grupo_id));
create policy insertar on public.especialidades for insert to authenticated
  with check (grupo_id is not null and privado.es_admin_en_grupo(grupo_id));
create policy actualizar on public.especialidades for update to authenticated
  using (grupo_id is not null and privado.es_admin_en_grupo(grupo_id))
  with check (grupo_id is not null and privado.es_admin_en_grupo(grupo_id));

create policy leer on public.ajustes_especialidad for select to authenticated
  using (privado.tiene_acceso_al_grupo(grupo_id));
create policy insertar on public.ajustes_especialidad for insert to authenticated
  with check (privado.es_admin_en_grupo(grupo_id) and privado.es_especialidad_global(especialidad_id));
create policy actualizar on public.ajustes_especialidad for update to authenticated
  using (privado.es_admin_en_grupo(grupo_id))
  with check (privado.es_admin_en_grupo(grupo_id) and privado.es_especialidad_global(especialidad_id));
