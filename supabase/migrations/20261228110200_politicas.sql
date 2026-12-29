-- T-31 · Privilegios y políticas por tabla (sección 7.2).
-- No se filtra eliminado_en: los celulares deben recibir los borrados al sincronizar.
-- En un upsert, Postgres exige también la política de INSERT aunque la fila ya exista.

-- Se parte de cero. El anónimo no recibe nada y nadie recibe DELETE.
revoke all on all tables in schema public from anon, authenticated;

grant select on all tables in schema public to authenticated;
grant insert, update on
  public.perfiles, public.personas, public.filiaciones, public.parejas,
  public.documentos, public.grabaciones, public.procedimientos,
  public.pendientes, public.antecedentes
  to authenticated;
grant update on public.grupos_familiares, public.accesos to authenticated;
grant update (estado, revisado_por, revisado_en) on public.extracciones to authenticated;
grant insert on public.trabajos_ia to authenticated;

-- Grupo y perfiles -----------------------------------------------------------

create policy leer on public.grupos_familiares for select to authenticated
  using (privado.tiene_acceso_al_grupo(id));
create policy actualizar on public.grupos_familiares for update to authenticated
  using (privado.es_admin_en_grupo(id)) with check (privado.es_admin_en_grupo(id));

create policy leer on public.perfiles for select to authenticated
  using (id = (select auth.uid()) or privado.comparte_paciente(id));
-- El grupo solo lo asignan crear_grupo_familiar y aceptar_invitacion.
create policy insertar on public.perfiles for insert to authenticated
  with check (id = (select auth.uid()) and grupo_id is not distinct from privado.mi_grupo());
create policy actualizar on public.perfiles for update to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

-- Personas: los pacientes por su acceso, los parientes por el grupo ---------------

create policy leer on public.personas for select to authenticated
  using (case when es_paciente
    then privado.puede_leer(id) or privado.es_paciente_nuevo_mio(id, grupo_id)
    else privado.tiene_acceso_al_grupo(grupo_id)
  end);
-- Crear pacientes es de administradores: si no, un lector crearía uno, quedaría como
-- su administrador y vería los privados de los parientes. puede_escribir(id) solo es
-- cierto si el paciente ya existe: permite el upsert de un colaborador.
create policy insertar on public.personas for insert to authenticated
  with check (case when es_paciente
    then privado.es_admin_en_grupo(grupo_id) or privado.puede_escribir(id)
    else privado.puede_escribir_en_grupo(grupo_id)
  end);
create policy actualizar on public.personas for update to authenticated
  using (case when es_paciente
    then privado.puede_escribir(id)
    else privado.puede_escribir_en_grupo(grupo_id)
  end)
  with check (case when es_paciente
    then privado.puede_escribir(id) or privado.es_paciente_nuevo_mio(id, grupo_id)
    else privado.puede_escribir_en_grupo(grupo_id)
  end);

create policy leer on public.filiaciones for select to authenticated
  using (privado.puede_leer_persona(hijo_id) and privado.puede_leer_persona(progenitor_id));
create policy insertar on public.filiaciones for insert to authenticated
  with check (privado.puede_escribir_persona(hijo_id)
    and privado.puede_escribir_persona(progenitor_id)
    and privado.mismo_grupo(hijo_id, progenitor_id));
create policy actualizar on public.filiaciones for update to authenticated
  using (privado.puede_escribir_persona(hijo_id) and privado.puede_escribir_persona(progenitor_id))
  with check (privado.puede_escribir_persona(hijo_id)
    and privado.puede_escribir_persona(progenitor_id)
    and privado.mismo_grupo(hijo_id, progenitor_id));

create policy leer on public.parejas for select to authenticated
  using (privado.puede_leer_persona(persona_a_id) and privado.puede_leer_persona(persona_b_id));
create policy insertar on public.parejas for insert to authenticated
  with check (privado.puede_escribir_persona(persona_a_id)
    and privado.puede_escribir_persona(persona_b_id)
    and privado.mismo_grupo(persona_a_id, persona_b_id));
create policy actualizar on public.parejas for update to authenticated
  using (privado.puede_escribir_persona(persona_a_id) and privado.puede_escribir_persona(persona_b_id))
  with check (privado.puede_escribir_persona(persona_a_id)
    and privado.puede_escribir_persona(persona_b_id)
    and privado.mismo_grupo(persona_a_id, persona_b_id));

create policy leer on public.antecedentes for select to authenticated
  using (case when privado
    then privado.es_admin_de_persona(persona_id)
    else privado.puede_leer_persona(persona_id)
  end);
create policy insertar on public.antecedentes for insert to authenticated
  with check (case when privado
    then privado.es_admin_de_persona(persona_id)
    else privado.puede_escribir_persona(persona_id)
  end and privado.documento_del_grupo(documento_id, persona_id));
