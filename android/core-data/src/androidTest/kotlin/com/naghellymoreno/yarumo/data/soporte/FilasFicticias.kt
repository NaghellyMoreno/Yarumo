package com.naghellymoreno.yarumo.data.soporte

import com.naghellymoreno.yarumo.data.entidad.AccesoEntidad
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.AntecedenteEntidad
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.DocumentoEntidad
import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.FiliacionEntidad
import com.naghellymoreno.yarumo.data.entidad.GrupoFamiliarEntidad
import com.naghellymoreno.yarumo.data.entidad.ParejaEntidad
import com.naghellymoreno.yarumo.data.entidad.PendienteEntidad
import com.naghellymoreno.yarumo.data.entidad.PersonaEntidad
import com.naghellymoreno.yarumo.data.entidad.TipoDocumentoEntidad
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// Filas inventadas para las pruebas (regla 10 de AGENTS.md).

val CREACION: Instant = Instant.parse("2026-06-15T15:00:00Z")
val DESPUES: Instant = Instant.parse("2026-06-16T15:00:00Z")

val GRUPO = id(1)
val OTRO_GRUPO = id(2)
val CARDIOLOGIA: UUID = ESPECIALIDADES_INICIALES.first { it.nombre == "Cardiología" }.id.valor
val NEUROLOGIA: UUID = ESPECIALIDADES_INICIALES.first { it.nombre == "Neurología" }.id.valor
val LABORATORIO: UUID = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == "Laboratorio" }.id.valor
val CONSULTA: UUID = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == "Consulta" }.id.valor

fun id(numero: Long) = UUID(0, numero)

fun sync() = ColumnasSync(creadoEn = CREACION, actualizadoEn = CREACION)

fun grupo(id: UUID = GRUPO) = GrupoFamiliarEntidad(id, "Familia Ficticia", sync())

fun persona(id: UUID, grupoId: UUID = GRUPO, nombres: String = "Ana") = PersonaEntidad(
    id = id,
    grupoId = grupoId,
    nombres = nombres,
    apellidos = "Ficticia",
    sexo = Sexo.FEMENINO,
    fechaNacimiento = LocalDate.of(1952, 3, 7),
    fallecido = false,
    fechaFallecimiento = null,
    esPaciente = true,
    notas = null,
    sync = sync(),
)

fun filiacion(id: UUID, hijoId: UUID, progenitorId: UUID) =
    FiliacionEntidad(id, hijoId, progenitorId, TipoFiliacion.BIOLOGICA, sync())

fun pareja(id: UUID, personaAId: UUID, personaBId: UUID) =
    ParejaEntidad(id, personaAId, personaBId, LocalDate.of(1975, 1, 1), null, sync())

fun acceso(id: UUID, pacienteId: UUID = id(10), usuarioId: UUID = id(90)) =
    AccesoEntidad(id, pacienteId, usuarioId, Rol.COLABORADOR, EstadoAcceso.ACTIVO, sync())

fun especialidad(id: UUID, orden: Int = 10, grupoId: UUID? = GRUPO, nombre: String = "Especialidad ficticia") =
    EspecialidadEntidad(id, grupoId, nombre, orden, activa = true, sync = sync())

fun ajuste(
    id: UUID,
    grupoId: UUID = GRUPO,
    especialidadId: UUID = CARDIOLOGIA,
    nombreVisible: String? = null,
    orden: Int? = null,
    activa: Boolean = true,
) = AjusteEspecialidadEntidad(id, grupoId, especialidadId, nombreVisible, orden, activa, sync())

fun tipoDocumento(id: UUID) =
    TipoDocumentoEntidad(id, "Tipo ficticio", esImagenDiagnostica = false, sync = sync())

fun documento(
    id: UUID,
    pacienteId: UUID = id(10),
    fechaDocumento: LocalDate? = LocalDate.of(2026, 5, 1),
) = DocumentoEntidad(
    id = id,
    pacienteId = pacienteId,
    especialidadId = CARDIOLOGIA,
    tipoId = LABORATORIO,
    titulo = "Informe ficticio",
    fechaDocumento = fechaDocumento,
    parteCuerpo = null,
    rutaArchivo = "documentos/ficticio.pdf",
    mime = "application/pdf",
    tamanoBytes = 1024,
    sha256 = "ab".repeat(32),
    textoExtraido = null,
    privado = false,
    estadoProceso = EstadoProceso.GUARDADO_LOCAL,
    creadoPor = id(90),
    sync = sync(),
)

fun pendiente(id: UUID, pacienteId: UUID = id(10), fechaHora: Instant? = DESPUES) = PendienteEntidad(
    id = id,
    pacienteId = pacienteId,
    especialidadId = CARDIOLOGIA,
    tipo = TipoPendiente.EXAMEN,
    titulo = "Examen ficticio",
    fechaHora = fechaHora,
    lugar = null,
    notas = null,
    estado = EstadoPendiente.PENDIENTE,
    extraccionId = null,
    documentoOrigenId = null,
    todoElDia = false,
    sync = sync(),
)

fun antecedente(id: UUID, personaId: UUID, especialidadId: UUID = CARDIOLOGIA) = AntecedenteEntidad(
    id = id,
    personaId = personaId,
    condicion = "Condición ficticia",
    cie10 = null,
    edadDiagnostico = 52,
    especialidadId = especialidadId,
    causaMuerte = false,
    fuente = FuenteAntecedente.RELATO_FAMILIAR,
    documentoId = null,
    privado = false,
    notas = null,
    sync = sync(),
)
