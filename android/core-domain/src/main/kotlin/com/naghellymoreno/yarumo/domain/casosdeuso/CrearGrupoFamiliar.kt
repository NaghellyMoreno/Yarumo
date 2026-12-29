package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import kotlinx.coroutines.flow.first

/** Crea el grupo de este celular en el primer uso. Si ya existe, lo devuelve sin cambiarlo. */
class CrearGrupoFamiliar(
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
    private val generadorId: GeneradorId,
) {
    suspend operator fun invoke(nombre: String): Resultado<GrupoFamiliar> {
        if (nombre.isBlank()) return Resultado.Fallo(ErrorDominio.CampoObligatorio(Campo.NOMBRE_GRUPO))

        // Los ids se guardan primero: si la app se cierra antes de guardar el grupo, el siguiente
        // intento usa los mismos y no queda un grupo que nadie pueda encontrar.
        val sesion = almacen.actualizar {
            it ?: SesionLocal(UsuarioId(generadorId.nuevo()), GrupoId(generadorId.nuevo()))
        }
        personas.observarGrupo(sesion.grupoId).first()?.let { return Resultado.Exito(it) }

        val grupo = GrupoFamiliar(sesion.grupoId, nombre.trim())
        personas.guardarGrupo(grupo)
        return Resultado.Exito(grupo)
    }
}
