package com.cristinachdr.mitacografo.domain.port

import java.io.IOException

/**
 * Puerto de salida: la carpeta del móvil donde va la copia automática (MT-61), elegida una vez por el conductor.
 *
 * La carpeta va como texto (`content://…`) para que el dominio no dependa de Android. Puede ser una que se
 * sincronice con su nube (Google Drive…): la app no tiene permiso de internet a propósito.
 */
interface CarpetaCopias {
    /** Que Android recuerde el permiso para escribir en la carpeta aunque se reinicie el móvil. */
    fun conservarAcceso(carpeta: String)

    /** Al apagar la copia automática o cambiar de carpeta. */
    fun soltarAcceso(carpeta: String)

    /** Un nombre que el conductor reconozca: «Documents/Copias». */
    fun nombre(carpeta: String): String

    /** Los nombres de los archivos de la carpeta. @throws IOException si ya no se puede entrar. */
    suspend fun listar(carpeta: String): List<String>

    /** Crea el archivo o lo sobrescribe entero. @throws IOException si no se puede. */
    suspend fun escribir(
        carpeta: String,
        nombre: String,
        texto: String,
    )

    /** @throws IOException si no existe o no se puede leer. */
    suspend fun leer(
        carpeta: String,
        nombre: String,
    ): String

    /** @throws IOException si no se puede borrar. */
    suspend fun borrar(
        carpeta: String,
        nombre: String,
    )
}
