package com.naghellymoreno.yarumo.data.soporte

import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.AccesoId
import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.AntecedenteId
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.FiliacionId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import com.naghellymoreno.yarumo.domain.modelo.ParejaId
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumentoId
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Modelos inventados y con todos los campos llenos, para detectar los que se pierdan al guardar. */
object ModelosFicticios {
    private fun id(numero: Long) = UUID(0, numero)

    val grupo = GrupoFamiliar(GrupoId(id(1)), "Familia Ficticia")
    val persona = Persona(
        id = PersonaId(id(10)),
        grupoId = grupo.id,
        nombres = "Ana",
        apellidos = "Ficticia",
        sexo = Sexo.FEMENINO,
        fechaNacimiento = LocalDate.of(1952, 3, 7),
        fallecido = true,
        fechaFallecimiento = LocalDate.of(2020, 8, 9),
        esPaciente = true,
        notas = "Nota ficticia",
    )
    val otraPersona = persona.copy(id = PersonaId(id(11)), nombres = "Beatriz", esPaciente = false)
    val filiacion = Filiacion(FiliacionId(id(20)), persona.id, otraPersona.id, TipoFiliacion.ADOPTIVA)
    val pareja = Pareja(
        id = ParejaId(id(30)),
        personaAId = persona.id,
        personaBId = otraPersona.id,
        desde = LocalDate.of(1975, 1, 2),
        hasta = LocalDate.of(2000, 3, 4),
    )
    val acceso = Acceso(
        id = AccesoId(id(40)),
        pacienteId = persona.id,
        usuarioId = UsuarioId(id(90)),
        rol = Rol.ADMINISTRADOR,
        estado = EstadoAcceso.ACTIVO,
    )
    val especialidad = Especialidad(EspecialidadId(id(50)), "Especialidad ficticia", 10, activa = false, grupoId = grupo.id)
    val documento = Documento(
        id = DocumentoId(id(60)),
        pacienteId = persona.id,
        metadatos = MetadatosDocumento(
            especialidadId = especialidad.id,
            tipoId = TipoDocumentoId(id(51)),
            titulo = "Informe ficticio",
            fechaDocumento = LocalDate.of(2026, 5, 1),
            parteCuerpo = "Tórax",
            privado = true,
        ),
        rutaArchivo = "documentos/ficticio.pdf",
        formato = FormatoArchivo.PDF,
        tamanoBytes = 1024,
        sha256 = "ab".repeat(32),
        textoExtraido = "Texto ficticio",
        estadoProceso = EstadoProceso.POR_CONFIRMAR,
        creadoPor = acceso.usuarioId,
    )
    val pendiente = Pendiente(
        id = PendienteId(id(70)),
        pacienteId = persona.id,
        especialidadId = especialidad.id,
        tipo = TipoPendiente.MEDICAMENTO_POR_RECLAMAR,
        titulo = "Pendiente ficticio",
        fechaHora = Instant.parse("2026-07-01T13:30:00Z"),
        lugar = "Lugar ficticio",
        notas = "Nota ficticia",
        estado = EstadoPendiente.REALIZADO,
        documentoOrigenId = documento.id,
        todoElDia = true,
    )
    val antecedente = Antecedente(
        id = AntecedenteId(id(80)),
        personaId = persona.id,
        condicion = "Condición ficticia",
        cie10 = "Z00",
        edadDiagnostico = 52,
        especialidadId = especialidad.id,
        causaMuerte = true,
        fuente = FuenteAntecedente.DOCUMENTO,
        documentoId = documento.id,
        privado = true,
        notas = "Nota ficticia",
    )
}
