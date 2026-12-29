package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import java.time.Instant

val CARDIOLOGIA = ESPECIALIDADES_INICIALES.first { it.nombre == "Cardiología" }.id
val NEUROLOGIA = ESPECIALIDADES_INICIALES.first { it.nombre == "Neurología" }.id
val LABORATORIO = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == "Laboratorio" }.id

fun documentoFicticio(
    numero: Long,
    pacienteId: PersonaId,
    privado: Boolean = false,
    estado: EstadoProceso = EstadoProceso.GUARDADO_LOCAL,
) = Documento(
    id = DocumentoId(uuidFicticio(numero)),
    pacienteId = pacienteId,
    metadatos = MetadatosDocumento(CARDIOLOGIA, LABORATORIO, "Documento $numero", privado = privado),
    rutaArchivo = "ficticio/$numero.pdf",
    formato = FormatoArchivo.PDF,
    tamanoBytes = 1_000,
    sha256 = "sha-ficticio-$numero",
    textoExtraido = null,
    estadoProceso = estado,
    creadoPor = ADMINISTRADOR.usuarioId,
)

fun pendienteFicticio(
    numero: Long,
    pacienteId: PersonaId,
    fechaHora: Instant? = null,
    estado: EstadoPendiente = EstadoPendiente.PENDIENTE,
) = Pendiente(
    id = PendienteId(uuidFicticio(numero)),
    pacienteId = pacienteId,
    especialidadId = CARDIOLOGIA,
    tipo = TipoPendiente.CITA,
    titulo = "Pendiente $numero",
    fechaHora = fechaHora,
    lugar = null,
    notas = null,
    estado = estado,
    documentoOrigenId = null,
)
