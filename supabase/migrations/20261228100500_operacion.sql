-- T-30 · Cola de IA y auditoría (sección 7.1).
-- No se sincronizan con los celulares: no llevan columnas de sincronización.
-- objetivo_id y entidad_id no tienen llave foránea: apuntan a varias tablas.

create table public.trabajos_ia (
  id uuid primary key,
  tipo text not null check (tipo in ('ocr', 'transcripcion', 'extraccion', 'resumen')),
  objetivo_id uuid not null,
  estado text not null default 'pendiente' check (estado in (
    'pendiente', 'tomado',
    'hecho', 'error'
  )),
  intentos integer not null default 0 check (intentos >= 0),
  error text,
  tomado_en timestamptz,
  terminado_en timestamptz
);

alter table public.trabajos_ia enable row level security;
create index trabajos_ia_estado_idx on public.trabajos_ia (estado);

create table public.auditoria (
  id uuid primary key,
  -- Nulo cuando actúa el procesador del Mac, que no es un usuario.
  usuario_id uuid references public.perfiles (id) on delete restrict,
  accion text not null,
  entidad text not null,
  entidad_id uuid not null,
  en timestamptz not null default now()
);

alter table public.auditoria enable row level security;
create index auditoria_entidad_entidad_id_idx on public.auditoria (entidad, entidad_id);
create index auditoria_usuario_id_idx on public.auditoria (usuario_id);
create index auditoria_en_idx on public.auditoria (en);
