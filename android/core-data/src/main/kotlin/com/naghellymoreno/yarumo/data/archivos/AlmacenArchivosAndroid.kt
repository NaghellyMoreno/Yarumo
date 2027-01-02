package com.naghellymoreno.yarumo.data.archivos

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.ArchivoPreparado
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Carpetas dentro de `files`:
 * - `capturas/{id}`: lo que escribe la cámara. Se borra solo cuando la foto procesada está completa.
 * - `borradores/{id}`: archivo listo, a la espera de que el usuario guarde el documento.
 * - `documentos/{id}`: archivo de un documento. La ruta que va a la base es relativa a `files`.
 *
 * Las copias a medias terminan en `.tmp`. Hay una sola instancia y trabaja en un archivo a la vez,
 * para que nunca haya dos fotos grandes en memoria.
 */
class AlmacenArchivosAndroid(
    private val archivos: File,
    cache: File,
    private val contenido: ContentResolver,
    private val espacioLibre: () -> Long = { archivos.usableSpace },
) : AlmacenArchivos {
    private val capturas = File(archivos, "capturas")
    private val borradores = File(archivos, "borradores")
    private val documentos = File(archivos, "documentos")
    private val miniaturas = GeneradorMiniaturas(File(cache, "miniaturas"))
    private val turno = Mutex()

    override suspend fun nuevaCaptura(id: DocumentoId): String = enTurno {
        capturas.mkdirs()
        capturas.archivo(id).path
    }

    override suspend fun preparar(id: DocumentoId, origen: String?): Resultado<ArchivoPreparado> = enTurno {
        try {
            val existente = ubicar(id)
            when {
                existente != null -> Resultado.Exito(describir(id, existente))
                origen == null -> prepararCaptura(id)
                else -> prepararDeOtraApp(id, Uri.parse(origen))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // La otra app puede fallar de cualquier forma: sin permiso, archivo borrado, sin red…
            Resultado.Fallo(
                if (espacioLibre() < ReglasArchivo.RESERVA_BYTES) {
                    ErrorDominio.EspacioInsuficiente
                } else {
                    ErrorDominio.ArchivoIlegible
                },
            )
        }
    }

    override suspend fun confirmar(id: DocumentoId): String = enTurno {
        val definitivo = documentos.archivo(id)
        if (!definitivo.exists()) {
            mover(borradores.archivo(id), definitivo)
        }
        // Queda si la app se cerró justo después de procesarla, y aún lleva la ubicación.
        capturas.archivo(id).borrarSobrante()
        definitivo.relativeTo(archivos).path
    }

    override suspend fun descartar(id: DocumentoId) = enTurno {
        listOf(capturas, borradores, documentos).forEach { it.archivo(id).borrar() }
        miniaturas.archivoDe(id.valor.toString()).borrar()
    }

    override suspend fun listar(): List<DocumentoId> = enTurno {
        // Si hay un .tmp, su copia se interrumpió y está incompleta. El origen sigue en su lugar.
        borradores.listFiles()?.filter { it.extension == TEMPORAL }?.forEach(File::borrarSobrante)
        // La cámara deja el archivo vacío si se canceló. Y si la foto ya se procesó, la original sobra.
        capturas.listFiles()
            ?.filter { it.length() == 0L || File(borradores, it.name).exists() || File(documentos, it.name).exists() }
            ?.forEach(File::borrarSobrante)
        listOf(capturas, borradores, documentos)
            .flatMap { it.list().orEmpty().toList() }
            .mapNotNull { nombre -> runCatching { DocumentoId(UUID.fromString(nombre)) }.getOrNull() }
            .distinct()
    }

    /** Solo mira `documentos/`: un borrador todavía no es de ningún documento. */
    override suspend fun original(id: DocumentoId): String? =
        withContext(Dispatchers.IO) { documentos.archivo(id).takeIf { it.length() > 0 }?.path }

    override suspend fun miniatura(id: DocumentoId): String? = enTurno {
        try {
            ubicar(id)?.let { miniaturas.obtener(it, id.valor.toString())?.path }
        } catch (_: IOException) {
            null
        }
    }

    private fun CoroutineScope.prepararCaptura(id: DocumentoId): Resultado<ArchivoPreparado> {
        val captura = capturas.archivo(id)
        if (captura.length() == 0L) return Resultado.Fallo(ErrorDominio.ArchivoVacio)
        ReglasArchivo.errorAntesDeCopiar(null, espacioLibre())?.let { return Resultado.Fallo(it) }
        val resultado = procesarFoto(id, captura)
        // La foto procesada ya está completa en el disco: la original no hace falta.
        if (resultado is Resultado.Exito) captura.borrarSobrante()
        return resultado
    }

    private fun CoroutineScope.prepararDeOtraApp(id: DocumentoId, uri: Uri): Resultado<ArchivoPreparado> {
        val (nombre, tamano) = consultar(uri)
        ReglasArchivo.errorAntesDeCopiar(tamano, espacioLibre())?.let { return Resultado.Fallo(it) }
        borradores.mkdirs()
        val copia = File(borradores, "${id.valor}.original.$TEMPORAL")
        try {
            val datos = (contenido.openInputStream(uri) ?: throw IOException("Sin contenido")).use { entrada ->
                FileOutputStream(copia).use { salida ->
                    CopiaConHash.copiar(entrada, salida, AgregarDocumento.MAXIMO_BYTES) { ensureActive() }
                        .also { salida.fd.sync() }
                }
            } ?: return Resultado.Fallo(ErrorDominio.ArchivoMuyGrande(AgregarDocumento.MAXIMO_BYTES))
            if (datos.tamanoBytes == 0L) return Resultado.Fallo(ErrorDominio.ArchivoVacio)
            if (!ReglasArchivo.esPdf(copia.inicio())) return procesarFoto(id, copia)

            mover(copia, borradores.archivo(id))
            val titulo = nombre?.substringBeforeLast('.')?.trim()?.ifEmpty { null }
            return Resultado.Exito(
                ArchivoPreparado(id, FormatoArchivo.PDF, datos.tamanoBytes, datos.sha256, titulo),
            )
        } finally {
            copia.borrarSobrante()
        }
    }

    private fun CoroutineScope.procesarFoto(id: DocumentoId, foto: File): Resultado<ArchivoPreparado> {
        borradores.mkdirs()
        val parcial = File(borradores, "${id.valor}.$TEMPORAL")
        try {
            ensureActive()
            if (!ProcesadorFotos.procesar(foto, parcial)) return Resultado.Fallo(ErrorDominio.FormatoNoPermitido)
            mover(parcial, borradores.archivo(id))
        } finally {
            parcial.borrarSobrante()
        }
        return Resultado.Exito(describir(id, borradores.archivo(id)))
    }

    private fun CoroutineScope.describir(id: DocumentoId, archivo: File): ArchivoPreparado {
        val datos = archivo.inputStream().use { CopiaConHash.medir(it) { ensureActive() } }
        val formato = if (ReglasArchivo.esPdf(archivo.inicio())) FormatoArchivo.PDF else FormatoArchivo.JPEG
        return ArchivoPreparado(id, formato, datos.tamanoBytes, datos.sha256)
    }

    private fun ubicar(id: DocumentoId): File? =
        listOf(documentos, borradores).map { it.archivo(id) }.firstOrNull { it.exists() }

    /** Nombre y tamaño que informa la otra app. Pueden faltar. */
    private fun consultar(uri: Uri): Pair<String?, Long?> {
        val columnas = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return contenido.query(uri, columnas, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val tamano = cursor.getColumnIndex(OpenableColumns.SIZE)
            Pair(
                if (nombre >= 0) cursor.getString(nombre) else null,
                if (tamano >= 0 && !cursor.isNull(tamano)) cursor.getLong(tamano) else null,
            )
        } ?: Pair(null, null)
    }

    /** Mover dentro de `files` es atómico: el destino queda completo o no existe. */
    private fun mover(desde: File, hasta: File) {
        hasta.parentFile?.mkdirs()
        if (!desde.renameTo(hasta)) throw IOException("No se pudo mover el archivo")
    }

    private fun File.archivo(id: DocumentoId) = File(this, id.valor.toString())

    private suspend fun <T> enTurno(bloque: suspend CoroutineScope.() -> T): T =
        turno.withLock { withContext(Dispatchers.IO, bloque) }

    private companion object {
        const val TEMPORAL = "tmp"
    }
}
