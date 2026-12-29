-- T-30 · Secuencia y triggers de la bajada por cursor (secciones 7 y 8.2).
-- La resolución de conflictos es T-33; aquí solo se numera cada cambio.

create sequence public.seq_sync as bigint;

comment on sequence public.seq_sync is
  'Orden global de los cambios. Cada celular guarda el último valor recibido por tabla.';

-- Las escrituras sincronizables se confirman de a una. Sin esto, una transacción
-- con un número menor podría confirmarse después de otra mayor, y un celular que
-- ya avanzó su cursor nunca vería esa fila.
-- Es un trigger de sentencia para tomar el bloqueo antes que los de las filas:
-- al revés, dos escrituras podrían esperarse entre sí.
create function public.ordenar_sincronizacion() returns trigger
language plpgsql
set search_path = ''
as $$
begin
  perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtext('yarumo.seq_sync'));
  return null;
end;
$$;

-- SECURITY DEFINER: así los usuarios no necesitan permiso sobre la secuencia.
create function public.marcar_sincronizacion() returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  new.seq_servidor := pg_catalog.nextval('public.seq_sync');
  -- Hora del servidor: la del celular puede estar mal (sección 8.3).
  new.actualizado_en := pg_catalog.clock_timestamp();
  return new;
end;
$$;

revoke all on sequence public.seq_sync from public, anon, authenticated;
revoke all on function public.ordenar_sincronizacion() from public, anon, authenticated;
revoke all on function public.marcar_sincronizacion() from public, anon, authenticated;
