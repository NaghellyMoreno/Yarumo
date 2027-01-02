-- Tablas y columnas de la sección 7.1.
begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(20);

select tables_are('public', array[
  'grupos_familiares', 'perfiles', 'personas', 'filiaciones', 'parejas', 'accesos',
  'invitaciones', 'especialidades', 'ajustes_especialidad', 'tipos_documento', 'documentos', 'grabaciones',
  'extracciones', 'procedimientos', 'pendientes', 'antecedentes', 'resumenes',
  'trabajos_ia', 'auditoria'
], 'Existen las 19 tablas de 7.1 y ninguna otra');

-- Los nombres deben ser idénticos a los de Room y a los de la sección 7.1.
select columns_are('public', 'grupos_familiares', array[
  'id', 'nombre', 'creado_en', 'actualizado_en', 'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'perfiles', array[
  'id', 'nombre_visible', 'grupo_id', 'creado_en', 'actualizado_en', 'eliminado_en',
  'version', 'seq_servidor'
]);
select columns_are('public', 'personas', array[
  'id', 'grupo_id', 'nombres', 'apellidos', 'sexo', 'fecha_nacimiento', 'fallecido',
  'fecha_fallecimiento', 'es_paciente', 'notas', 'creado_en', 'actualizado_en',
  'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'filiaciones', array[
  'id', 'hijo_id', 'progenitor_id', 'tipo', 'creado_en', 'actualizado_en', 'eliminado_en',
  'version', 'seq_servidor'
]);
select columns_are('public', 'parejas', array[
  'id', 'persona_a_id', 'persona_b_id', 'desde', 'hasta', 'creado_en', 'actualizado_en',
  'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'accesos', array[
  'id', 'paciente_id', 'usuario_id', 'rol', 'estado', 'creado_en', 'actualizado_en',
  'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'invitaciones', array[
  'id', 'paciente_id', 'rol', 'codigo_hash', 'vence_en', 'usada_por', 'usada_en'
]);
select columns_are('public', 'especialidades', array[
  'id', 'grupo_id', 'nombre', 'orden', 'activa', 'creado_en', 'actualizado_en', 'eliminado_en',
  'version', 'seq_servidor'
]);
select columns_are('public', 'ajustes_especialidad', array[
  'id', 'grupo_id', 'especialidad_id', 'nombre_visible', 'orden', 'activa', 'creado_en',
  'actualizado_en', 'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'tipos_documento', array[
  'id', 'nombre', 'es_imagen_diagnostica', 'creado_en', 'actualizado_en', 'eliminado_en',
  'version', 'seq_servidor'
]);
select columns_are('public', 'documentos', array[
  'id', 'paciente_id', 'especialidad_id', 'tipo_id', 'titulo', 'fecha_documento',
  'parte_cuerpo', 'ruta_archivo', 'mime', 'tamano_bytes', 'sha256', 'texto_extraido',
  'privado', 'estado_proceso', 'creado_por', 'creado_en', 'actualizado_en', 'eliminado_en',
  'version', 'seq_servidor'
]);
select columns_are('public', 'grabaciones', array[
  'id', 'paciente_id', 'especialidad_id', 'titulo', 'fecha', 'duracion_s', 'ruta_archivo',
  'sha256', 'transcripcion', 'estado_proceso', 'privado', 'creado_por', 'creado_en',
  'actualizado_en', 'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'extracciones', array[
  'id', 'paciente_id', 'origen_tipo', 'origen_id', 'categoria', 'datos', 'fuente',
  'confianza', 'estado', 'revisado_por', 'revisado_en', 'creado_en', 'actualizado_en',
  'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'procedimientos', array[
  'id', 'paciente_id', 'especialidad_id', 'nombre', 'fecha', 'lugar', 'resultado',
  'extraccion_id', 'documento_id', 'creado_en', 'actualizado_en', 'eliminado_en', 'version',
  'seq_servidor'
]);
select columns_are('public', 'pendientes', array[
  'id', 'paciente_id', 'especialidad_id', 'tipo', 'titulo', 'fecha_hora', 'lugar', 'notas',
  'estado', 'extraccion_id', 'documento_origen_id', 'todo_el_dia', 'creado_en',
  'actualizado_en', 'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'antecedentes', array[
  'id', 'persona_id', 'condicion', 'cie10', 'edad_diagnostico', 'especialidad_id',
  'causa_muerte', 'fuente', 'documento_id', 'privado', 'notas', 'creado_en',
  'actualizado_en', 'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'resumenes', array[
  'id', 'paciente_id', 'especialidad_id', 'contenido', 'basado_en', 'modelo', 'generado_en',
  'creado_en', 'actualizado_en', 'eliminado_en', 'version', 'seq_servidor'
]);
select columns_are('public', 'trabajos_ia', array[
  'id', 'tipo', 'objetivo_id', 'estado', 'intentos', 'error', 'tomado_en', 'terminado_en'
]);
select columns_are('public', 'auditoria', array[
  'id', 'usuario_id', 'accion', 'entidad', 'entidad_id', 'en'
]);

select * from finish();
rollback;
