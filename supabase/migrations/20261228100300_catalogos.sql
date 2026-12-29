-- T-30 · Catálogos de RF-02 y RF-03, con sus filas iniciales.

create table public.especialidades (
  id uuid primary key,
  nombre text not null,
  orden integer not null,
  activa boolean not null default true,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.especialidades enable row level security;
create index especialidades_seq_servidor_idx on public.especialidades (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.especialidades
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.especialidades
  for each row execute function public.marcar_sincronizacion();

create table public.tipos_documento (
  id uuid primary key,
  nombre text not null,
  es_imagen_diagnostica boolean not null default false,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.tipos_documento enable row level security;
create index tipos_documento_seq_servidor_idx on public.tipos_documento (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.tipos_documento
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.tipos_documento
  for each row execute function public.marcar_sincronizacion();

-- Mismos UUID fijos que la semilla de Room (T-12). No se deben cambiar.
insert into public.especialidades (id, nombre, orden, activa, creado_en) values
  ('00000000-0000-7000-8000-000000000101', 'Medicina Interna', 1, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000102', 'Medicina de Urgencias', 2, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000103', 'Neurología', 3, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000104', 'Cardiología', 4, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000105', 'Endocrinología', 5, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000106', 'Neumología', 6, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000107', 'Oftalmología', 7, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000108', 'Radiología e Imágenes Diagnósticas', 8, true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000109', 'General / Otras', 9, true, '2026-01-01T00:00:00Z');

insert into public.tipos_documento (id, nombre, es_imagen_diagnostica, creado_en) values
  ('00000000-0000-7000-8000-000000000201', 'Radiografía', true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000202', 'Tomografía', true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000203', 'Resonancia', true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000204', 'Ecografía', true, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000205', 'Laboratorio', false, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000206', 'Consulta', false, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000207', 'Fórmula médica', false, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000208', 'Orden', false, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000209', 'Procedimiento', false, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000210', 'Epicrisis', false, '2026-01-01T00:00:00Z'),
  ('00000000-0000-7000-8000-000000000211', 'Otro', false, '2026-01-01T00:00:00Z');
