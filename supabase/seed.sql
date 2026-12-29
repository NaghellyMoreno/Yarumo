-- Datos 100 % SINTÉTICOS para yarumo-dev. Nombres, fechas y condiciones inventados.
-- Nunca se aplica en el proyecto real. Los catálogos no van aquí: están en las migraciones.
-- Se puede ejecutar más de una vez: las filas que ya existen se dejan igual.

begin;

-- Usuarios ficticios sin contraseña: nadie puede iniciar sesión con ellos.
-- Los tokens van vacíos porque Auth no acepta nulos en esas columnas.
insert into auth.users (
  instance_id, id, aud, role, email, created_at, updated_at,
  confirmation_token, recovery_token, email_change, email_change_token_new
) values
  ('00000000-0000-0000-0000-000000000000', '00000000-0000-7000-8000-000000001001', 'authenticated', 'authenticated', 'administradora@example.com', now(), now(), '', '', '', ''),
  ('00000000-0000-0000-0000-000000000000', '00000000-0000-7000-8000-000000001002', 'authenticated', 'authenticated', 'colaborador@example.com', now(), now(), '', '', '', ''),
  ('00000000-0000-0000-0000-000000000000', '00000000-0000-7000-8000-000000001003', 'authenticated', 'authenticated', 'lectora@example.com', now(), now(), '', '', '', '')
on conflict do nothing;

insert into public.grupos_familiares (id, nombre) values
  ('00000000-0000-7000-8000-000000002001', 'Familia Ficticia')
on conflict do nothing;

insert into public.perfiles (id, nombre_visible, grupo_id) values
  ('00000000-0000-7000-8000-000000001001', 'Administradora Ficticia', '00000000-0000-7000-8000-000000002001'),
  ('00000000-0000-7000-8000-000000001002', 'Colaborador Ficticio', '00000000-0000-7000-8000-000000002001'),
  ('00000000-0000-7000-8000-000000001003', 'Lectora Ficticia', '00000000-0000-7000-8000-000000002001')
on conflict do nothing;

-- Dos pacientes sin parentesco (3001 y 3002) y sus parientes.
insert into public.personas (
  id, grupo_id, nombres, apellidos, sexo, fecha_nacimiento,
  fallecido, fecha_fallecimiento, es_paciente, notas
) values
  ('00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000002001', 'Elvira', 'Sintética Prueba', 'f', '1950-03-14', false, null, true, 'Paciente inventada'),
  ('00000000-0000-7000-8000-000000003002', '00000000-0000-7000-8000-000000002001', 'Octavio', 'Ficticio Ejemplo', 'm', '1947-08-02', false, null, true, 'Paciente inventado'),
  ('00000000-0000-7000-8000-000000003003', '00000000-0000-7000-8000-000000002001', 'Anselmo', 'Sintético Inventado', 'm', '1920-01-10', true, '1975-06-20', false, null),
  ('00000000-0000-7000-8000-000000003004', '00000000-0000-7000-8000-000000002001', 'Rosalba', 'Prueba Imaginaria', 'f', '1925-11-30', true, '2001-02-08', false, null),
  ('00000000-0000-7000-8000-000000003005', '00000000-0000-7000-8000-000000002001', 'Marcela', 'Demo Sintética', 'f', '1978-05-22', false, null, false, null),
  ('00000000-0000-7000-8000-000000003006', '00000000-0000-7000-8000-000000002001', 'Hernán', 'Ficticio Simulado', 'm', '1915-09-17', true, '1990-12-01', false, null)
on conflict do nothing;

