package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.ArchivoPreparado

/** Trae un archivo a la app, antes de llenar sus metadatos. */
class PrepararArchivo(private val archivos: AlmacenArchivos) {
    /** [origen] es `null` para la foto que tomó la cámara. */
    suspend operator fun invoke(actor: Actor, id: DocumentoId, origen: String?): Resultado<ArchivoPreparado> =
        if (PoliticaAcceso.puedeEditar(actor.rol)) {
            archivos.preparar(id, origen)
        } else {
            Resultado.Fallo(ErrorDominio.SinPermiso)
        }
}
