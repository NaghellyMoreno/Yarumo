-- T-30 · Bucket privado para archivos y audios (RF-03, RF-04).
-- Sin políticas en storage.objects todavía: el acceso queda denegado hasta T-31.
-- El upsert permite volver a aplicar la migración si el bucket sobrevive a un reinicio.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'documentos',
  'documentos',
  false,
  52428800,
  array['application/pdf', 'image/jpeg', 'image/png', 'audio/mp4']
)
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;
