-- T-30 · Grupo familiar, personas y accesos (sección 7.1).
-- RLS queda activo y sin políticas en todas las tablas: nadie entra hasta T-31.
-- Los enums son text con CHECK, con los mismos valores que guarda Room.
-- Las llaves foráneas usan RESTRICT porque el borrado es lógico (eliminado_en).

create table public.grupos_familiares (
  id uuid primary key,
  nombre text not null,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.grupos_familiares enable row level security;
create index grupos_familiares_seq_servidor_idx on public.grupos_familiares (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.grupos_familiares
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.grupos_familiares
  for each row execute function public.marcar_sincronizacion();

-- grupo_id admite nulos: la cuenta puede existir antes de unirse a un grupo (T-32).
create table public.perfiles (
  id uuid primary key references auth.users (id) on delete restrict,
  nombre_visible text not null,
  grupo_id uuid references public.grupos_familiares (id) on delete restrict,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.perfiles enable row level security;
create index perfiles_grupo_id_idx on public.perfiles (grupo_id);
create index perfiles_seq_servidor_idx on public.perfiles (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.perfiles
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.perfiles
  for each row execute function public.marcar_sincronizacion();

create table public.personas (
  id uuid primary key,
  grupo_id uuid not null references public.grupos_familiares (id) on delete restrict,
  nombres text not null check (btrim(nombres) <> ''),
  apellidos text not null,
  sexo text not null check (sexo in ('m', 'f', 'x')),
  fecha_nacimiento date,
  fallecido boolean not null default false,
  fecha_fallecimiento date,
  es_paciente boolean not null default false,
  notas text,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null,

  constraint personas_fallecimiento_exige_fallecido
    check (fecha_fallecimiento is null or fallecido),
  constraint personas_fallecimiento_despues_de_nacer
    check (fecha_fallecimiento >= fecha_nacimiento)
);

alter table public.personas enable row level security;
create index personas_grupo_id_idx on public.personas (grupo_id);
create index personas_seq_servidor_idx on public.personas (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.personas
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.personas
  for each row execute function public.marcar_sincronizacion();

create table public.filiaciones (
  id uuid primary key,
  hijo_id uuid not null references public.personas (id) on delete restrict,
  progenitor_id uuid not null references public.personas (id) on delete restrict,
  tipo text not null check (tipo in ('biologica', 'adoptiva')),

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null,

  constraint filiaciones_personas_distintas check (hijo_id <> progenitor_id)
);

alter table public.filiaciones enable row level security;
create index filiaciones_hijo_id_idx on public.filiaciones (hijo_id);
create index filiaciones_progenitor_id_idx on public.filiaciones (progenitor_id);
create unique index filiaciones_unica_idx on public.filiaciones (hijo_id, progenitor_id)
  where eliminado_en is null;
create index filiaciones_seq_servidor_idx on public.filiaciones (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.filiaciones
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.filiaciones
  for each row execute function public.marcar_sincronizacion();

create table public.parejas (
  id uuid primary key,
  persona_a_id uuid not null references public.personas (id) on delete restrict,
  persona_b_id uuid not null references public.personas (id) on delete restrict,
  desde date,
  hasta date,

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null,

  constraint parejas_personas_distintas check (persona_a_id <> persona_b_id),
  constraint parejas_fin_despues_de_inicio check (hasta >= desde)
);

alter table public.parejas enable row level security;
create index parejas_persona_a_id_idx on public.parejas (persona_a_id);
create index parejas_persona_b_id_idx on public.parejas (persona_b_id);
create index parejas_seq_servidor_idx on public.parejas (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.parejas
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.parejas
  for each row execute function public.marcar_sincronizacion();

create table public.accesos (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  usuario_id uuid not null references public.perfiles (id) on delete restrict,
  rol text not null check (rol in ('administrador', 'colaborador', 'lector')),
  estado text not null check (estado in ('activo', 'revocado')),

  creado_en timestamptz not null default now(),
  actualizado_en timestamptz not null default now(),
  eliminado_en timestamptz,
  version bigint not null default 1 check (version >= 1),
  seq_servidor bigint not null
);

alter table public.accesos enable row level security;
create index accesos_paciente_id_idx on public.accesos (paciente_id);
create index accesos_usuario_id_idx on public.accesos (usuario_id);
-- Un solo acceso activo por usuario y paciente: el rol nunca es ambiguo.
create unique index accesos_activo_unico_idx on public.accesos (paciente_id, usuario_id)
  where estado = 'activo' and eliminado_en is null;
create index accesos_seq_servidor_idx on public.accesos (seq_servidor);

create trigger ordenar_sincronizacion before insert or update on public.accesos
  for each statement execute function public.ordenar_sincronizacion();
create trigger marcar_sincronizacion before insert or update on public.accesos
  for each row execute function public.marcar_sincronizacion();

-- No se sincroniza: solo vive en el servidor. Guarda el hash del código, nunca el código.
create table public.invitaciones (
  id uuid primary key,
  paciente_id uuid not null references public.personas (id) on delete restrict,
  rol text not null check (rol in ('administrador', 'colaborador', 'lector')),
  codigo_hash text not null unique,
  vence_en timestamptz not null,
  usada_por uuid references public.perfiles (id) on delete restrict,
  usada_en timestamptz,

  constraint invitaciones_uso_completo check ((usada_por is null) = (usada_en is null))
);

alter table public.invitaciones enable row level security;
create index invitaciones_paciente_id_idx on public.invitaciones (paciente_id);
