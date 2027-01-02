-- Usuarios y datos 100 % ficticios para las pruebas de T-31. Se incluye con \ir dentro
-- de la transacción de cada prueba, así que nunca deja datos.
--
--   Grupo G: pacientes A y B sin parentesco, y el pariente P.
--   Grupo H: otra familia, con el paciente C.
--   admin, colaborador y lector: acceso solo al paciente A.
--   solo_b: administradora del paciente B. ajeno: administrador de C.
--   nuevo: cuenta sin accesos ni grupo. anonimo: sin iniciar sesión.

create temp table usuarios (nombre text primary key, id uuid) on commit drop;
insert into usuarios values
  ('admin',       '00000000-0000-7000-8000-0000000a0001'),
  ('colaborador', '00000000-0000-7000-8000-0000000a0002'),
  ('lector',      '00000000-0000-7000-8000-0000000a0003'),
  ('solo_b',      '00000000-0000-7000-8000-0000000a0004'),
  ('ajeno',       '00000000-0000-7000-8000-0000000a0005'),
  ('nuevo',       '00000000-0000-7000-8000-0000000a0006');

-- Toma la identidad de un usuario, como lo hace la API de Supabase.
create function pg_temp.entrar(p_usuario text) returns void language plpgsql as $$
declare
  v_id uuid;
begin
  select id into v_id from pg_temp.usuarios where nombre = p_usuario;
  if v_id is null and p_usuario <> 'anonimo' then
    raise exception 'Usuario de prueba desconocido: %', p_usuario;
  end if;
  perform set_config('request.jwt.claims', case when v_id is null
    then '{"role":"anon"}'
    else json_build_object('sub', v_id, 'role', 'authenticated')::text end, true);
  perform set_config('request.jwt.claim.sub', coalesce(v_id::text, ''), true);
  perform set_config('role', case when v_id is null then 'anon' else 'authenticated' end, true);
end;
$$;

create function pg_temp.salir() returns void language plpgsql as $$
begin
  perform set_config('role', 'none', true);
  perform set_config('request.jwt.claims', '', true);
  perform set_config('request.jwt.claim.sub', '', true);
end;
$$;

-- Ejecuta la sentencia como el usuario y la revierte. Devuelve las filas afectadas o el
-- código del error (42501 = permiso denegado).
create function pg_temp.intenta(p_usuario text, p_sql text) returns text language plpgsql as $$
declare
  v_filas bigint;
begin
  perform pg_temp.entrar(p_usuario);
  execute p_sql;
  get diagnostics v_filas = row_count;
  raise exception using errcode = 'YR000', message = v_filas::text;
exception
  when sqlstate 'YR000' then return sqlerrm;
  when others then return sqlstate;
end;
$$;

-- Igual, pero devuelve el mensaje del error.
create function pg_temp.mensaje(p_usuario text, p_sql text) returns text language plpgsql as $$
begin
  perform pg_temp.entrar(p_usuario);
  execute p_sql;
  raise exception 'sin error';
exception when others then return sqlerrm;
end;
$$;

-- Ejecuta y conserva el cambio. Devuelve el primer valor del resultado.
create function pg_temp.hace(p_usuario text, p_sql text) returns text language plpgsql as $$
declare
  v_valor text;
begin
  perform pg_temp.entrar(p_usuario);
  if p_sql ~* '^\s*select' then
    execute p_sql into v_valor;
  else
    execute p_sql;
  end if;
  perform pg_temp.salir();
  return v_valor;
end;
$$;

-- Datos ----------------------------------------------------------------------

insert into auth.users (id, email)
  select id, nombre || '-prueba@example.com' from usuarios;
insert into public.grupos_familiares (id, nombre) values
  ('00000000-0000-7000-8000-0000000a0101', 'Grupo ficticio G'),
  ('00000000-0000-7000-8000-0000000a0102', 'Grupo ficticio H');
insert into public.perfiles (id, nombre_visible, grupo_id)
  select id, nombre || ' ficticio', case nombre
    when 'nuevo' then null
    when 'ajeno' then '00000000-0000-7000-8000-0000000a0102'::uuid
    else '00000000-0000-7000-8000-0000000a0101'::uuid end
  from usuarios;

