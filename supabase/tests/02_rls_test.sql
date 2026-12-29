-- RLS activo en todo el esquema public. Las pruebas por rol son T-31.
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(2);

-- Se consulta el catálogo para que una tabla futura sin RLS también haga fallar la prueba.
select is_empty(
  $$select c.relname from pg_class c
    where c.relnamespace = 'public'::regnamespace
      and c.relkind in ('r', 'p') and not c.relrowsecurity$$,
  'Todas las tablas de public tienen RLS activo'
);

-- T-31 reemplaza esta prueba al crear las políticas.
select is_empty(
  $$select tablename, policyname from pg_policies where schemaname = 'public'$$,
  'Todavía no hay políticas: todo queda denegado por defecto'
);

select * from finish();
rollback;
