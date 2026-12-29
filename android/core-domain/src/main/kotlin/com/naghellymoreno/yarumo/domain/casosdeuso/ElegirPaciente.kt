package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion

/** Recuerda el paciente elegido para mostrarlo al volver a abrir la app. */
class ElegirPaciente(
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
) {
    suspend operator fun invoke(pacienteId: PersonaId): Resultado<Unit> {
        personas.errorSiNoEsPaciente(pacienteId)?.let { return Resultado.Fallo(it) }
        almacen.actualizar { checkNotNull(it) { "No hay grupo familiar" }.copy(ultimoPacienteId = pacienteId) }
        return Resultado.Exito(Unit)
    }
}
