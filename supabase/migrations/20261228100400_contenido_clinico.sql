-- T-30 · Contenido clínico (sección 7.1).

create table public.documentos (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  especialidad_id uuid not null references public.especialidades (id) on delete restrict,
  tipo_id uuid not null references public.tipos_documento (id) on delete restrict,
  titulo text not null check (btrim(titulo) <> ''),
  fecha_documento date,
  parte_cuerpo text,
  -- Nula hasta que el archivo sube: la app no envía su ruta local (T-34).
  ruta_archivo text,
  mime text not null check (mime in ('application/pdf', 'image/jpeg', 'image/png')),
  -- 50 MB: límite por archivo del plan gratuito (RF-03).
  tamano_bytes bigint not null check (tamano_bytes > 0 and tamano_bytes <= 52428800),
  sha256 text not null,
  texto_extraido text,
  privado boolean not null default false,
  estado_proceso text not null check (estado_proceso in (
    'guardado_local', 'subiendo', 'en_cola_ia', 'procesando',
    'por_confirmar', 'listo', 'error'
  )),
  creado_por uuid not null references public.perfiles (id) on delete restrict,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.documentos enable row level security;
create index documentos_paciente_id_fecha_documento_idx on public.documentos (paciente_id, fecha_documento);
create index documentos_especialidad_id_idx on public.documentos (especialidad_id);
create index documentos_fecha_documento_idx on public.documentos (fecha_documento);
create index documentos_seq_servidor_idx on public.documentos (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.documentos
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.documentos
  for each row execute function public.marcar_sincronizacion();

create table public.grabaciones (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  especialidad_id uuid not null references public.especialidades (id) on delete restrict,
  titulo text not null check (btrim(titulo) <> ''),
  fecha date not null,
  duracion_s integer not null check (duracion_s >= 0),
  -- Nula hasta que el audio sube, y otra vez al retirarlo de la nube (6.3).
  ruta_archivo text,
  sha256 text not null,
  transcripcion jsonb,
  estado_proceso text not null check (estado_proceso in (
    'guardado_local', 'subiendo', 'en_cola_ia', 'procesando',
    'por_confirmar', 'listo', 'error'
  )),
  privado boolean not null default false,
  creado_por uuid not null references public.perfiles (id) on delete restrict,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.grabaciones enable row level security;
create index grabaciones_paciente_id_fecha_idx on public.grabaciones (paciente_id, fecha);
create index grabaciones_especialidad_id_idx on public.grabaciones (especialidad_id);
create index grabaciones_seq_servidor_idx on public.grabaciones (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.grabaciones
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.grabaciones
  for each row execute function public.marcar_sincronizacion();

create table public.extracciones (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  origen_tipo text not null check (origen_tipo in ('documento', 'grabacion')),
  -- Sin llave foránea: apunta a documentos o a grabaciones según origen_tipo.
  origen_id uuid not null,
  categoria text not null check (categoria in (
    'diagnostico', 'medicamento', 'resultado', 'procedimiento',
    'pendiente', 'alergia', 'antecedente_familiar', 'otro'
  )),
  datos jsonb not null,
  -- Obligatoria: ninguna extracción existe sin su fuente (RF-08).
  fuente jsonb not null,
  confianza text not null check (confianza in ('alta', 'media', 'por_verificar', 'no_legible')),
  estado text not null check (estado in ('propuesto', 'confirmado', 'corregido', 'rechazado')),
  revisado_por uuid references public.perfiles (id) on delete restrict,
  revisado_en timestamptz,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.extracciones enable row level security;
create index extracciones_paciente_id_estado_idx on public.extracciones (paciente_id, estado);
create index extracciones_origen_id_idx on public.extracciones (origen_id);
create index extracciones_seq_servidor_idx on public.extracciones (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.extracciones
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.extracciones
  for each row execute function public.marcar_sincronizacion();

create table public.procedimientos (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  especialidad_id uuid not null references public.especialidades (id) on delete restrict,
  nombre text not null check (btrim(nombre) <> ''),
  fecha date,
  lugar text,
  resultado text,
  extraccion_id uuid references public.extracciones (id) on delete restrict,
  documento_id uuid references public.documentos (id) on delete restrict,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.procedimientos enable row level security;
create index procedimientos_paciente_id_fecha_idx on public.procedimientos (paciente_id, fecha);
create index procedimientos_especialidad_id_idx on public.procedimientos (especialidad_id);
create index procedimientos_seq_servidor_idx on public.procedimientos (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.procedimientos
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.procedimientos
  for each row execute function public.marcar_sincronizacion();

create table public.pendientes (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  especialidad_id uuid not null references public.especialidades (id) on delete restrict,
  tipo text not null check (tipo in (
    'examen', 'consulta', 'cita',
    'procedimiento', 'medicamento_por_reclamar'
  )),
  titulo text not null check (btrim(titulo) <> ''),
  fecha_hora timestamptz,
  lugar text,
  notas text,
  estado text not null check (estado in ('pendiente', 'realizado', 'cancelado')),
  extraccion_id uuid references public.extracciones (id) on delete restrict,
  documento_origen_id uuid references public.documentos (id) on delete restrict,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.pendientes enable row level security;
create index pendientes_paciente_id_fecha_hora_idx on public.pendientes (paciente_id, fecha_hora);
create index pendientes_especialidad_id_idx on public.pendientes (especialidad_id);
create index pendientes_fecha_hora_idx on public.pendientes (fecha_hora);
create index pendientes_seq_servidor_idx on public.pendientes (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.pendientes
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.pendientes
  for each row execute function public.marcar_sincronizacion();

-- Se asocian a una persona, no a un paciente (RF-09).
create table public.antecedentes (
  id uuid primary key,
  persona_id uuid not null references public.personas (id) on delete restrict,
  condicion text not null check (btrim(condicion) <> ''),
  cie10 text,
  edad_diagnostico integer check (edad_diagnostico >= 0),
  especialidad_id uuid not null references public.especialidades (id) on delete restrict,
  causa_muerte boolean not null default false,
  fuente text not null check (fuente in ('documento', 'relato_familiar')),
  documento_id uuid references public.documentos (id) on delete restrict,
  privado boolean not null default false,
  notas text,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.antecedentes enable row level security;
create index antecedentes_persona_id_idx on public.antecedentes (persona_id);
create index antecedentes_especialidad_id_idx on public.antecedentes (especialidad_id);
create index antecedentes_seq_servidor_idx on public.antecedentes (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.antecedentes
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.antecedentes
  for each row execute function public.marcar_sincronizacion();

create table public.resumenes (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  -- Nula = resumen general.
  especialidad_id uuid references public.especialidades (id) on delete restrict,
  contenido jsonb not null,
  basado_en uuid[] not null,
  modelo text not null,
  generado_en timestamptz not null,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.resumenes enable row level security;
create index resumenes_paciente_id_especialidad_id_idx on public.resumenes (paciente_id, especialidad_id);
create index resumenes_seq_servidor_idx on public.resumenes (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.resumenes
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.resumenes
  for each row execute function public.marcar_sincronizacion();