create policy actualizar on public.antecedentes for update to authenticated
  using (case when privado
    then privado.es_admin_de_persona(persona_id)
    else privado.puede_escribir_persona(persona_id)
  end)
  with check (case when privado
    then privado.es_admin_de_persona(persona_id)
    else privado.puede_escribir_persona(persona_id)
  end and privado.documento_del_grupo(documento_id, persona_id));

-- Accesos e invitaciones: se crean solo con las funciones del servidor ---------------

create policy leer on public.accesos for select to authenticated
  using (usuario_id = (select auth.uid()) or privado.es_admin_de(paciente_id));
create policy actualizar on public.accesos for update to authenticated
  using (privado.es_admin_de(paciente_id)) with check (privado.es_admin_de(paciente_id));

create policy leer on public.invitaciones for select to authenticated
  using (privado.es_admin_de(paciente_id));

-- Catálogos ------------------------------------------------------------------

create policy leer on public.especialidades for select to authenticated using (true);
create policy leer on public.tipos_documento for select to authenticated using (true);

-- Documentos y grabaciones ---------------------------------------------------

create policy leer on public.documentos for select to authenticated
  using (case when privado then privado.es_admin_de(paciente_id) else privado.puede_leer(paciente_id) end);
create policy insertar on public.documentos for insert to authenticated
  with check (case when privado then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end);
create policy actualizar on public.documentos for update to authenticated
  using (case when privado then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end)
  with check (case when privado then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end);

create policy leer on public.grabaciones for select to authenticated
  using (case when privado then privado.es_admin_de(paciente_id) else privado.puede_leer(paciente_id) end);
create policy insertar on public.grabaciones for insert to authenticated
  with check (case when privado then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end);
create policy actualizar on public.grabaciones for update to authenticated
  using (case when privado then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end)
  with check (case when privado then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end);

-- Lo que sale de un original privado solo lo ve el administrador -------------------

create policy leer on public.extracciones for select to authenticated
  using (case when privado.origen_privado(origen_tipo, origen_id)
    then privado.es_admin_de(paciente_id) else privado.puede_leer(paciente_id) end);
create policy actualizar on public.extracciones for update to authenticated
  using (case when privado.origen_privado(origen_tipo, origen_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end)
  with check (case when privado.origen_privado(origen_tipo, origen_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end);

create policy leer on public.procedimientos for select to authenticated
  using (case when privado.fuente_privada(documento_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_leer(paciente_id) end);
create policy insertar on public.procedimientos for insert to authenticated
  with check (case when privado.fuente_privada(documento_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end
    and privado.fuente_del_paciente(paciente_id, documento_id, extraccion_id));
create policy actualizar on public.procedimientos for update to authenticated
  using (case when privado.fuente_privada(documento_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end)
  with check (case when privado.fuente_privada(documento_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end
    and privado.fuente_del_paciente(paciente_id, documento_id, extraccion_id));

create policy leer on public.pendientes for select to authenticated
  using (case when privado.fuente_privada(documento_origen_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_leer(paciente_id) end);
create policy insertar on public.pendientes for insert to authenticated
  with check (case when privado.fuente_privada(documento_origen_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end
    and privado.fuente_del_paciente(paciente_id, documento_origen_id, extraccion_id));
create policy actualizar on public.pendientes for update to authenticated
  using (case when privado.fuente_privada(documento_origen_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end)
  with check (case when privado.fuente_privada(documento_origen_id, extraccion_id)
    then privado.es_admin_de(paciente_id) else privado.puede_escribir(paciente_id) end
    and privado.fuente_del_paciente(paciente_id, documento_origen_id, extraccion_id));

create policy leer on public.resumenes for select to authenticated
  using (case when privado.resumen_privado(basado_en)
    then privado.es_admin_de(paciente_id) else privado.puede_leer(paciente_id) end);

-- Cola de IA: el cliente solo encola; el resto del ciclo es del procesador -----------

create policy leer on public.trabajos_ia for select to authenticated
  using (case when privado.trabajo_privado(objetivo_id)
    then privado.es_admin_de(privado.paciente_de_trabajo(tipo, objetivo_id))
    else privado.puede_leer(privado.paciente_de_trabajo(tipo, objetivo_id)) end);
create policy insertar on public.trabajos_ia for insert to authenticated
  with check (case when privado.trabajo_privado(objetivo_id)
    then privado.es_admin_de(privado.paciente_de_trabajo(tipo, objetivo_id))
    else privado.puede_escribir(privado.paciente_de_trabajo(tipo, objetivo_id)) end
    and estado = 'pendiente' and intentos = 0
    and error is null and tomado_en is null and terminado_en is null);