insert into public.filiaciones (id, hijo_id, progenitor_id, tipo) values
  ('00000000-0000-7000-8000-000000004001', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000003003', 'biologica'),
  ('00000000-0000-7000-8000-000000004002', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000003004', 'biologica'),
  ('00000000-0000-7000-8000-000000004003', '00000000-0000-7000-8000-000000003005', '00000000-0000-7000-8000-000000003001', 'biologica'),
  ('00000000-0000-7000-8000-000000004004', '00000000-0000-7000-8000-000000003002', '00000000-0000-7000-8000-000000003006', 'biologica')
on conflict do nothing;

insert into public.parejas (id, persona_a_id, persona_b_id, desde, hasta) values
  ('00000000-0000-7000-8000-000000005001', '00000000-0000-7000-8000-000000003003', '00000000-0000-7000-8000-000000003004', '1945-04-07', '1975-06-20')
on conflict do nothing;

insert into public.accesos (id, paciente_id, usuario_id, rol, estado) values
  ('00000000-0000-7000-8000-000000006001', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000001001', 'administrador', 'activo'),
  ('00000000-0000-7000-8000-000000006002', '00000000-0000-7000-8000-000000003002', '00000000-0000-7000-8000-000000001001', 'administrador', 'activo'),
  ('00000000-0000-7000-8000-000000006003', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000001002', 'colaborador', 'activo'),
  ('00000000-0000-7000-8000-000000006004', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000001003', 'lector', 'activo')
on conflict do nothing;

-- Sin archivo detrás: ruta_archivo es nula y el sha256 se calcula de un texto inventado.
insert into public.documentos (
  id, paciente_id, especialidad_id, tipo_id, titulo, fecha_documento, parte_cuerpo,
  mime, tamano_bytes, sha256, privado, estado_proceso, creado_por
) values
  ('00000000-0000-7000-8000-000000007001', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000000104', '00000000-0000-7000-8000-000000000204', 'Ecocardiograma ficticio', '2026-10-05', 'corazón',
   'application/pdf', 245760, encode(extensions.digest('documento-ficticio-1', 'sha256'), 'hex'), false, 'subiendo', '00000000-0000-7000-8000-000000001001'),
  ('00000000-0000-7000-8000-000000007002', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000000105', '00000000-0000-7000-8000-000000000205', 'Laboratorio ficticio', '2026-11-12', null,
   'image/jpeg', 512000, encode(extensions.digest('documento-ficticio-2', 'sha256'), 'hex'), true, 'subiendo', '00000000-0000-7000-8000-000000001001'),
  ('00000000-0000-7000-8000-000000007003', '00000000-0000-7000-8000-000000003002', '00000000-0000-7000-8000-000000000106', '00000000-0000-7000-8000-000000000201', 'Radiografía ficticia de tórax', '2026-09-21', 'tórax',
   'application/pdf', 380000, encode(extensions.digest('documento-ficticio-3', 'sha256'), 'hex'), false, 'subiendo', '00000000-0000-7000-8000-000000001001')
on conflict do nothing;

insert into public.pendientes (
  id, paciente_id, especialidad_id, tipo, titulo, fecha_hora, lugar, estado, documento_origen_id
) values
  ('00000000-0000-7000-8000-000000008001', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000000104', 'cita', 'Control ficticio de cardiología', '2027-02-10T09:00:00-05:00', 'Clínica Inventada', 'pendiente', '00000000-0000-7000-8000-000000007001'),
  ('00000000-0000-7000-8000-000000008002', '00000000-0000-7000-8000-000000003001', '00000000-0000-7000-8000-000000000105', 'medicamento_por_reclamar', 'Reclamar medicamento ficticio', null, 'Farmacia Inventada', 'realizado', null),
  ('00000000-0000-7000-8000-000000008003', '00000000-0000-7000-8000-000000003002', '00000000-0000-7000-8000-000000000106', 'examen', 'Espirometría ficticia', '2027-01-20T07:30:00-05:00', 'Laboratorio Inventado', 'pendiente', '00000000-0000-7000-8000-000000007003')
on conflict do nothing;

insert into public.antecedentes (
  id, persona_id, condicion, edad_diagnostico, especialidad_id, causa_muerte, fuente, privado
) values
  ('00000000-0000-7000-8000-000000009001', '00000000-0000-7000-8000-000000003003', 'Infarto (ficticio)', 52, '00000000-0000-7000-8000-000000000104', true, 'relato_familiar', false),
  ('00000000-0000-7000-8000-000000009002', '00000000-0000-7000-8000-000000003004', 'Diabetes tipo 2 (ficticia)', 60, '00000000-0000-7000-8000-000000000105', false, 'relato_familiar', false),
  ('00000000-0000-7000-8000-000000009003', '00000000-0000-7000-8000-000000003006', 'Asma (ficticia)', null, '00000000-0000-7000-8000-000000000106', false, 'relato_familiar', true)
on conflict do nothing;

commit;
