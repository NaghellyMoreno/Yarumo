package com.naghellymoreno.yarumo.feature.documentos

import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoEnLista
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import java.time.LocalDate

/** Lo que muestran las listas y el detalle de un documento. */
data class DocumentoResumen(
    val id: DocumentoId,
    val titulo: String,
    val tipo: String,
    val fecha: LocalDate?,
    val privado: Boolean,
    val formato: FormatoArchivo,
    val estado: EstadoProceso,
)

internal fun List<Documento>.visiblesPara(rol: Rol): List<Documento> =
    filter { PoliticaAcceso.puedeVerRegistro(rol, it.metadatos.privado) }

internal fun Documento.resumen(tipos: List<TipoDocumento>) = DocumentoResumen(
    id = id,
    titulo = metadatos.titulo,
    tipo = tipos.find { it.id == metadatos.tipoId }?.nombre.orEmpty(),
    fecha = metadatos.fechaDocumento,
    privado = metadatos.privado,
    formato = formato,
    estado = estadoProceso,
)

internal fun DocumentoEnLista.resumen(tipos: List<TipoDocumento>) = DocumentoResumen(
    id = id,
    titulo = titulo,
    tipo = tipos.find { it.id == tipoId }?.nombre.orEmpty(),
    fecha = fecha,
    privado = privado,
    formato = formato,
    estado = estadoProceso,
)

internal suspend fun AlmacenArchivos.miniaturaSiSePuede(id: DocumentoId): String? =
    siSePuede { listOfNotNull(miniatura(id)) }?.firstOrNull()
