package com.naghellymoreno.yarumo.feature.depuracion

import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarEstadoPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.ElegirPaciente
import com.naghellymoreno.yarumo.domain.casosdeuso.MarcarComoPaciente
import com.naghellymoreno.yarumo.domain.casosdeuso.PrepararArchivo
import com.naghellymoreno.yarumo.domain.casosdeuso.RegistrarAntecedente
import com.naghellymoreno.yarumo.domain.casosdeuso.VincularProgenitor
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Crea un paciente inventado, con sus parientes y su información, usando los mismos casos de uso
 * que las pantallas. No cambia a las personas que ya existen.
 */
class CargadorDatosEjemplo @Inject constructor(
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
    private val filiaciones: RepositorioFiliaciones,
    private val especialidades: RepositorioEspecialidades,
    private val documentos: RepositorioDocumentos,
    private val pendientes: RepositorioPendientes,
    private val antecedentes: RepositorioAntecedentes,
    private val archivos: AlmacenArchivos,
    private val ejemplos: ArchivosEjemplo,
    private val reloj: Reloj,
    private val actualizarRecordatorios: ActualizarRecordatorios,
) {
    /** Devuelve `false` si ya estaban: entonces solo elige al paciente. */
    suspend fun cargar(): Boolean {
        val sesion = checkNotNull(almacen.sesion.first()) { "No hay grupo familiar" }
        // Sin importar el rol elegido: incluye registros privados.
        return Carga(Actor(sesion.usuarioId, Rol.ADMINISTRADOR), sesion.grupoId).cargar()
    }

    /** Lo mismo que [cargar] y, además, [DOCUMENTOS_GALERIA] documentos. `false` si ya estaban todos. */
    suspend fun cargarGaleria(): Boolean {
        val sesion = checkNotNull(almacen.sesion.first()) { "No hay grupo familiar" }
        return Carga(Actor(sesion.usuarioId, Rol.ADMINISTRADOR), sesion.grupoId).cargarGaleria()
    }

    private inner class Carga(private val actor: Actor, private val grupoId: GrupoId) {
        /** Siempre el mismo para el mismo dato del grupo: repetir la carga no duplica nada. */
        private fun id(dato: String): UUID = UUID.nameUUIDFromBytes("ejemplo/${grupoId.valor}/$dato".toByteArray())

        /** Para un caso de uso que crea [dato] y, a veces, una segunda fila que lo acompaña. */
        private fun ids(dato: String) = object : GeneradorId {
            private var usados = 0

            override fun nuevo(): UUID = id(if (usados++ == 0) dato else "$dato/$usados")
        }

        suspend fun cargar(): Boolean {
            val paciente = PersonaId(id(PACIENTE))
            // El último pendiente se crea al final: si está, la carga anterior terminó.
            val completa = pendientes.observar(PendienteId(id(ULTIMO))).first() != null
            if (!completa) {
                crearFamilia()
                crearDocumentos(paciente)
                crearAntecedentes()
                crearPendientes(paciente)
            }
            ElegirPaciente(almacen, personas)(paciente).exigir()
            return !completa
        }

        suspend fun cargarGaleria(): Boolean {
            cargar()
            val paciente = PersonaId(id(PACIENTE))
            return (1..DOCUMENTOS_GALERIA).map { documentoDeGaleria(paciente, it) }.any { it }
        }

        /**
         * Combina tipos, especialidades, fechas y partes del cuerpo. Se guarda sin pasar por
         * AgregarDocumento porque lleva texto extraído, que en la app solo escribirá el procesador (T-50).
         */
        private suspend fun documentoDeGaleria(paciente: PersonaId, numero: Int): Boolean {
            val documentoId = DocumentoId(id("galeria/$numero"))
            if (documentos.estaRegistrado(documentoId)) return false
            val tipo = TIPOS_DOCUMENTO_INICIALES[numero % TIPOS_DOCUMENTO_INICIALES.size]
            val parte = PARTES[numero % PARTES.size].takeIf { tipo.esImagenDiagnostica }
            val titulo = "%s FICTICIO %02d".format(listOfNotNull(tipo.nombre, parte?.lowercase()).joinToString(" "), numero)
            val archivo = ejemplos.conArchivo(titulo, foto = numero % 3 == 0, paginas = 1 + numero % 4) { origen ->
                PrepararArchivo(archivos)(actor, documentoId, origen).exigir()
            }
            documentos.agregar(
                Documento(
                    id = documentoId,
                    pacienteId = paciente,
                    metadatos = MetadatosDocumento(
                        especialidadId = ESPECIALIDADES_INICIALES[numero % ESPECIALIDADES_INICIALES.size].id,
                        tipoId = tipo.id,
                        titulo = titulo,
                        // Uno de cada diez queda sin fecha.
                        fechaDocumento = reloj.hoy().minusDays(numero * 15L).takeIf { numero % 10 != 0 },
                        parteCuerpo = parte,
                        privado = numero % 12 == 0,
                    ),
                    rutaArchivo = archivos.confirmar(documentoId),
                    formato = archivo.formato,
                    tamanoBytes = archivo.tamanoBytes,
                    sha256 = archivo.sha256,
                    textoExtraido = "Texto FICTICIO. ${HALLAZGOS[numero % HALLAZGOS.size]}",
                    estadoProceso = EstadoProceso.GUARDADO_LOCAL,
                    creadoPor = actor.usuarioId,
                ),
            )
            return true
        }

        private suspend fun crearFamilia() {
            val elvira = persona(PACIENTE, "Elvira FICTICIO", Sexo.FEMENINO, "1950-03-14")
            val anselmo = persona(PADRE, "Anselmo FICTICIO", Sexo.MASCULINO, "1920-01-10", "1975-06-20")
            val rosalba = persona(MADRE, "Rosalba FICTICIO", Sexo.FEMENINO, "1925-11-30", "2001-02-08")
            if (!elvira.esPaciente) MarcarComoPaciente(personas, ids("acceso"))(actor, elvira.id).exigir()
            val vinculos = filiaciones.observarDelGrupo(grupoId).first()
            listOf(anselmo, rosalba).forEach { progenitor ->
                if (vinculos.none { it.hijoId == elvira.id && it.progenitorId == progenitor.id }) {
                    VincularProgenitor(personas, filiaciones, ids("filiacion/${progenitor.id.valor}"))(
                        actor, elvira.id, progenitor.id, TipoFiliacion.BIOLOGICA,
                    ).exigir()
                }
            }
        }

        private suspend fun persona(
            dato: String,
            nombres: String,
            sexo: Sexo,
            nacimiento: String,
            fallecimiento: String? = null,
        ): Persona = personas.observar(PersonaId(id(dato))).first() ?: CrearPersona(personas, ids(dato), reloj)(
            actor,
            CrearPersona.Datos(
                grupoId = grupoId,
                nombres = nombres,
                apellidos = "Ejemplo",
                sexo = sexo,
                fechaNacimiento = LocalDate.parse(nacimiento),
                fallecido = fallecimiento != null,
                fechaFallecimiento = fallecimiento?.let(LocalDate::parse),
                notas = "Persona inventada",
            ),
        ).exigir()

        private suspend fun crearDocumentos(paciente: PersonaId) {
            documento(paciente, "Electrocardiograma FICTICIO", "Cardiología", "Procedimiento", 20)
            documento(paciente, "Perfil lipídico FICTICIO", "Cardiología", "Laboratorio", 45, foto = true)
            documento(paciente, "Consulta privada FICTICIA", "Cardiología", "Consulta", 60, privado = true)
            documento(paciente, "Resonancia cerebral FICTICIA", "Neurología", "Resonancia", 90)
            documento(paciente, "Fórmula médica FICTICIA", "General / Otras", "Fórmula médica", 5, foto = true)
        }

        private suspend fun documento(
            paciente: PersonaId,
            titulo: String,
            especialidad: String,
            tipo: String,
            haceDias: Long,
            foto: Boolean = false,
            privado: Boolean = false,
        ) {
            val documentoId = DocumentoId(id("documento/$titulo"))
            if (documentos.estaRegistrado(documentoId)) return
            val archivo = ejemplos.conArchivo(titulo, foto) { origen ->
                PrepararArchivo(archivos)(actor, documentoId, origen).exigir()
            }
            AgregarDocumento(documentos, personas, especialidades, archivos, reloj)(
                actor,
                paciente,
                MetadatosDocumento(
                    especialidadId = especialidad(especialidad),
                    tipoId = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == tipo }.id,
                    titulo = titulo,
                    fechaDocumento = reloj.hoy().minusDays(haceDias),
                    privado = privado,
                ),
                archivo,
            ).exigir()
        }

        private suspend fun crearAntecedentes() {
            antecedente(PADRE, "Infarto FICTICIO", "Cardiología", edad = 52, causaMuerte = true)
            antecedente(MADRE, "Hipertensión FICTICIA", "Cardiología", edad = 60)
            antecedente(MADRE, "Antecedente privado FICTICIO", "Cardiología", privado = true)
            antecedente(MADRE, "Migraña FICTICIA", "Neurología", edad = 30)
        }

        private suspend fun antecedente(
            persona: String,
            condicion: String,
            especialidad: String,
            edad: Int? = null,
            causaMuerte: Boolean = false,
            privado: Boolean = false,
        ) {
            RegistrarAntecedente(
                antecedentes, personas, especialidades, documentos, ids("antecedente/$condicion"), reloj,
            )(
                actor,
                RegistrarAntecedente.Datos(
                    personaId = PersonaId(id(persona)),
                    condicion = condicion,
                    especialidadId = especialidad(especialidad),
                    fuente = FuenteAntecedente.RELATO_FAMILIAR,
                    edadDiagnostico = edad,
                    causaMuerte = causaMuerte,
                    privado = privado,
                ),
            ).exigir()
        }

        private suspend fun crearPendientes(paciente: PersonaId) {
            pendiente(paciente, "realizado", TipoPendiente.EXAMEN, "Examen ya realizado FICTICIO", "Cardiología", -30)
            CambiarEstadoPendiente(pendientes, actualizarRecordatorios)(
                actor, PendienteId(id("realizado")), EstadoPendiente.REALIZADO,
            ).exigir()
            pendiente(paciente, "vencido", TipoPendiente.EXAMEN, "Holter vencido FICTICIO", "Cardiología", -3)
            pendiente(paciente, "cita", TipoPendiente.CITA, "Control de cardiología FICTICIO", "Cardiología", 12)
            pendiente(paciente, ULTIMO, TipoPendiente.CONSULTA, "Consulta sin fecha FICTICIA", "Neurología", null)
        }

        private suspend fun pendiente(
            paciente: PersonaId,
            dato: String,
            tipo: TipoPendiente,
            titulo: String,
            especialidad: String,
            enDias: Long?,
        ) {
            CrearPendiente(pendientes, personas, especialidades, documentos, ids(dato), reloj)(
                actor,
                CrearPendiente.Datos(
                    pacienteId = paciente,
                    especialidadId = especialidad(especialidad),
                    tipo = tipo,
                    titulo = titulo,
                    fechaHora = enDias?.let { reloj.ahora().plus(Duration.ofDays(it)) },
                    lugar = enDias?.let { "Clínica FICTICIA" },
                ),
            ).exigir()
        }
    }

    private fun especialidad(nombre: String): EspecialidadId = ESPECIALIDADES_INICIALES.first { it.nombre == nombre }.id

    private fun <T> Resultado<T>.exigir(): T = when (this) {
        is Resultado.Exito -> valor
        is Resultado.Fallo -> error("No se pudo crear el ejemplo: $error")
    }

    companion object {
        const val DOCUMENTOS_GALERIA = 50

        /** "Tórax" y "torax" a propósito: la app debe mostrarlas como una sola. */
        private val PARTES = listOf("Tórax", "Rodilla", "torax", "Cabeza", "Abdomen")
        private val HALLAZGOS = listOf(
            "Hemoglobina inventada.",
            "Sin hallazgos, valor inventado.",
            "Control inventado en seis meses.",
        )
        private const val PACIENTE = "paciente"
        private const val PADRE = "padre"
        private const val MADRE = "madre"
        private const val ULTIMO = "ultimo"
    }
}
