-- Bucket privado de documentos.
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(4);

select is((select public from storage.buckets where id = 'documentos'), false, 'El bucket existe y es privado');
select is((select file_size_limit from storage.buckets where id = 'documentos'), 52428800::bigint, 'El límite es 50 MB');
select is(
  (select array(select unnest(allowed_mime_types) order by 1) from storage.buckets where id = 'documentos'),
  array['application/pdf', 'audio/mp4', 'image/jpeg', 'image/png'], 'Solo acepta PDF, JPEG, PNG y audio MP4');
select is((select relrowsecurity from pg_class where oid = 'storage.objects'::regclass), true,
  'storage.objects tiene RLS activo');

select * from finish();
rollback;
