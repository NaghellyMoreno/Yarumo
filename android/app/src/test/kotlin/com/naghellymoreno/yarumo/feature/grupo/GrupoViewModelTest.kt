package com.naghellymoreno.yarumo.feature.grupo

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearGrupoFamiliar
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSesionEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.feature.grupo.GrupoViewModel.Estado
import com.naghellymoreno.yarumo.feature.personas.EntornoFamilia
import com.naghellymoreno.yarumo.feature.personas.probarFamilia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class GrupoViewModelTest {
    private fun EntornoFamilia.viewModel(almacen: AlmacenSesion) =
        GrupoViewModel(almacen, personas, CrearGrupoFamiliar(almacen, personas, GeneradorIdSecuencial()))
            .alTerminarCerrar()

    @Test
    fun `en el primer uso pide un nombre y crea el grupo`() = probarFamilia {
        val sinSesion = AlmacenSesionEnMemoria()
        val vm = viewModel(sinSesion)
        vm.estado.test {
            assertEquals(Estado.PedirNombre(), expectMostRecentItem())
            vm.crear()
            assertEquals(Estado.PedirNombre(error = R.string.error_grupo_obligatorio), expectMostRecentItem())
            vm.cambiarNombre("Familia Ficticia")
            assertEquals(Estado.PedirNombre("Familia Ficticia"), awaitItem())
            vm.crear()
            assertEquals(Estado.Listo, expectMostRecentItem())
        }
        assertNotNull(sinSesion.sesion.value)
    }

    @Test
    fun `si el grupo ya existe entra de una vez`() = probarFamilia {
        viewModel(almacen).estado.test { assertEquals(Estado.Listo, expectMostRecentItem()) }
    }

    @Test
    fun `si no se puede leer avisa y no ofrece crear otro grupo`() = probarFamilia {
        val danado = object : AlmacenSesion {
            override val sesion: Flow<SesionLocal?> = flow { error("archivo dañado") }

            override suspend fun actualizar(cambio: (SesionLocal?) -> SesionLocal) = error("archivo dañado")
        }
        viewModel(danado).estado.test { assertEquals(Estado.NoSePudoLeer, expectMostRecentItem()) }
    }
}
