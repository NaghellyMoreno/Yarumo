package com.naghellymoreno.yarumo.data.base

import androidx.room.TypeConverter
import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.domain.modelo.AccionAuditoria
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

/**
 * Los enums se guardan como texto con los valores de la sección 7.1, nunca como ordinal.
 * Renombrar un valor de un enum cambia lo guardado y exige una migración.
 */
class Convertidores {
    @TypeConverter
    fun uuidATexto(valor: UUID?): String? = valor?.toString()

    @TypeConverter
    fun textoAUuid(texto: String?): UUID? = texto?.let(UUID::fromString)

    /** Texto ISO (2026-12-27): se ordena igual que la fecha y no depende de la zona horaria. */
    @TypeConverter
    fun fechaATexto(valor: LocalDate?): String? = valor?.toString()

    @TypeConverter
    fun textoAFecha(texto: String?): LocalDate? = texto?.let(LocalDate::parse)

    @TypeConverter
    fun instanteAMilisegundos(valor: Instant?): Long? = valor?.toEpochMilli()

    @TypeConverter
    fun milisegundosAInstante(milisegundos: Long?): Instant? = milisegundos?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun sexoATexto(valor: Sexo): String = when (valor) {
        Sexo.MASCULINO -> "m"
        Sexo.FEMENINO -> "f"
        Sexo.NO_ESPECIFICADO -> "x"
    }

    @TypeConverter
    fun textoASexo(texto: String): Sexo = Sexo.entries.first { sexoATexto(it) == texto }

    @TypeConverter
    fun estadoAccesoATexto(valor: EstadoAcceso): String = valor.aTexto()

    @TypeConverter
    fun textoAEstadoAcceso(texto: String): EstadoAcceso = texto.aEnum()

    @TypeConverter
    fun estadoPendienteATexto(valor: EstadoPendiente): String = valor.aTexto()

    @TypeConverter
    fun textoAEstadoPendiente(texto: String): EstadoPendiente = texto.aEnum()

    @TypeConverter
    fun estadoProcesoATexto(valor: EstadoProceso): String = valor.aTexto()

    @TypeConverter
    fun textoAEstadoProceso(texto: String): EstadoProceso = texto.aEnum()

    @TypeConverter
    fun fuenteAntecedenteATexto(valor: FuenteAntecedente): String = valor.aTexto()

    @TypeConverter
    fun textoAFuenteAntecedente(texto: String): FuenteAntecedente = texto.aEnum()

    @TypeConverter
    fun rolATexto(valor: Rol): String = valor.aTexto()

    @TypeConverter
    fun textoARol(texto: String): Rol = texto.aEnum()

    @TypeConverter
    fun tipoFiliacionATexto(valor: TipoFiliacion): String = valor.aTexto()

    @TypeConverter
    fun textoATipoFiliacion(texto: String): TipoFiliacion = texto.aEnum()

    @TypeConverter
    fun tipoPendienteATexto(valor: TipoPendiente): String = valor.aTexto()

    @TypeConverter
    fun textoATipoPendiente(texto: String): TipoPendiente = texto.aEnum()

    @TypeConverter
    fun accionAuditoriaATexto(valor: AccionAuditoria): String = valor.aTexto()

    @TypeConverter
    fun textoAAccionAuditoria(texto: String): AccionAuditoria = texto.aEnum()

    @TypeConverter
    fun operacionOutboxATexto(valor: OperacionOutbox): String = valor.aTexto()

    @TypeConverter
    fun textoAOperacionOutbox(texto: String): OperacionOutbox = texto.aEnum()
}

private fun Enum<*>.aTexto(): String = name.lowercase(Locale.ROOT)

private inline fun <reified E : Enum<E>> String.aEnum(): E = enumValueOf(uppercase(Locale.ROOT))
