package com.naghellymoreno.yarumo.data.dao

import androidx.room.Insert
import androidx.room.Update

/** Escrituras comunes. Insertar un id que ya existe falla: nunca reemplaza la fila. */
interface EscrituraDao<T> {
    @Insert
    suspend fun insertar(fila: T)

    /** Devuelve cuántas filas cambió: 0 si el id no existe. */
    @Update
    suspend fun actualizar(fila: T): Int
}
