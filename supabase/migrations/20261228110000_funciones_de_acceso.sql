-- T-31 · Funciones de acceso (sección 7.2).
-- Viven en un esquema que la API no expone. SECURITY DEFINER: consultan accesos y
-- personas sin pasar por RLS; si no, las políticas se llamarían a sí mismas.
create schema privado;
revoke all on schema privado from public;
grant usage on schema privado to authenticated;

-- Por paciente ---------------------------------------------------------------

create function privado.rol_en_paciente(p_paciente_id uuid) returns text
language sql stable security definer set search_path = ''
as $$
  select a.rol from public.accesos a
  where a.paciente_id = p_paciente_id
    and a.usuario_id = (select auth.uid())
    and a.estado = 'activo'
    and a.eliminado_en is null
$$;

create function privado.puede_leer(p_paciente_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select privado.rol_en_paciente(p_paciente_id) is not null $$;

create function privado.puede_escribir(p_paciente_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select coalesce(privado.rol_en_paciente(p_paciente_id) in ('administrador', 'colaborador'), false) $$;

create function privado.es_admin_de(p_paciente_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select coalesce(privado.rol_en_paciente(p_paciente_id) = 'administrador', false) $$;

-- Por grupo ------------------------------------------------------------------

-- Rol más alto del usuario entre los pacientes del grupo. Quien creó el grupo actúa
-- como administrador mientras nadie haya tenido acceso a un paciente: así puede
-- registrar a las primeras personas.
create function privado.rol_en_grupo(p_grupo_id uuid) returns text
language sql stable security definer set search_path = ''
as $$
  select case
    when exists (
      select 1 from public.perfiles f
      where f.id = (select auth.uid()) and f.grupo_id = p_grupo_id
    ) and not exists (
      select 1 from public.accesos a
      join public.personas p on p.id = a.paciente_id
      where p.grupo_id = p_grupo_id
    ) then 'administrador'
    else (
      select a.rol from public.accesos a
      join public.personas p on p.id = a.paciente_id
      where p.grupo_id = p_grupo_id
        and a.usuario_id = (select auth.uid())
        and a.estado = 'activo'
        and a.eliminado_en is null
      order by array_position(array['administrador', 'colaborador', 'lector'], a.rol)
      limit 1
    )
  end
$$;

create function privado.tiene_acceso_al_grupo(p_grupo_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select privado.rol_en_grupo(p_grupo_id) is not null $$;

create function privado.puede_escribir_en_grupo(p_grupo_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select coalesce(privado.rol_en_grupo(p_grupo_id) in ('administrador', 'colaborador'), false) $$;

create function privado.es_admin_en_grupo(p_grupo_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select coalesce(privado.rol_en_grupo(p_grupo_id) = 'administrador', false) $$;

-- Por persona: a un paciente se llega por su acceso; a un pariente, por el grupo ----

create function privado.rol_en_persona(p_persona_id uuid) returns text
language sql stable security definer set search_path = ''
as $$
  select case when p.es_paciente
    then privado.rol_en_paciente(p.id)
    else privado.rol_en_grupo(p.grupo_id)
  end
  from public.personas p where p.id = p_persona_id
$$;

create function privado.puede_leer_persona(p_persona_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select privado.rol_en_persona(p_persona_id) is not null $$;

create function privado.puede_escribir_persona(p_persona_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select coalesce(privado.rol_en_persona(p_persona_id) in ('administrador', 'colaborador'), false) $$;

create function privado.es_admin_de_persona(p_persona_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$ select coalesce(privado.rol_en_persona(p_persona_id) = 'administrador', false) $$;

-- Un paciente recién creado todavía no tiene accesos: el trigger que da el de
-- administrador corre después de que Postgres evalúa las políticas.
create function privado.es_paciente_nuevo_mio(p_persona_id uuid, p_grupo_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select privado.es_admin_en_grupo(p_grupo_id)
    and not exists (select 1 from public.accesos a where a.paciente_id = p_persona_id)
$$;

create function privado.mismo_grupo(p_persona_a uuid, p_persona_b uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select exists (
    select 1 from public.personas a
    join public.personas b on b.grupo_id = a.grupo_id
    where a.id = p_persona_a and b.id = p_persona_b
  )
$$;

-- Perfiles -------------------------------------------------------------------

create function privado.mi_grupo() returns uuid
language sql stable security definer set search_path = ''
as $$ select f.grupo_id from public.perfiles f where f.id = (select auth.uid()) $$;

-- Incluye a quienes perdieron su acceso: siguen siendo autores de documentos.
create function privado.comparte_paciente(p_usuario_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select exists (
    select 1 from public.accesos otro
    where otro.usuario_id = p_usuario_id and privado.puede_leer(otro.paciente_id)
  )
$$;

-- Privacidad heredada: lo que sale de un original privado también es privado --------

-- Si el original no existe se trata como privado.
create function privado.origen_privado(p_origen_tipo text, p_origen_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select coalesce(case p_origen_tipo
    when 'documento' then (select d.privado from public.documentos d where d.id = p_origen_id)
    when 'grabacion' then (select g.privado from public.grabaciones g where g.id = p_origen_id)
  end, true)
$$;

create function privado.fuente_privada(p_documento_id uuid, p_extraccion_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select (p_documento_id is not null and privado.origen_privado('documento', p_documento_id))
    or exists (
      select 1 from public.extracciones e
      where e.id = p_extraccion_id and privado.origen_privado(e.origen_tipo, e.origen_id)
    )
$$;

-- Evita enlazar una fila con el documento o la extracción de otro paciente.
create function privado.fuente_del_paciente(
  p_paciente_id uuid, p_documento_id uuid, p_extraccion_id uuid
) returns boolean
language sql stable security definer set search_path = ''
as $$
  select (p_documento_id is null or exists (
      select 1 from public.documentos d
      where d.id = p_documento_id and d.paciente_id = p_paciente_id))
    and (p_extraccion_id is null or exists (
      select 1 from public.extracciones e
      where e.id = p_extraccion_id and e.paciente_id = p_paciente_id))
$$;

-- Un antecedente de un pariente puede salir del documento de un paciente de su grupo.
create function privado.documento_del_grupo(p_documento_id uuid, p_persona_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select p_documento_id is null or exists (
    select 1 from public.documentos d
    where d.id = p_documento_id and privado.mismo_grupo(d.paciente_id, p_persona_id)
  )
$$;

create function privado.resumen_privado(p_basado_en uuid[]) returns boolean
language sql stable security definer set search_path = ''
as $$
  select exists (select 1 from public.documentos d where d.id = any (p_basado_en) and d.privado)
    or exists (select 1 from public.grabaciones g where g.id = any (p_basado_en) and g.privado)
    or exists (select 1 from public.antecedentes a where a.id = any (p_basado_en) and a.privado)
    or exists (select 1 from public.extracciones e where e.id = any (p_basado_en)
      and privado.origen_privado(e.origen_tipo, e.origen_id))
    or exists (select 1 from public.procedimientos p where p.id = any (p_basado_en)
      and privado.fuente_privada(p.documento_id, p.extraccion_id))
    or exists (select 1 from public.pendientes p where p.id = any (p_basado_en)
      and privado.fuente_privada(p.documento_origen_id, p.extraccion_id))
$$;

-- Cola de IA -----------------------------------------------------------------

-- objetivo_id apunta a un documento, a una grabación o, en los resúmenes, al paciente.
create function privado.paciente_de_trabajo(p_tipo text, p_objetivo_id uuid) returns uuid
language sql stable security definer set search_path = ''
as $$
  select case
    when p_tipo = 'resumen' then
      (select p.id from public.personas p where p.id = p_objetivo_id and p.es_paciente)
    else coalesce(
      (select d.paciente_id from public.documentos d
        where d.id = p_objetivo_id and p_tipo in ('ocr', 'extraccion')),
      (select g.paciente_id from public.grabaciones g
        where g.id = p_objetivo_id and p_tipo in ('transcripcion', 'extraccion')))
  end
$$;

create function privado.trabajo_privado(p_objetivo_id uuid) returns boolean
language sql stable security definer set search_path = ''
as $$
  select exists (select 1 from public.documentos d where d.id = p_objetivo_id and d.privado)
    or exists (select 1 from public.grabaciones g where g.id = p_objetivo_id and g.privado)
$$;

-- Quién administra una fila: decide quién la elimina y quién ve su auditoría --------

create function privado.es_admin_de_fila(p_tabla text, p_fila jsonb) returns boolean
language sql stable security definer set search_path = ''
as $$
  select coalesce(case
    when p_tabla = 'grupos_familiares' then privado.es_admin_en_grupo((p_fila ->> 'id')::uuid)
    when p_tabla = 'personas' then privado.es_admin_de_persona((p_fila ->> 'id')::uuid)
    when p_tabla = 'antecedentes' then privado.es_admin_de_persona((p_fila ->> 'persona_id')::uuid)
    when p_tabla = 'filiaciones' then privado.es_admin_de_persona((p_fila ->> 'hijo_id')::uuid)
      and privado.es_admin_de_persona((p_fila ->> 'progenitor_id')::uuid)
    when p_tabla = 'parejas' then privado.es_admin_de_persona((p_fila ->> 'persona_a_id')::uuid)
      and privado.es_admin_de_persona((p_fila ->> 'persona_b_id')::uuid)
    when p_fila ? 'paciente_id' then privado.es_admin_de((p_fila ->> 'paciente_id')::uuid)
  end, false)
$$;

revoke all on all functions in schema privado from public;
grant execute on all functions in schema privado to authenticated;
