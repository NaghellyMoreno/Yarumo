package com.naghellymoreno.yarumo.di

import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarMetadatosDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.AgruparPendientes
import com.naghellymoreno.yarumo.domain.casosdeuso.BuscarBorrador
import com.naghellymoreno.yarumo.domain.casosdeuso.BuscarDocumentos
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarEstadoPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarTiempoBloqueo
import com.naghellymoreno.yarumo.domain.casosdeuso.CompartirDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.ConfigurarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.ConsultarEspera
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearGrupoFamiliar
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.DesactivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.DescartarBorrador
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.ElegirPaciente
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarAntecedentesPorEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarPartesCuerpo
import com.naghellymoreno.yarumo.domain.casosdeuso.MarcarComoPaciente
import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.PermitirCapturas
import com.naghellymoreno.yarumo.domain.casosdeuso.PrepararArchivo
import com.naghellymoreno.yarumo.domain.casosdeuso.RegistrarPareja
import com.naghellymoreno.yarumo.domain.casosdeuso.RenombrarEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.VerificarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.VincularProgenitor
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAuditoria
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaBloqueo
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.DisponibilidadHuella
import com.naghellymoreno.yarumo.feature.bloqueo.LectorHuella
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** El dominio no conoce Hilt, así que sus clases se construyen aquí. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloCasosDeUso {
    @Provides
    @Singleton
    fun controlBloqueo(almacen: AlmacenSeguridad, reloj: Reloj) = ControlBloqueo(
        almacen = almacen,
        politica = PoliticaBloqueo(reloj),
        reloj = reloj,
        alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    )

    @Provides
    fun disponibilidadHuella(lector: LectorHuella): DisponibilidadHuella = lector

    @Provides
    fun politicaIntentos(reloj: Reloj) = PoliticaIntentos(reloj)

    @Provides
    fun configurarPin(almacen: AlmacenSeguridad, hashPin: HashPin) = ConfigurarPin(almacen, hashPin)

    @Provides
    fun verificarPin(almacen: AlmacenSeguridad, hashPin: HashPin, politica: PoliticaIntentos) =
        VerificarPin(almacen, hashPin, politica)

    @Provides
    fun cambiarPin(almacen: AlmacenSeguridad, hashPin: HashPin, verificarPin: VerificarPin) =
        CambiarPin(almacen, hashPin, verificarPin)

    @Provides
    fun consultarEspera(almacen: AlmacenSeguridad, politica: PoliticaIntentos) = ConsultarEspera(almacen, politica)

    @Provides
    fun activarHuella(almacen: AlmacenSeguridad) = ActivarHuella(almacen)

    @Provides
    fun desactivarHuella(almacen: AlmacenSeguridad) = DesactivarHuella(almacen)

    @Provides
    fun cambiarTiempoBloqueo(almacen: AlmacenSeguridad) = CambiarTiempoBloqueo(almacen)

    @Provides
    fun permitirCapturas(almacen: AlmacenSeguridad) = PermitirCapturas(almacen)

    @Provides
    fun crearGrupoFamiliar(almacen: AlmacenSesion, personas: RepositorioPersonas, ids: GeneradorId) =
        CrearGrupoFamiliar(almacen, personas, ids)

    @Provides
    fun elegirPaciente(almacen: AlmacenSesion, personas: RepositorioPersonas) = ElegirPaciente(almacen, personas)

    @Provides
    fun crearPersona(personas: RepositorioPersonas, ids: GeneradorId, reloj: Reloj) = CrearPersona(personas, ids, reloj)

    @Provides
    fun editarPersona(personas: RepositorioPersonas, filiaciones: RepositorioFiliaciones, reloj: Reloj) =
        EditarPersona(personas, filiaciones, reloj)

    @Provides
    fun marcarComoPaciente(personas: RepositorioPersonas, ids: GeneradorId) = MarcarComoPaciente(personas, ids)

    @Provides
    fun vincularProgenitor(personas: RepositorioPersonas, filiaciones: RepositorioFiliaciones, ids: GeneradorId) =
        VincularProgenitor(personas, filiaciones, ids)

    @Provides
    fun registrarPareja(
        personas: RepositorioPersonas,
        filiaciones: RepositorioFiliaciones,
        ids: GeneradorId,
        reloj: Reloj,
    ) = RegistrarPareja(personas, filiaciones, ids, reloj)

    @Provides
    fun prepararArchivo(archivos: AlmacenArchivos) = PrepararArchivo(archivos)

    @Provides
    fun agregarDocumento(
        documentos: RepositorioDocumentos,
        personas: RepositorioPersonas,
        especialidades: RepositorioEspecialidades,
        archivos: AlmacenArchivos,
        reloj: Reloj,
    ) = AgregarDocumento(documentos, personas, especialidades, archivos, reloj)

    @Provides
    fun descartarBorrador(documentos: RepositorioDocumentos, archivos: AlmacenArchivos) =
        DescartarBorrador(documentos, archivos)

    @Provides
    fun buscarBorrador(documentos: RepositorioDocumentos, archivos: AlmacenArchivos) =
        BuscarBorrador(documentos, archivos)

    @Provides
    fun actualizarMetadatosDocumento(
        documentos: RepositorioDocumentos,
        especialidades: RepositorioEspecialidades,
        reloj: Reloj,
    ) = ActualizarMetadatosDocumento(documentos, especialidades, reloj)

    @Provides
    fun buscarDocumentos(documentos: RepositorioDocumentos) = BuscarDocumentos(documentos)

    @Provides
    fun listarPartesCuerpo(documentos: RepositorioDocumentos) = ListarPartesCuerpo(documentos)

    @Provides
    fun compartirDocumento(
        documentos: RepositorioDocumentos,
        archivos: AlmacenArchivos,
        auditoria: RepositorioAuditoria,
        ids: GeneradorId,
        reloj: Reloj,
    ) = CompartirDocumento(documentos, archivos, auditoria, ids, reloj)

    @Provides
    fun listarAntecedentesPorEspecialidad(antecedentes: RepositorioAntecedentes) =
        ListarAntecedentesPorEspecialidad(antecedentes)

    @Provides
    fun crearPendiente(
        pendientes: RepositorioPendientes,
        personas: RepositorioPersonas,
        especialidades: RepositorioEspecialidades,
        documentos: RepositorioDocumentos,
        ids: GeneradorId,
        reloj: Reloj,
    ) = CrearPendiente(pendientes, personas, especialidades, documentos, ids, reloj)

    @Provides
    fun editarPendiente(
        pendientes: RepositorioPendientes,
        especialidades: RepositorioEspecialidades,
        actualizarRecordatorios: ActualizarRecordatorios,
        reloj: Reloj,
    ) = EditarPendiente(pendientes, especialidades, actualizarRecordatorios, reloj)

    @Provides
    fun cambiarEstadoPendiente(pendientes: RepositorioPendientes, actualizarRecordatorios: ActualizarRecordatorios) =
        CambiarEstadoPendiente(pendientes, actualizarRecordatorios)

    @Provides
    fun agruparPendientes(reloj: Reloj) = AgruparPendientes(reloj)

    @Provides
    fun crearEspecialidad(especialidades: RepositorioEspecialidades, ids: GeneradorId) =
        CrearEspecialidad(especialidades, ids)

    @Provides
    fun renombrarEspecialidad(especialidades: RepositorioEspecialidades) = RenombrarEspecialidad(especialidades)

    @Provides
    fun moverEspecialidad(especialidades: RepositorioEspecialidades) = MoverEspecialidad(especialidades)

    @Provides
    fun activarEspecialidad(especialidades: RepositorioEspecialidades) = ActivarEspecialidad(especialidades)
}
