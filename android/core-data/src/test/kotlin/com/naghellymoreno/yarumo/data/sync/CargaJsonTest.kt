package com.naghellymoreno.yarumo.data.sync

import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.FilaSincronizable
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CargaJsonTest {
    private val sync = ColumnasSync(
        creadoEn = Instant.parse("2026-06-15T15:00:00Z"),
        actualizadoEn = Instant.parse("2026-06-16T15:00:00.123Z"),
        version = 3,
        seqServidor = 7,
    )

    private val filas: Map<String, FilaSincronizable> = with(ModelosFicticios) {
        mapOf(
            "grupos_familiares" to grupo.aEntidad(sync),
            "personas" to persona.aEntidad(sync),
            "filiaciones" to filiacion.aEntidad(sync),
            "parejas" to pareja.aEntidad(sync),
            "accesos" to acceso.aEntidad(sync),
            "especialidades" to especialidad.aEntidad(sync),
            "ajustes_especialidad" to AjusteEspecialidadEntidad(
                id = UUID(0, 1),
                grupoId = grupo.id.valor,
                especialidadId = especialidad.id.valor,
                nombreVisible = null,
                orden = null,
                activa = true,
                sync = sync,
            ),
            "documentos" to documento.aEntidad(sync),
            "pendientes" to pendiente.aEntidad(sync, extraccionId = null),
            "antecedentes" to antecedente.aEntidad(sync),
        )
    }

    private fun leer(json: String) = Json.parseToJsonElement(json).jsonObject

    /** Compara con el esquema exportado por Room: falla si una columna nueva no se envía. */
    @Test
    fun `lleva todas las columnas de la tabla menos las que no se envian`() {
        val esquema = columnasDelEsquema()
        filas.forEach { (tabla, fila) ->
            assertEquals(
                esquema.getValue(tabla) - setOf("seq_servidor", "ruta_archivo"),
                leer(CargaJson.completa(fila)).keys,
                tabla,
            )
        }
    }

    private fun columnasDelEsquema(): Map<String, Set<String>> {
        val archivo = File("schemas/com.naghellymoreno.yarumo.data.base.YarumoDatabase").listFiles()!!
            .maxBy { it.nameWithoutExtension.toInt() }
        return leer(archivo.readText()).getValue("database").jsonObject.getValue("entities").jsonArray
            .map { it.jsonObject }
            .associate { entidad -> entidad.texto("tableName") to entidad.columnas() }
    }

    private fun JsonObject.texto(clave: String) = getValue(clave).jsonPrimitive.content

    private fun JsonObject.columnas() =
        getValue("fields").jsonArray.map { it.jsonObject.texto("columnName") }.toSet()

    @Test
    fun `usa los valores de la seccion 7_1 y fechas ISO`() {
        val carga = leer(CargaJson.completa(filas.getValue("personas")))
        assertEquals(JsonPrimitive("f"), carga["sexo"])
        assertEquals(JsonPrimitive("1952-03-07"), carga["fecha_nacimiento"])
        assertEquals(JsonPrimitive(true), carga["es_paciente"])
        assertEquals(JsonPrimitive("2026-06-16T15:00:00.123Z"), carga["actualizado_en"])
        assertEquals(JsonNull, carga["eliminado_en"])
        assertEquals(JsonPrimitive(3), carga["version"])
    }

    @Test
    fun `los metadatos no llevan el estado ni el archivo`() {
        val carga = leer(CargaJson.metadatos(ModelosFicticios.documento.aEntidad(sync)))
        assertEquals(
            setOf(
                "id", "especialidad_id", "tipo_id", "titulo", "fecha_documento", "parte_cuerpo",
                "privado", "actualizado_en", "eliminado_en", "version",
            ),
            carga.keys,
        )
    }
}
