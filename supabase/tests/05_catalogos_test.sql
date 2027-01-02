-- Catálogos con los mismos UUID fijos que la semilla de Room (T-12).
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(2);

select set_eq(
  'select id, nombre, orden from especialidades where grupo_id is null',
  $$values
      ('00000000-0000-7000-8000-000000000101'::uuid, 'Medicina Interna', 1),
      ('00000000-0000-7000-8000-000000000102'::uuid, 'Medicina de Urgencias', 2),
      ('00000000-0000-7000-8000-000000000103'::uuid, 'Neurología', 3),
      ('00000000-0000-7000-8000-000000000104'::uuid, 'Cardiología', 4),
      ('00000000-0000-7000-8000-000000000105'::uuid, 'Endocrinología', 5),
      ('00000000-0000-7000-8000-000000000106'::uuid, 'Neumología', 6),
      ('00000000-0000-7000-8000-000000000107'::uuid, 'Oftalmología', 7),
      ('00000000-0000-7000-8000-000000000108'::uuid, 'Radiología e Imágenes Diagnósticas', 8),
      ('00000000-0000-7000-8000-000000000109'::uuid, 'General / Otras', 9)$$,
  'Las 9 especialidades tienen los UUID esperados'
);

select set_eq(
  'select id, nombre, es_imagen_diagnostica from tipos_documento',
  $$values
      ('00000000-0000-7000-8000-000000000201'::uuid, 'Radiografía', true),
      ('00000000-0000-7000-8000-000000000202'::uuid, 'Tomografía', true),
      ('00000000-0000-7000-8000-000000000203'::uuid, 'Resonancia', true),
      ('00000000-0000-7000-8000-000000000204'::uuid, 'Ecografía', true),
      ('00000000-0000-7000-8000-000000000205'::uuid, 'Laboratorio', false),
      ('00000000-0000-7000-8000-000000000206'::uuid, 'Consulta', false),
      ('00000000-0000-7000-8000-000000000207'::uuid, 'Fórmula médica', false),
      ('00000000-0000-7000-8000-000000000208'::uuid, 'Orden', false),
      ('00000000-0000-7000-8000-000000000209'::uuid, 'Procedimiento', false),
      ('00000000-0000-7000-8000-000000000210'::uuid, 'Epicrisis', false),
      ('00000000-0000-7000-8000-000000000211'::uuid, 'Otro', false)$$,
  'Los 11 tipos de documento tienen los UUID esperados'
);

select * from finish();
rollback;
