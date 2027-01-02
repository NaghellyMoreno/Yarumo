package com.naghellymoreno.yarumo.data.sync

import com.naghellymoreno.yarumo.data.base.Convertidores
import com.naghellymoreno.yarumo.data.entidad.AccesoEntidad
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.AntecedenteEntidad
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.DocumentoEntidad
import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.FilaSincronizable
import com.naghellymoreno.yarumo.data.entidad.FiliacionEntidad
import com.naghellymoreno.yarumo.data.entidad.GrupoFamiliarEntidad
import com.naghellymoreno.yarumo.data.entidad.ParejaEntidad
import com.naghellymoreno.yarumo.data.entidad.PendienteEntidad
import com.naghellymoreno.yarumo.data.entidad.PersonaEntidad
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Contenido de `outbox.carga_json`: las columnas de la fila, con los nombres de la sección 7.1.
 *
 * Omite `seq_servidor`, que asigna el servidor, y `ruta_archivo`, que es la ruta en este celular.
 * Las fechas van en texto ISO, como las recibe Postgres.
 */
internal object CargaJson {
    private val convertidores = Convertidores()

    fun completa(fila: FilaSincronizable): String = buildJsonObject {
        put("id", fila.id.toString())
        ponerColumnas(fila)
        put("creado_en", fila.sync.creadoEn.toString())
        ponerCambio(fila.sync)
    }.toString()

    /** Solo los metadatos: no debe pisar el estado ni el texto que escribe el procesador del Mac. */
    fun metadatos(fila: DocumentoEntidad): String = buildJsonObject {
        put("id", fila.id.toString())
        put("especialidad_id", fila.especialidadId.toString())
        put("tipo_id", fila.tipoId.toString())
        put("titulo", fila.titulo)
        put("fecha_documento", fila.fechaDocumento?.toString())
        put("parte_cuerpo", fila.parteCuerpo)
        put("privado", fila.privado)
        ponerCambio(fila.sync)
    }.toString()

    private fun JsonObjectBuilder.ponerCambio(sync: ColumnasSync) {
        put("actualizado_en", sync.actualizadoEn.toString())
        put("eliminado_en", sync.eliminadoEn?.toString())
        put("version", sync.version)
    }

    private fun JsonObjectBuilder.ponerColumnas(fila: FilaSincronizable) = when (fila) {
        is GrupoFamiliarEntidad -> {
            put("nombre", fila.nombre)
        }
        is PersonaEntidad -> {
            put("grupo_id", fila.grupoId.toString())
            put("nombres", fila.nombres)
            put("apellidos", fila.apellidos)
            put("sexo", convertidores.sexoATexto(fila.sexo))
            put("fecha_nacimiento", fila.fechaNacimiento?.toString())
            put("fallecido", fila.fallecido)
            put("fecha_fallecimiento", fila.fechaFallecimiento?.toString())
            put("es_paciente", fila.esPaciente)
            put("notas", fila.notas)
        }
        is FiliacionEntidad -> {
            put("hijo_id", fila.hijoId.toString())
            put("progenitor_id", fila.progenitorId.toString())
            put("tipo", convertidores.tipoFiliacionATexto(fila.tipo))
        }
        is ParejaEntidad -> {
            put("persona_a_id", fila.personaAId.toString())
            put("persona_b_id", fila.personaBId.toString())
            put("desde", fila.desde?.toString())
            put("hasta", fila.hasta?.toString())
        }
        is AccesoEntidad -> {
            put("paciente_id", fila.pacienteId.toString())
            put("usuario_id", fila.usuarioId.toString())
            put("rol", convertidores.rolATexto(fila.rol))
            put("estado", convertidores.estadoAccesoATexto(fila.estado))
        }
        is EspecialidadEntidad -> {
            put("grupo_id", fila.grupoId?.toString())
            put("nombre", fila.nombre)
            put("orden", fila.orden)
            put("activa", fila.activa)
        }
        is AjusteEspecialidadEntidad -> {
            put("grupo_id", fila.grupoId.toString())
            put("especialidad_id", fila.especialidadId.toString())
            put("nombre_visible", fila.nombreVisible)
            put("orden", fila.orden)
            put("activa", fila.activa)
        }
        is DocumentoEntidad -> {
            put("paciente_id", fila.pacienteId.toString())
            put("especialidad_id", fila.especialidadId.toString())
            put("tipo_id", fila.tipoId.toString())
            put("titulo", fila.titulo)
            put("fecha_documento", fila.fechaDocumento?.toString())
            put("parte_cuerpo", fila.parteCuerpo)
            put("mime", fila.mime)
            put("tamano_bytes", fila.tamanoBytes)
            put("sha256", fila.sha256)
            put("texto_extraido", fila.textoExtraido)
            put("privado", fila.privado)
            put("estado_proceso", convertidores.estadoProcesoATexto(fila.estadoProceso))
            put("creado_por", fila.creadoPor.toString())
        }
        is PendienteEntidad -> {
            put("paciente_id", fila.pacienteId.toString())
            put("especialidad_id", fila.especialidadId.toString())
            put("tipo", convertidores.tipoPendienteATexto(fila.tipo))
            put("titulo", fila.titulo)
            put("fecha_hora", fila.fechaHora?.toString())
            put("lugar", fila.lugar)
            put("notas", fila.notas)
            put("estado", convertidores.estadoPendienteATexto(fila.estado))
            put("extraccion_id", fila.extraccionId?.toString())
            put("documento_origen_id", fila.documentoOrigenId?.toString())
            put("todo_el_dia", fila.todoElDia)
        }
        is AntecedenteEntidad -> {
            put("persona_id", fila.personaId.toString())
            put("condicion", fila.condicion)
            put("cie10", fila.cie10)
            put("edad_diagnostico", fila.edadDiagnostico)
            put("especialidad_id", fila.especialidadId.toString())
            put("causa_muerte", fila.causaMuerte)
            put("fuente", convertidores.fuenteAntecedenteATexto(fila.fuente))
            put("documento_id", fila.documentoId?.toString())
            put("privado", fila.privado)
            put("notas", fila.notas)
        }
        else -> error("Tabla sin carga definida: ${fila::class.simpleName}")
    }
}