insert into public.personas (id, grupo_id, nombres, apellidos, sexo, es_paciente) values
  ('00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0101', 'Paciente', 'A', 'f', true),
  ('00000000-0000-7000-8000-0000000a0202', '00000000-0000-7000-8000-0000000a0101', 'Paciente', 'B', 'm', true),
  ('00000000-0000-7000-8000-0000000a0203', '00000000-0000-7000-8000-0000000a0102', 'Paciente', 'C', 'x', true),
  ('00000000-0000-7000-8000-0000000a0204', '00000000-0000-7000-8000-0000000a0101', 'Pariente', 'P', 'm', false),
  ('00000000-0000-7000-8000-0000000a0205', '00000000-0000-7000-8000-0000000a0101', 'Pariente', 'Q', 'f', false);
insert into public.filiaciones (id, hijo_id, progenitor_id, tipo) values
  ('00000000-0000-7000-8000-0000000a0301', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0204', 'biologica');
insert into public.parejas (id, persona_a_id, persona_b_id) values
  ('00000000-0000-7000-8000-0000000a0311', '00000000-0000-7000-8000-0000000a0204', '00000000-0000-7000-8000-0000000a0205');
insert into public.accesos (id, paciente_id, usuario_id, rol, estado) values
  ('00000000-0000-7000-8000-0000000a0401', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0001', 'administrador', 'activo'),
  ('00000000-0000-7000-8000-0000000a0402', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0002', 'colaborador', 'activo'),
  ('00000000-0000-7000-8000-0000000a0403', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-0000000a0003', 'lector', 'activo'),
  ('00000000-0000-7000-8000-0000000a0404', '00000000-0000-7000-8000-0000000a0202', '00000000-0000-7000-8000-0000000a0004', 'administrador', 'activo'),
  ('00000000-0000-7000-8000-0000000a0405', '00000000-0000-7000-8000-0000000a0203', '00000000-0000-7000-8000-0000000a0005', 'administrador', 'activo');
insert into public.invitaciones (id, paciente_id, rol, codigo_hash, vence_en) values
  ('00000000-0000-7000-8000-0000000a0501', '00000000-0000-7000-8000-0000000a0201', 'lector', 'hash-ficticio', now() + interval '1 hour');

-- Especialidad propia de cada grupo, y el ajuste del grupo G sobre Cardiología.
insert into public.especialidades (id, grupo_id, nombre, orden) values
  ('00000000-0000-7000-8000-0000000a1201', '00000000-0000-7000-8000-0000000a0101', 'Especialidad ficticia G', 10),
  ('00000000-0000-7000-8000-0000000a1202', '00000000-0000-7000-8000-0000000a0102', 'Especialidad ficticia H', 10);
insert into public.ajustes_especialidad (id, grupo_id, especialidad_id, nombre_visible) values
  ('00000000-0000-7000-8000-0000000a1211', '00000000-0000-7000-8000-0000000a0101', '00000000-0000-7000-8000-000000000104', 'Corazón ficticio');

-- Del paciente A. Los terminados en 1 son normales; en 2, privados o derivados de uno privado.
insert into public.documentos (id, paciente_id, especialidad_id, tipo_id, titulo, mime, tamano_bytes, sha256, privado, estado_proceso, creado_por)
  select v.id, '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000205',
    'Documento ficticio', 'application/pdf', 1000, 'ficticio', v.privado, 'listo', '00000000-0000-7000-8000-0000000a0001'
  from (values ('00000000-0000-7000-8000-0000000a0601'::uuid, false), ('00000000-0000-7000-8000-0000000a0602', true)) v (id, privado);
insert into public.grabaciones (id, paciente_id, especialidad_id, titulo, fecha, duracion_s, sha256, privado, estado_proceso, creado_por)
  select v.id, '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104',
    'Grabación ficticia', '2026-01-01', 60, 'ficticio', v.privado, 'listo', '00000000-0000-7000-8000-0000000a0001'
  from (values ('00000000-0000-7000-8000-0000000a0611'::uuid, false), ('00000000-0000-7000-8000-0000000a0612', true)) v (id, privado);
insert into public.extracciones (id, paciente_id, origen_tipo, origen_id, categoria, datos, fuente, confianza, estado) values
  ('00000000-0000-7000-8000-0000000a0701', '00000000-0000-7000-8000-0000000a0201', 'documento', '00000000-0000-7000-8000-0000000a0601', 'otro', '{}', '{"pagina": 1}', 'alta', 'propuesto'),
  ('00000000-0000-7000-8000-0000000a0702', '00000000-0000-7000-8000-0000000a0201', 'grabacion', '00000000-0000-7000-8000-0000000a0612', 'otro', '{}', '{"segundo": 1}', 'alta', 'propuesto');
insert into public.procedimientos (id, paciente_id, especialidad_id, nombre, documento_id) values
  ('00000000-0000-7000-8000-0000000a0801', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'Ficticio', '00000000-0000-7000-8000-0000000a0601'),
  ('00000000-0000-7000-8000-0000000a0802', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'Ficticio', '00000000-0000-7000-8000-0000000a0602');
insert into public.pendientes (id, paciente_id, especialidad_id, tipo, titulo, estado, extraccion_id) values
  ('00000000-0000-7000-8000-0000000a0811', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'cita', 'Ficticio', 'pendiente', '00000000-0000-7000-8000-0000000a0701'),
  ('00000000-0000-7000-8000-0000000a0812', '00000000-0000-7000-8000-0000000a0201', '00000000-0000-7000-8000-000000000104', 'cita', 'Ficticio', 'pendiente', '00000000-0000-7000-8000-0000000a0702');
-- 0901 y 0902 son del pariente P; 0911 y 0912, del paciente A.
insert into public.antecedentes (id, persona_id, condicion, especialidad_id, fuente, privado) values
  ('00000000-0000-7000-8000-0000000a0901', '00000000-0000-7000-8000-0000000a0204', 'Ficticia', '00000000-0000-7000-8000-000000000104', 'relato_familiar', false),
  ('00000000-0000-7000-8000-0000000a0902', '00000000-0000-7000-8000-0000000a0204', 'Ficticia', '00000000-0000-7000-8000-000000000104', 'relato_familiar', true),
  ('00000000-0000-7000-8000-0000000a0911', '00000000-0000-7000-8000-0000000a0201', 'Ficticia', '00000000-0000-7000-8000-000000000104', 'relato_familiar', false),
  ('00000000-0000-7000-8000-0000000a0912', '00000000-0000-7000-8000-0000000a0201', 'Ficticia', '00000000-0000-7000-8000-000000000104', 'relato_familiar', true);
insert into public.resumenes (id, paciente_id, contenido, basado_en, modelo, generado_en) values
  ('00000000-0000-7000-8000-0000000a1001', '00000000-0000-7000-8000-0000000a0201', '{}', array['00000000-0000-7000-8000-0000000a0701'::uuid], 'ficticio', now()),
  ('00000000-0000-7000-8000-0000000a1002', '00000000-0000-7000-8000-0000000a0201', '{}', array['00000000-0000-7000-8000-0000000a0701'::uuid, '00000000-0000-7000-8000-0000000a0702'], 'ficticio', now());
insert into public.trabajos_ia (id, tipo, objetivo_id) values
  ('00000000-0000-7000-8000-0000000a1101', 'ocr', '00000000-0000-7000-8000-0000000a0601'),
  ('00000000-0000-7000-8000-0000000a1102', 'ocr', '00000000-0000-7000-8000-0000000a0602');

-- Matriz: cada fila se convierte en siete pruebas, una por usuario.
create temp table casos (
  n integer generated always as identity,
  tabla text, operacion text, sentencia text,
  admin text, colaborador text, lector text, solo_b text, ajeno text, nuevo text, anonimo text
) on commit drop;

create function pg_temp.probar_casos() returns setof text language sql as $$
  select extensions.is(
    pg_temp.intenta(u.usuario, c.sentencia), u.esperado,
    format('%s · %s · %s → %s', c.tabla, c.operacion, u.usuario, u.esperado))
  from pg_temp.casos c
  cross join lateral (values
    (1, 'admin', c.admin), (2, 'colaborador', c.colaborador), (3, 'lector', c.lector),
    (4, 'solo_b', c.solo_b), (5, 'ajeno', c.ajeno), (6, 'nuevo', c.nuevo), (7, 'anonimo', c.anonimo)
  ) u (orden, usuario, esperado)
  order by c.n, u.orden
$$;
