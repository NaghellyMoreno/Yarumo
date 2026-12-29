-- RLS activo en todo el esquema public. Las pruebas por rol están en 07 a 13.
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

-- Una tabla sin políticas queda inaccesible para la app sin que nada lo avise.
select is_empty(
  $$select c.relname from pg_class c
    where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p')
      and not exists (select 1 from pg_policies p
        where p.schemaname = 'public' and p.tablename = c.relname and p.cmd = 'SELECT')$$,
  'Todas las tablas tienen una política de lectura'
);

select * from finish();
rollback;
