package com.naghellymoreno.yarumo.data.mapeador

import com.naghellymoreno.yarumo.data.dao.DocumentoEnListaFila
import com.naghellymoreno.yarumo.data.dao.EspecialidadDelGrupo
import com.naghellymoreno.yarumo.data.entidad.AntecedenteEntidad
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.DocumentoEntidad
import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.PendienteEntidad
import com.naghellymoreno.yarumo.data.entidad.TipoDocumentoEntidad
import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.AntecedenteId
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoEnLista
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumentoId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import java.util.UUID

internal fun EspecialidadEntidad.aDominio() = Especialidad(
    id = EspecialidadId(id),
    nombre = nombre,
    orden = orden,
    activa = activa,
    grupoId = grupoId?.let(::GrupoId),
)

internal fun EspecialidadDelGrupo.aDominio() = Especialidad(
    id = EspecialidadId(id),
    nombre = nombre,
    orden = orden,
    activa = activa,
    grupoId = grupoId?.let(::GrupoId),
)

internal fun Especialidad.aEntidad(sync: ColumnasSync) = EspecialidadEntidad(
    id = id.valor,
    grupoId = grupoId?.valor,
    nombre = nombre,
    orden = orden,
    activa = activa,
    sync = sync,
)

internal fun AntecedenteEntidad.aDominio() = Antecedente(
    id = AntecedenteId(id),
    personaId = PersonaId(personaId),
    condicion = condicion,
    cie10 = cie10,
    edadDiagnostico = edadDiagnostico,
    especialidadId = EspecialidadId(especialidadId),
    causaMuerte = causaMuerte,
    fuente = fuente,
    documentoId = documentoId?.let(::DocumentoId),
    privado = privado,
    notas = notas,
)

internal fun Antecedente.aEntidad(sync: ColumnasSync) = AntecedenteEntidad(
    id = id.valor,
    personaId = personaId.valor,
    condicion = condicion,
    cie10 = cie10,
    edadDiagnostico = edadDiagnostico,
    especialidadId = especialidadId.valor,
    causaMuerte = causaMuerte,
    fuente = fuente,
    documentoId = documentoId?.valor,
    privado = privado,
    notas = notas,
    sync = sync,
)

internal fun PendienteEntidad.aDominio() = Pendiente(
    id = PendienteId(id),
    pacienteId = PersonaId(pacienteId),
    especialidadId = EspecialidadId(especialidadId),
    tipo = tipo,
    titulo = titulo,
    fechaHora = fechaHora,
    lugar = lugar,
    notas = notas,
    estado = estado,
    documentoOrigenId = documentoOrigenId?.let(::DocumentoId),
    todoElDia = todoElDia,
)

/** [extraccionId] no está en el dominio: quien guarda debe conservar el que ya tenía la fila. */
internal fun Pendiente.aEntidad(sync: ColumnasSync, extraccionId: UUID?) = PendienteEntidad(
    id = id.valor,
    pacienteId = pacienteId.valor,
    especialidadId = especialidadId.valor,
    tipo = tipo,
    titulo = titulo,
    fechaHora = fechaHora,
    lugar = lugar,
    notas = notas,
    estado = estado,
    extraccionId = extraccionId,
    documentoOrigenId = documentoOrigenId?.valor,
    todoElDia = todoElDia,
    sync = sync,
)

internal fun TipoDocumentoEntidad.aDominio() = TipoDocumento(
    id = TipoDocumentoId(id),
    nombre = nombre,
    esImagenDiagnostica = esImagenDiagnostica,
)

internal fun DocumentoEntidad.aDominio() = Documento(
    id = DocumentoId(id),
    pacienteId = PersonaId(pacienteId),
    metadatos = MetadatosDocumento(
        especialidadId = EspecialidadId(especialidadId),
        tipoId = TipoDocumentoId(tipoId),
        titulo = titulo,
        fechaDocumento = fechaDocumento,
        parteCuerpo = parteCuerpo,
        privado = privado,
    ),
    rutaArchivo = rutaArchivo,
    formato = formatoDe(mime),
    tamanoBytes = tamanoBytes,
    sha256 = sha256,
    textoExtraido = textoExtraido,
    estadoProceso = estadoProceso,
    creadoPor = UsuarioId(creadoPor),
)

internal fun DocumentoEnListaFila.aDominio() = DocumentoEnLista(
    id = DocumentoId(id),
    tipoId = TipoDocumentoId(tipoId),
    titulo = titulo,
    fecha = fechaDocumento,
    privado = privado,
    formato = formatoDe(mime),
    estadoProceso = estadoProceso,
)

private fun formatoDe(mime: String) =
    requireNotNull(FormatoArchivo.desdeMime(mime)) { "Formato no soportado: $mime" }

internal fun Documento.aEntidad(sync: ColumnasSync) = DocumentoEntidad(
    id = id.valor,
    pacienteId = pacienteId.valor,
    especialidadId = metadatos.especialidadId.valor,
    tipoId = metadatos.tipoId.valor,
    titulo = metadatos.titulo,
    fechaDocumento = metadatos.fechaDocumento,
    parteCuerpo = metadatos.parteCuerpo,
    rutaArchivo = rutaArchivo,
    mime = formato.mime,
    tamanoBytes = tamanoBytes,
    sha256 = sha256,
    textoExtraido = textoExtraido,
    privado = metadatos.privado,
    estadoProceso = estadoProceso,
    creadoPor = creadoPor.valor,
    sync = sync,
)
