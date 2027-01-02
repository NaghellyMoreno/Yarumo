package com.naghellymoreno.yarumo.feature.documentos

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.DescartarBorrador
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarPartesCuerpo
import com.naghellymoreno.yarumo.domain.casosdeuso.PrepararArchivo
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TIPO_DOCUMENTO_OTRO
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumentoId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.ArchivoPreparado
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.feature.personas.PersonaResumen
import com.naghellymoreno.yarumo.feature.personas.observarDeLaSesion
import com.naghellymoreno.yarumo.feature.personas.resumen
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Prepara el archivo mientras se llenan los datos. Los argumentos tienen los nombres de la ruta. */
@HiltViewModel
class FormularioDocumentoViewModel @Inject constructor(
    argumentos: SavedStateHandle,
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
    private val documentos: RepositorioDocumentos,
    private val especialidades: RepositorioEspecialidades,
    private val archivos: AlmacenArchivos,
    private val prepararArchivo: PrepararArchivo,
    private val agregarDocumento: AgregarDocumento,
    private val descartarBorrador: DescartarBorrador,
    private val listarPartesCuerpo: ListarPartesCuerpo,
    reloj: Reloj,
) : ViewModel() {
    data class Campos(
        val pacienteId: PersonaId? = null,
        /** `null` mientras no se escriba uno: la pantalla propone un título con la fecha. */
        val titulo: String? = null,
        val tipoId: TipoDocumentoId = TIPO_DOCUMENTO_OTRO,
        val especialidadId: EspecialidadId = ESPECIALIDAD_GENERAL,
        val fecha: LocalDate? = null,
        /** Solo se pide y se guarda en los tipos que son imágenes diagnósticas. */
        val parteCuerpo: String = "",
        val privado: Boolean = false,
    )

    data class Opciones(
        val pacientes: List<PersonaResumen> = emptyList(),
        val tipos: List<TipoDocumento> = emptyList(),
        val especialidades: List<Especialidad> = emptyList(),
        val puedeSerPrivado: Boolean = false,
        /** Las que ya se usaron con el paciente elegido. */
        val partesCuerpo: List<String> = emptyList(),
    )

    data class ErrorFormulario(@StringRes val texto: Int, val campo: Campo? = null)

    data class Estado(
        val campos: Campos,
        val opciones: Opciones = Opciones(),
        val recuperado: Boolean = false,
        val archivo: ArchivoPreparado? = null,
        val miniatura: String? = null,
        /** Por qué no se pudo traer el archivo. */
        @param:StringRes val errorArchivo: Int? = null,
        /** La única copia está en la app: es de la cámara o de un borrador, no de otra app. */
        val unicaCopia: Boolean = false,
        val error: ErrorFormulario? = null,
        val ocupado: Boolean = false,
        val cierre: Cierre? = null,
    ) {
        val pideParteCuerpo: Boolean
            get() = opciones.tipos.find { it.id == campos.tipoId }?.esImagenDiagnostica == true

        val puedeGuardar: Boolean get() = archivo != null && campos.pacienteId != null && !ocupado && cierre == null
    }

    enum class Cierre { GUARDADO, DESCARTADO }

    private val id = DocumentoId(UUID.fromString(checkNotNull(argumentos.get<String>("documentoId"))))
    private val origen = argumentos.get<String>("origen")

    private val _estado = MutableStateFlow(
        Estado(
            Campos(fecha = reloj.hoy()),
            recuperado = argumentos.get<Boolean>("recuperado") ?: false,
            unicaCopia = origen == null,
        ),
    )
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private var preparacion: Job

    init {
        viewModelScope.launch { cargarOpciones(reloj.hoy()) }
        preparacion = viewModelScope.launch { preparar() }
        viewModelScope.launch { sugerirPartesCuerpo() }
    }

    /** Por ejemplo, después de liberar espacio. */
    fun reintentar() {
        if (_estado.value.errorArchivo == null || _estado.value.ocupado) return
        _estado.update { it.copy(errorArchivo = null) }
        preparacion = viewModelScope.launch { preparar() }
    }

    fun cambiar(campos: Campos) = _estado.update { it.copy(campos = campos, error = null) }

    /** [titulo] es el que se ve en la pantalla, escrito o propuesto. */
    fun guardar(titulo: String) {
        val actual = _estado.value
        val archivo = actual.archivo ?: return
        val pacienteId = actual.campos.pacienteId ?: return
        if (!actual.puedeGuardar) return
        _estado.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            val campos = actual.campos
            val resultado = siSePuede {
                agregarDocumento(
                    checkNotNull(almacen.sesion.first()).actor,
                    pacienteId,
                    MetadatosDocumento(
                        campos.especialidadId, campos.tipoId, titulo, campos.fecha,
                        campos.parteCuerpo.takeIf { actual.pideParteCuerpo }, campos.privado,
                    ),
                    archivo,
                )
            }
            _estado.update {
                when (resultado) {
                    is Resultado.Exito -> it.copy(ocupado = false, cierre = Cierre.GUARDADO)
                    is Resultado.Fallo -> it.copy(ocupado = false, error = resultado.error.aErrorFormulario())
                    null -> it.copy(ocupado = false, error = ErrorFormulario(R.string.error_guardar))
                }
            }
        }
    }

    /** Lo pidió el usuario: borra la copia de la app, nunca el archivo de origen. */
    fun descartar() {
        if (_estado.value.ocupado || _estado.value.cierre != null) return
        _estado.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            preparacion.cancelAndJoin()
            val listo = siSePuede { descartarBorrador(id) } != null
            _estado.update {
                it.copy(
                    ocupado = false,
                    cierre = if (listo) Cierre.DESCARTADO else null,
                    error = if (listo) null else ErrorFormulario(R.string.documento_error_descartar),
                )
            }
        }
    }

    private suspend fun cargarOpciones(hoy: LocalDate) {
        siSePuede {
            val sesion = checkNotNull(almacen.sesion.first())
            val pacientes = personas.observarDeLaSesion(almacen).first().filter { it.esPaciente }
            val opciones = Opciones(
                pacientes = pacientes.map { it.resumen(hoy) },
                tipos = documentos.observarTipos().first(),
                especialidades = especialidades.observarDelGrupo(sesion.grupoId).first().filter { it.activa },
                puedeSerPrivado = PoliticaAcceso.puedeVerPrivados(sesion.actor.rol),
            )
            val actual = pacientes.find { it.id == sesion.ultimoPacienteId }?.id
            _estado.update { it.copy(opciones = opciones.copy(partesCuerpo = it.opciones.partesCuerpo), campos = it.campos.copy(pacienteId = actual)) }
        } ?: _estado.update { it.copy(error = ErrorFormulario(R.string.documento_error_opciones)) }
    }

    /** Son una ayuda: si no se pueden leer, el campo queda sin sugerencias. */
    private suspend fun sugerirPartesCuerpo() {
        _estado.map { it.campos.pacienteId }.distinctUntilChanged().collectLatest { pacienteId ->
            val partes = pacienteId?.let {
                siSePuede { listarPartesCuerpo(checkNotNull(almacen.sesion.first()).actor, it).first() }
            }.orEmpty()
            _estado.update { it.copy(opciones = it.opciones.copy(partesCuerpo = partes)) }
        }
    }

    private suspend fun preparar() {
        val resultado = siSePuede { prepararArchivo(checkNotNull(almacen.sesion.first()).actor, id, origen) }
        _estado.update {
            when (resultado) {
                is Resultado.Exito -> it.copy(
                    archivo = resultado.valor,
                    campos = it.campos.copy(titulo = it.campos.titulo ?: resultado.valor.nombreOriginal),
                )
                is Resultado.Fallo -> it.copy(errorArchivo = resultado.error.texto())
                null -> it.copy(errorArchivo = R.string.error_archivo_ilegible)
            }
        }
        if (resultado is Resultado.Exito) {
            val miniatura = siSePuede { listOfNotNull(archivos.miniatura(id)) }?.firstOrNull()
            _estado.update { it.copy(miniatura = miniatura) }
        }
    }

    private fun ErrorDominio.aErrorFormulario() = ErrorFormulario(
        texto = texto(),
        campo = when (this) {
            is ErrorDominio.CampoObligatorio -> campo
            is ErrorDominio.FechaFutura -> campo
            else -> null
        },
    )
}
