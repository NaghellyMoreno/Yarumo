package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals

// Los ids usan otro rango que GeneradorIdSecuencial para que nunca coincidan.
fun uuidFicticio(numero: Long): UUID = UUID(1, numero)

val GRUPO = GrupoFamiliar(GrupoId(uuidFicticio(1)), "Familia Ficticia")
val OTRO_GRUPO = GrupoFamiliar(GrupoId(uuidFicticio(2)), "Otra Familia Ficticia")

val ADMINISTRADOR = Actor(UsuarioId(uuidFicticio(1)), Rol.ADMINISTRADOR)
val COLABORADOR = Actor(UsuarioId(uuidFicticio(2)), Rol.COLABORADOR)
val LECTOR = Actor(UsuarioId(uuidFicticio(3)), Rol.LECTOR)

fun personaFicticia(
    numero: Long,
    grupoId: GrupoId = GRUPO.id,
    fechaNacimiento: LocalDate? = null,
    fechaFallecimiento: LocalDate? = null,
    esPaciente: Boolean = false,
) = Persona(
    id = PersonaId(uuidFicticio(numero)),
    grupoId = grupoId,
    nombres = "Persona $numero",
    apellidos = "Ficticia",
    sexo = Sexo.NO_ESPECIFICADO,
    fechaNacimiento = fechaNacimiento,
    fallecido = fechaFallecimiento != null,
    fechaFallecimiento = fechaFallecimiento,
    esPaciente = esPaciente,
    notas = null,
)

fun assertFallo(esperado: ErrorDominio, resultado: Resultado<*>) =
    assertEquals(Resultado.Fallo(esperado), resultado)

fun <T> Resultado<T>.valorExitoso(): T = when (this) {
    is Resultado.Exito -> valor
    is Resultado.Fallo -> throw AssertionError("Se esperaba éxito y falló con $error")
}
