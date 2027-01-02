package com.naghellymoreno.yarumo.data.archivos

import android.util.Log
import java.io.File
import java.io.IOException

/** Borra el archivo, si existe. Falla si sigue ahí, para no decir que se borró algo que quedó. */
internal fun File.borrar() {
    if (!delete() && exists()) throw IOException("No se pudo borrar el archivo")
}

/** Para sobrantes: si no se pueden borrar no se interrumpe el trabajo, y se reintenta al abrir la app. */
internal fun File.borrarSobrante() {
    // Sin el nombre: es el id de un documento.
    if (!delete() && exists()) Log.w("Archivos", "Quedó un archivo sobrante sin borrar")
}
