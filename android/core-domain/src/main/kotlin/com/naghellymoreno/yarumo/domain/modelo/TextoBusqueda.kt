package com.naghellymoreno.yarumo.domain.modelo

import java.text.Normalizer
import java.util.Locale

private val MARCAS = Regex("\\p{Mn}+")
private val ESPACIOS = Regex("\\s+")
private val SEPARADORES = Regex("[^\\p{L}\\p{N}]+")

/** Para comparar textos sin distinguir tildes, mayúsculas ni espacios de más: "Tórax " y "torax" son iguales. */
fun String.claveDeTexto(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
    .replace(MARCAS, "")
    .lowercase(Locale.ROOT)
    .replace(ESPACIOS, " ")
    .trim()

/** Las palabras de una búsqueda, sin tildes ni signos. */
fun String.palabrasDeBusqueda(): List<String> =
    claveDeTexto().split(SEPARADORES).filter { it.isNotEmpty() }.distinct()

/**
 * Una sola forma de escribir cada parte del cuerpo, en orden alfabético. [usos] dice cuántas veces
 * aparece cada texto; de las que solo cambian en tildes o mayúsculas se elige la más usada.
 */
fun agruparPartesCuerpo(usos: Map<String, Int>): List<String> = usos.entries
    .filter { it.key.isNotBlank() }
    .groupBy { it.key.claveDeTexto() }
    .toSortedMap()
    .values
    .map { iguales -> iguales.sortedWith(compareBy({ -it.value }, { it.key })).first().key.trim() }
