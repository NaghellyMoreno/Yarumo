package com.naghellymoreno.yarumo.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.naghellymoreno.yarumo.R

/** Destinos de la barra de navegación inferior, en el orden en que se muestran. */
enum class DestinoPrincipal(
    val ruta: Ruta,
    @StringRes val etiqueta: Int,
    @DrawableRes val icono: Int,
) {
    INICIO(Ruta.InicioPaciente, R.string.nav_inicio, R.drawable.ic_inicio),
    ESPECIALIDADES(Ruta.Especialidades, R.string.nav_especialidades, R.drawable.ic_especialidades),
    PENDIENTES(Ruta.Pendientes, R.string.nav_pendientes, R.drawable.ic_pendientes),
    ARCHIVOS(Ruta.Archivos, R.string.nav_archivos, R.drawable.ic_archivos),
}

/** Destinos del menú superior. El bloqueo sale de aquí en T-13, cuando proteja la app. */
enum class DestinoMenu(
    val ruta: Ruta,
    @StringRes val etiqueta: Int,
) {
    SELECTOR_PACIENTE(Ruta.SelectorPaciente, R.string.selector_paciente_titulo),
    ANTECEDENTES(Ruta.Antecedentes, R.string.antecedentes_titulo),
    ARBOL(Ruta.Arbol, R.string.arbol_titulo),
    FAMILIA(Ruta.Familia, R.string.familia_titulo),
    AJUSTES(Ruta.Ajustes, R.string.ajustes_titulo),
    BLOQUEO(Ruta.Bloqueo, R.string.bloqueo_titulo),
}
