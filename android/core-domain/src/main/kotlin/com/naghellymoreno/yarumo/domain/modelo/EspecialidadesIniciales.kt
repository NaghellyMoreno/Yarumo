package com.naghellymoreno.yarumo.domain.modelo

import java.util.UUID

/**
 * Catálogo inicial de RF-02, para la semilla de la base local y del servidor.
 *
 * Los ids son fijos para que todos los celulares y el servidor compartan las mismas filas.
 * No se deben cambiar una vez publicados.
 */
val ESPECIALIDADES_INICIALES: List<Especialidad> = listOf(
    especialidad("00000000-0000-7000-8000-000000000101", "Medicina Interna", 1),
    especialidad("00000000-0000-7000-8000-000000000102", "Medicina de Urgencias", 2),
    especialidad("00000000-0000-7000-8000-000000000103", "Neurología", 3),
    especialidad("00000000-0000-7000-8000-000000000104", "Cardiología", 4),
    especialidad("00000000-0000-7000-8000-000000000105", "Endocrinología", 5),
    especialidad("00000000-0000-7000-8000-000000000106", "Neumología", 6),
    especialidad("00000000-0000-7000-8000-000000000107", "Oftalmología", 7),
    especialidad("00000000-0000-7000-8000-000000000108", "Radiología e Imágenes Diagnósticas", 8),
    especialidad("00000000-0000-7000-8000-000000000109", "General / Otras", 9),
)

/** La que se propone al agregar un documento: "General / Otras". */
val ESPECIALIDAD_GENERAL: EspecialidadId = ESPECIALIDADES_INICIALES.last().id

private fun especialidad(id: String, nombre: String, orden: Int) =
    Especialidad(EspecialidadId(UUID.fromString(id)), nombre, orden)
