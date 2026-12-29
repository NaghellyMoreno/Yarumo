-- T-30 · Extensiones del esquema.
-- pgtap no va aquí: cada prueba la activa en una transacción que se revierte,
-- para no instalarla en el proyecto real.
create extension if not exists pgcrypto with schema extensions;
