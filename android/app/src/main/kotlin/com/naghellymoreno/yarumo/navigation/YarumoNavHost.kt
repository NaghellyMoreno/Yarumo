package com.naghellymoreno.yarumo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.naghellymoreno.yarumo.feature.ajustes.AjustesScreen
import com.naghellymoreno.yarumo.feature.antecedentes.AntecedentesScreen
import com.naghellymoreno.yarumo.feature.arbol.ArbolScreen
import com.naghellymoreno.yarumo.feature.archivos.ArchivosScreen
import com.naghellymoreno.yarumo.feature.bloqueo.BloqueoScreen
import com.naghellymoreno.yarumo.feature.especialidades.EspecialidadesScreen
import com.naghellymoreno.yarumo.feature.familia.FamiliaScreen
import com.naghellymoreno.yarumo.feature.inicio.InicioPacienteScreen
import com.naghellymoreno.yarumo.feature.pacientes.SelectorPacienteScreen
import com.naghellymoreno.yarumo.feature.pendientes.PendientesScreen

@Composable
fun YarumoNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Ruta.InicioPaciente,
        modifier = modifier,
    ) {
        composable<Ruta.Bloqueo> { BloqueoScreen() }
        composable<Ruta.SelectorPaciente> { SelectorPacienteScreen() }
        composable<Ruta.InicioPaciente> { InicioPacienteScreen() }
        composable<Ruta.Especialidades> { EspecialidadesScreen() }
        composable<Ruta.Pendientes> { PendientesScreen() }
        composable<Ruta.Archivos> { ArchivosScreen() }
        composable<Ruta.Antecedentes> { AntecedentesScreen() }
        composable<Ruta.Arbol> { ArbolScreen() }
        composable<Ruta.Familia> { FamiliaScreen() }
        composable<Ruta.Ajustes> { AjustesScreen() }
    }
}
